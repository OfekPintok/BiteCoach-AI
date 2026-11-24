import request from 'supertest';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { app } from '../../app';
import { prisma } from '../../config/prisma';

const TEST_USER_EMAIL = 'users.module.test@example.com';

async function cleanupTestUsers(): Promise<void> {
  await prisma.user.deleteMany({
    where: { email: TEST_USER_EMAIL },
  });
}

async function registerTestUser(): Promise<{ accessToken: string; userId: string }> {
  const res = await request(app).post('/auth/register').send({
    email: TEST_USER_EMAIL,
    password: 'password123',
    name: 'Test User',
  });
  expect(res.status).toBe(201);
  return {
    accessToken: res.body.accessToken as string,
    userId: res.body.user.id as string,
  };
}

describe('Users module HTTP integration', () => {
  beforeEach(async () => {
    await cleanupTestUsers();
  });

  afterAll(async () => {
    await cleanupTestUsers();
    await prisma.$disconnect();
  });

  it('returns 401 for unauthenticated requests to /api/v1/users/me', async () => {
    const res = await request(app).get('/api/v1/users/me');
    expect(res.status).toBe(401);
  });

  describe('GET /api/v1/users/me', () => {
    it('returns 200 with nested dailyGoals and settings and omits passwordHash', async () => {
      const { accessToken, userId } = await registerTestUser();

      const res = await request(app).get('/api/v1/users/me').set('Authorization', `Bearer ${accessToken}`);

      expect(res.status).toBe(200);
      expect(res.body).toMatchObject({
        id: userId,
        email: TEST_USER_EMAIL,
        name: 'Test User',
        authProvider: 'EMAIL',
        goalsConfigured: false,
        dailyGoals: {
          calories: 2000,
          proteinGrams: 150,
          carbsGrams: 200,
          fatGrams: 67,
          waterMl: 2500,
        },
        bodyMetrics: null,
        settings: {
          languagePreference: 'en',
          timezone: 'UTC',
          notificationPreferences: {
            skippedMealsEnabled: true,
            hydrationAlertsEnabled: true,
            quietHours: {
              startTime: '22:00',
              endTime: '08:00',
            },
          },
        },
      });
      expect('passwordHash' in res.body).toBe(false);
    });
  });

  describe('PUT /api/v1/users/me/goals', () => {
    it('updates macro/water goals, sets goalsConfigured to true, and supports setting bodyMetrics to null', async () => {
      const { accessToken, userId } = await registerTestUser();

      const withMetricsRes = await request(app)
        .put('/api/v1/users/me/goals')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({
          dailyCalories: 2400,
          dailyProteinGrams: 180.5,
          dailyCarbsGrams: 240,
          dailyFatGrams: 75,
          dailyWaterMl: 3000,
          bodyMetrics: {
            weight: 78,
            height: 180,
            age: 29,
            gender: 'male',
            activityLevel: 'moderate',
            goalType: 'maintain',
          },
        });

      expect(withMetricsRes.status).toBe(200);
      expect(withMetricsRes.body).toMatchObject({
        id: userId,
        goalsConfigured: true,
        dailyGoals: {
          calories: 2400,
          proteinGrams: 180.5,
          carbsGrams: 240,
          fatGrams: 75,
          waterMl: 3000,
        },
        bodyMetrics: {
          weight: 78,
          height: 180,
          age: 29,
          gender: 'male',
          activityLevel: 'moderate',
          goalType: 'maintain',
        },
      });

      const nullMetricsRes = await request(app)
        .put('/api/v1/users/me/goals')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({
          dailyCalories: 2200,
          dailyProteinGrams: 165,
          dailyCarbsGrams: 220,
          dailyFatGrams: 70,
          dailyWaterMl: 2800,
          bodyMetrics: null,
        });

      expect(nullMetricsRes.status).toBe(200);
      expect(nullMetricsRes.body.goalsConfigured).toBe(true);
      expect(nullMetricsRes.body.bodyMetrics).toBeNull();
      expect(nullMetricsRes.body.dailyGoals).toEqual({
        calories: 2200,
        proteinGrams: 165,
        carbsGrams: 220,
        fatGrams: 70,
        waterMl: 2800,
      });

      const dbUser = await prisma.user.findUnique({ where: { id: userId } });
      expect(dbUser?.bodyMetrics).toBeNull();
    });
  });

  describe('PATCH /api/v1/users/settings', () => {
    it('updates languagePreference and merges notificationPreferences without wiping existing keys', async () => {
      const { accessToken } = await registerTestUser();

      const res = await request(app)
        .patch('/api/v1/users/settings')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({
          languagePreference: 'he',
          notificationPreferences: {
            skippedMealsEnabled: false,
          },
        });

      expect(res.status).toBe(200);
      expect(res.body.settings).toEqual({
        languagePreference: 'he',
        timezone: 'UTC',
        notificationPreferences: {
          skippedMealsEnabled: false,
          hydrationAlertsEnabled: true,
          quietHours: {
            startTime: '22:00',
            endTime: '08:00',
          },
        },
      });
    });
  });

  describe('DELETE /api/v1/users/me', () => {
    it('deletes the user and cascades to Meal and HydrationLog rows, then returns 404 on subsequent GET /me', async () => {
      const { accessToken, userId } = await registerTestUser();

      const seededMeal = await prisma.meal.create({
        data: {
          userId,
          clientId: 'client-meal-cascade-test-1',
          timestampEpochMillis: BigInt(Date.now()),
          rawInput: '2 eggs and toast',
          openingText: 'Logged 2 eggs and toast.',
          items: [{ name: 'Eggs', calories: 140 }],
          totals: { calories: 250, proteinGrams: 16, carbsGrams: 20, fatGrams: 12, waterMl: 0 },
        },
      });

      const seededHydration = await prisma.hydrationLog.create({
        data: {
          userId,
          date: '2026-11-25',
          waterMl: 750,
        },
      });

      const deleteRes = await request(app).delete('/api/v1/users/me').set('Authorization', `Bearer ${accessToken}`);

      expect(deleteRes.status).toBe(204);

      const [remainingUser, remainingMeal, remainingHydration] = await Promise.all([
        prisma.user.findUnique({ where: { id: userId } }),
        prisma.meal.findUnique({ where: { id: seededMeal.id } }),
        prisma.hydrationLog.findUnique({ where: { id: seededHydration.id } }),
      ]);

      expect(remainingUser).toBeNull();
      expect(remainingMeal).toBeNull();
      expect(remainingHydration).toBeNull();

      const afterDeleteGetRes = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${accessToken}`);

      expect(afterDeleteGetRes.status).toBe(404);
      expect(afterDeleteGetRes.body).toEqual({ error: 'User not found' });
    });
  });
});
