import { randomUUID } from 'node:crypto';
import request from 'supertest';
import { afterAll, describe, expect, it } from 'vitest';
import { app } from '../../app';
import { prisma } from '../../config/prisma';
import { cleanupUsersByEmail, signUserToken, uniqueEmail } from '../../test/testHelpers';

describe('Users module HTTP integration', () => {
  const createdEmails: string[] = [];

  async function registerTestUser(prefix = 'users-mod', name = 'Test User') {
    const email = uniqueEmail(prefix);
    createdEmails.push(email);
    const res = await request(app).post('/api/v1/auth/register').send({
      email,
      password: 'password123',
      name,
    });
    expect(res.status).toBe(201);
    return {
      email,
      accessToken: res.body.accessToken as string,
      userId: res.body.user.id as string,
    };
  }

  afterAll(async () => {
    await cleanupUsersByEmail(createdEmails);
    await prisma.$disconnect();
  });

  it('returns 401 for unauthenticated requests across all /api/v1/users endpoints', async () => {
    const getRes = await request(app).get('/api/v1/users/me');
    expect(getRes.status).toBe(401);

    const putRes = await request(app).put('/api/v1/users/me/goals').send({});
    expect(putRes.status).toBe(401);

    const patchRes = await request(app).patch('/api/v1/users/settings').send({});
    expect(patchRes.status).toBe(401);

    const delRes = await request(app).delete('/api/v1/users/me');
    expect(delRes.status).toBe(401);
  });

  describe('GET /api/v1/users/me', () => {
    it('returns 200 with nested dailyGoals and settings and omits passwordHash', async () => {
      const { accessToken, userId, email } = await registerTestUser('users-getme');

      const res = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${accessToken}`);

      expect(res.status).toBe(200);
      expect(res.body).toEqual({
        id: userId,
        email,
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

    it('returns 404 when valid JWT references a non-existent user', async () => {
      const orphanToken = signUserToken('clnonexistentuser0000000000');
      const res = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${orphanToken}`);

      expect(res.status).toBe(404);
    });
  });

  describe('PUT /api/v1/users/me/goals', () => {
    it('updates macro/water goals, sets goalsConfigured to true, and supports setting bodyMetrics to null', async () => {
      const { accessToken, userId } = await registerTestUser('users-goals');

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

    it('returns 400 when goals payload violates schema constraints', async () => {
      const { accessToken } = await registerTestUser('users-goals-bad');

      const res = await request(app)
        .put('/api/v1/users/me/goals')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({
          dailyCalories: 0,
          dailyProteinGrams: -10,
          dailyCarbsGrams: 200,
          dailyFatGrams: 50,
          dailyWaterMl: -500,
        });

      expect(res.status).toBe(400);
    });
  });

  describe('PATCH /api/v1/users/settings', () => {
    it('updates name, timezone, languagePreference, and merges notificationPreferences without wiping existing keys', async () => {
      const { accessToken } = await registerTestUser('users-settings');

      const res = await request(app)
        .patch('/api/v1/users/settings')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({
          name: 'Updated Name',
          languagePreference: 'he',
          timezone: 'Asia/Jerusalem',
          notificationPreferences: {
            skippedMealsEnabled: false,
          },
        });

      expect(res.status).toBe(200);
      expect(res.body.name).toBe('Updated Name');
      expect(res.body.settings).toEqual({
        languagePreference: 'he',
        timezone: 'Asia/Jerusalem',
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

    it('returns 400 for invalid languagePreference', async () => {
      const { accessToken } = await registerTestUser('users-settings-bad');

      const res = await request(app)
        .patch('/api/v1/users/settings')
        .set('Authorization', `Bearer ${accessToken}`)
        .send({ languagePreference: 'fr' });

      expect(res.status).toBe(400);
    });
  });

  describe('DELETE /api/v1/users/me & Referential Integrity', () => {
    it('deletes the user and cascades to dependent Meal rows, then returns 404 on subsequent GET /me', async () => {
      const { accessToken, userId } = await registerTestUser('users-delete');

      const seededMeal = await prisma.meal.create({
        data: {
          userId,
          clientId: randomUUID(),
          timestampEpochMillis: BigInt(Date.now()),
          rawInput: '2 eggs and toast',
          openingText: 'Logged 2 eggs and toast.',
          items: [],
          totals: { calories: 250, proteinGrams: 16, carbsGrams: 20, fatGrams: 12, waterMl: 0 },
        },
      });

      const deleteRes = await request(app)
        .delete('/api/v1/users/me')
        .set('Authorization', `Bearer ${accessToken}`);

      expect(deleteRes.status).toBe(204);

      const [remainingUser, remainingMeal] = await Promise.all([
        prisma.user.findUnique({ where: { id: userId } }),
        prisma.meal.findUnique({ where: { id: seededMeal.id } }),
      ]);

      expect(remainingUser).toBeNull();
      expect(remainingMeal).toBeNull();

      const afterDeleteGetRes = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${accessToken}`);

      expect(afterDeleteGetRes.status).toBe(404);
    });

    it('isolates profile mutations and deletion across tenants', async () => {
      const userA = await registerTestUser('users-iso-a', 'User A');
      const userB = await registerTestUser('users-iso-b', 'User B');

      await request(app)
        .patch('/api/v1/users/settings')
        .set('Authorization', `Bearer ${userB.accessToken}`)
        .send({ name: 'Changed B', languagePreference: 'he' });

      const delB = await request(app)
        .delete('/api/v1/users/me')
        .set('Authorization', `Bearer ${userB.accessToken}`);
      expect(delB.status).toBe(204);

      const getA = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${userA.accessToken}`);
      expect(getA.status).toBe(200);
      expect(getA.body.name).toBe('User A');
      expect(getA.body.settings.languagePreference).toBe('en');
    });
  });
});
