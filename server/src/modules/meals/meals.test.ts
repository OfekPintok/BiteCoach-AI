import { randomUUID } from 'node:crypto';
import request from 'supertest';
import { afterAll, describe, expect, it } from 'vitest';
import { app } from '../../app';
import { prisma } from '../../config/prisma';
import {
  buildValidMealPayload,
  cleanupUsersByEmail,
  uniqueEmail,
} from '../../test/testHelpers';

describe('Meals module HTTP integration', () => {
  const createdEmails: string[] = [];

  async function registerUser(prefix: string) {
    const email = uniqueEmail(prefix);
    createdEmails.push(email);
    const res = await request(app).post('/api/v1/auth/register').send({
      email,
      password: 'password123',
      name: `User ${prefix}`,
    });
    expect(res.status).toBe(201);
    return {
      userId: res.body.user.id as string,
      accessToken: res.body.accessToken as string,
      email,
    };
  }

  afterAll(async () => {
    await cleanupUsersByEmail(createdEmails);
    await prisma.$disconnect();
  });

  describe('Authentication guard', () => {
    it('returns 401 for unauthenticated requests to all /api/v1/meals endpoints', async () => {
      expect((await request(app).get('/api/v1/meals?date=2026-06-15')).status).toBe(401);
      expect(
        (await request(app).get('/api/v1/meals/summary?from=2026-06-15&to=2026-06-15')).status,
      ).toBe(401);
      expect((await request(app).post('/api/v1/meals').send(buildValidMealPayload())).status).toBe(
        401,
      );
      expect(
        (await request(app).patch('/api/v1/meals/clxyz1234567890abcdefghij').send({})).status,
      ).toBe(401);
      expect((await request(app).delete('/api/v1/meals/clxyz1234567890abcdefghij')).status).toBe(
        401,
      );
    });
  });

  describe('Full CRUD lifecycle (POST -> GET -> PATCH -> DELETE)', () => {
    it('creates, lists, updates, and deletes a meal with exact contract shapes and status codes', async () => {
      const user = await registerUser('meals-crud');
      const payload = buildValidMealPayload({
        timestampEpochMillis: Date.UTC(2026, 5, 15, 12, 30, 0),
      });

      // 1. CREATE (POST -> 201)
      const createRes = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send(payload);

      expect(createRes.status).toBe(201);
      expect(typeof createRes.body.serverId).toBe('string');
      expect(createRes.body.serverId.length).toBeGreaterThanOrEqual(20);
      expect(createRes.body).toMatchObject({
        clientId: payload.clientId,
        timestampEpochMillis: payload.timestampEpochMillis,
        rawInput: payload.rawInput,
        openingText: payload.openingText,
        items: payload.items,
        totals: payload.totals,
        coachTip: payload.coachTip,
        note: payload.note,
        source: 'AI',
        chatInteractions: payload.chatInteractions,
      });

      const serverId = createRes.body.serverId as string;

      // 2. LIST (GET -> 200)
      const listRes = await request(app)
        .get('/api/v1/meals')
        .query({ date: '2026-06-15', timezone: 'UTC' })
        .set('Authorization', `Bearer ${user.accessToken}`);

      expect(listRes.status).toBe(200);
      expect(Array.isArray(listRes.body)).toBe(true);
      expect(listRes.body).toHaveLength(1);
      expect(listRes.body[0].serverId).toBe(serverId);
      expect(listRes.body[0].totals.waterMl).toBe(300);

      // 3. UPDATE (PATCH -> 200)
      const updatedTotals = {
        calories: 520,
        proteinGrams: 55,
        carbsGrams: 50,
        fatGrams: 10,
        waterMl: 500,
      };
      const patchRes = await request(app)
        .patch(`/api/v1/meals/${serverId}`)
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({
          totals: updatedTotals,
          note: null,
          source: 'MANUAL_EDITED',
          coachTip: 'Updated tip',
        });

      expect(patchRes.status).toBe(200);
      expect(patchRes.body).toMatchObject({
        serverId,
        clientId: payload.clientId,
        totals: updatedTotals,
        note: null,
        source: 'MANUAL_EDITED',
        coachTip: 'Updated tip',
      });

      // 4. DELETE (DELETE -> 204)
      const deleteRes = await request(app)
        .delete(`/api/v1/meals/${serverId}`)
        .set('Authorization', `Bearer ${user.accessToken}`);

      expect(deleteRes.status).toBe(204);

      // Verify meal is gone from list and second DELETE returns 404
      const afterDeleteList = await request(app)
        .get('/api/v1/meals')
        .query({ date: '2026-06-15', timezone: 'UTC' })
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(afterDeleteList.status).toBe(200);
      expect(afterDeleteList.body).toEqual([]);

      const secondDelete = await request(app)
        .delete(`/api/v1/meals/${serverId}`)
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(secondDelete.status).toBe(404);
    });

    it('applies DTO defaults on POST when optional fields are omitted', async () => {
      const user = await registerUser('meals-defaults');
      const clientId = randomUUID();

      const res = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({
          clientId,
          timestampEpochMillis: Date.UTC(2026, 5, 16, 9, 0, 0),
          rawInput: 'Black coffee',
          openingText: 'Logged black coffee.',
          items: [],
          totals: {
            calories: 5,
            proteinGrams: 0,
            carbsGrams: 0,
            fatGrams: 0,
          },
        });

      expect(res.status).toBe(201);
      expect(res.body).toMatchObject({
        clientId,
        coachTip: '',
        note: null,
        source: 'AI',
        chatInteractions: [],
        totals: {
          calories: 5,
          proteinGrams: 0,
          carbsGrams: 0,
          fatGrams: 0,
          waterMl: 0,
        },
      });
    });

    it('returns 400 for invalid meal IDs, invalid bodies, and invalid query params, and 404 for unknown CUID2', async () => {
      const user = await registerUser('meals-validation');

      const badPost = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({ clientId: 'not-a-uuid' });
      expect(badPost.status).toBe(400);

      const badIdPatch = await request(app)
        .patch('/api/v1/meals/not-a-cuid')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({ note: 'hi' });
      expect(badIdPatch.status).toBe(400);

      const badIdDelete = await request(app)
        .delete('/api/v1/meals/not-a-cuid')
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(badIdDelete.status).toBe(400);

      const missingMealPatch = await request(app)
        .patch('/api/v1/meals/clnonexistentmeal0000000000')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({ note: 'hi' });
      expect(missingMealPatch.status).toBe(404);

      const badListQuery = await request(app)
        .get('/api/v1/meals')
        .query({ date: '2026-02-30', timezone: 'UTC' })
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(badListQuery.status).toBe(400);

      const badSummaryRange = await request(app)
        .get('/api/v1/meals/summary')
        .query({ from: '2026-06-20', to: '2026-06-15', timezone: 'UTC' })
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(badSummaryRange.status).toBe(400);

      const badSummaryTz = await request(app)
        .get('/api/v1/meals/summary')
        .query({ from: '2026-06-15', to: '2026-06-15', timezone: 'Invalid/Zone' })
        .set('Authorization', `Bearer ${user.accessToken}`);
      expect(badSummaryTz.status).toBe(400);
    });
  });

  describe('Idempotency (duplicate clientId)', () => {
    it('returns 200 with the existing record on duplicate clientId for the same user without creating duplicates', async () => {
      const user = await registerUser('meals-idemp');
      const payload = buildValidMealPayload();

      const first = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send(payload);
      expect(first.status).toBe(201);

      const duplicate = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${user.accessToken}`)
        .send({
          ...payload,
          rawInput: 'Modified duplicate attempt',
        });

      expect(duplicate.status).toBe(200);
      expect(duplicate.body.serverId).toBe(first.body.serverId);
      expect(duplicate.body.clientId).toBe(payload.clientId);

      const dbCount = await prisma.meal.count({
        where: { userId: user.userId, clientId: payload.clientId },
      });
      expect(dbCount).toBe(1);
    });

    it('allows two different users to submit the same clientId (scoped by @@unique([userId, clientId]))', async () => {
      const userA = await registerUser('meals-shared-cid-a');
      const userB = await registerUser('meals-shared-cid-b');
      const sharedClientId = randomUUID();

      const resA = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${userA.accessToken}`)
        .send(buildValidMealPayload({ clientId: sharedClientId }));
      expect(resA.status).toBe(201);

      const resB = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${userB.accessToken}`)
        .send(buildValidMealPayload({ clientId: sharedClientId }));
      expect(resB.status).toBe(201);
      expect(resB.body.serverId).not.toBe(resA.body.serverId);
    });
  });

  describe('Cross-tenant isolation (Security)', () => {
    it('prevents User B from reading, updating, or deleting User A meals and leaves User A data untouched', async () => {
      const userA = await registerUser('meals-sec-a');
      const userB = await registerUser('meals-sec-b');

      const mealPayload = buildValidMealPayload({
        timestampEpochMillis: Date.UTC(2026, 6, 10, 12, 0, 0),
        rawInput: 'User A secret meal',
      });

      const createA = await request(app)
        .post('/api/v1/meals')
        .set('Authorization', `Bearer ${userA.accessToken}`)
        .send(mealPayload);
      expect(createA.status).toBe(201);
      const mealIdA = createA.body.serverId as string;

      // User B list does not see User A's meal
      const listB = await request(app)
        .get('/api/v1/meals')
        .query({ date: '2026-07-10', timezone: 'UTC' })
        .set('Authorization', `Bearer ${userB.accessToken}`);
      expect(listB.status).toBe(200);
      expect(listB.body).toEqual([]);

      // User B summary does not include User A's meal
      const summaryB = await request(app)
        .get('/api/v1/meals/summary')
        .query({ from: '2026-07-10', to: '2026-07-10', timezone: 'UTC' })
        .set('Authorization', `Bearer ${userB.accessToken}`);
      expect(summaryB.status).toBe(200);
      expect(summaryB.body).toEqual([]);

      // User B PATCH on User A's meal must fail with 404 or 403
      const patchB = await request(app)
        .patch(`/api/v1/meals/${mealIdA}`)
        .set('Authorization', `Bearer ${userB.accessToken}`)
        .send({ rawInput: 'Hacked by User B', note: 'pwned' });
      expect([403, 404]).toContain(patchB.status);

      // User B DELETE on User A's meal must fail with 404 or 403
      const deleteB = await request(app)
        .delete(`/api/v1/meals/${mealIdA}`)
        .set('Authorization', `Bearer ${userB.accessToken}`);
      expect([403, 404]).toContain(deleteB.status);

      // User A's meal remains completely untouched
      const dbMeal = await prisma.meal.findUnique({ where: { id: mealIdA } });
      expect(dbMeal).not.toBeNull();
      expect(dbMeal?.rawInput).toBe('User A secret meal');
      expect(dbMeal?.note).toBe(mealPayload.note);
    });
  });

  describe('Timezone bucketing & /summary aggregation accuracy', () => {
    it('buckets midnight-boundary meals accurately in Asia/Jerusalem across GET /meals and GET /meals/summary', async () => {
      const user = await registerUser('meals-tz');
      const tz = 'Asia/Jerusalem'; // Winter 2026-01-15 is UTC+2 => local midnight is 22:00:00Z previous UTC day

      const mealsToLog = [
        {
          // 2026-01-14 23:59:59.999 Asia/Jerusalem -> belongs to 2026-01-14
          timestampEpochMillis: Date.UTC(2026, 0, 14, 21, 59, 59, 999),
          rawInput: 'Late night snack Jan 14',
          totals: { calories: 200, proteinGrams: 10, carbsGrams: 20, fatGrams: 8, waterMl: 150 },
        },
        {
          // 2026-01-15 00:00:00.000 Asia/Jerusalem -> belongs to 2026-01-15
          timestampEpochMillis: Date.UTC(2026, 0, 14, 22, 0, 0, 0),
          rawInput: 'Midnight meal Jan 15',
          totals: { calories: 400, proteinGrams: 30.5, carbsGrams: 40, fatGrams: 12.5, waterMl: 500 },
        },
        {
          // 2026-01-15 23:59:59.999 Asia/Jerusalem -> belongs to 2026-01-15
          timestampEpochMillis: Date.UTC(2026, 0, 15, 21, 59, 59, 999),
          rawInput: 'Late dinner Jan 15',
          totals: { calories: 600, proteinGrams: 45.25, carbsGrams: 55.5, fatGrams: 18, waterMl: 350 },
        },
        {
          // 2026-01-16 00:00:00.000 Asia/Jerusalem -> belongs to 2026-01-16
          timestampEpochMillis: Date.UTC(2026, 0, 15, 22, 0, 0, 0),
          rawInput: 'Midnight meal Jan 16',
          totals: { calories: 300, proteinGrams: 15, carbsGrams: 30, fatGrams: 10, waterMl: 250 },
        },
      ];

      for (const m of mealsToLog) {
        const res = await request(app)
          .post('/api/v1/meals')
          .set('Authorization', `Bearer ${user.accessToken}`)
          .send(
            buildValidMealPayload({
              timestampEpochMillis: m.timestampEpochMillis,
              rawInput: m.rawInput,
              totals: m.totals,
            }),
          );
        expect(res.status).toBe(201);
      }

      // List for 2026-01-15 in Asia/Jerusalem should contain ONLY the 2 Jan 15 meals
      const jan15List = await request(app)
        .get('/api/v1/meals')
        .query({ date: '2026-01-15', timezone: tz })
        .set('Authorization', `Bearer ${user.accessToken}`);

      expect(jan15List.status).toBe(200);
      expect(jan15List.body).toHaveLength(2);
      const inputs = (jan15List.body as Array<{ rawInput: string }>).map((m) => m.rawInput);
      expect(inputs).toEqual(expect.arrayContaining(['Midnight meal Jan 15', 'Late dinner Jan 15']));

      // Summary for 2026-01-14 .. 2026-01-16 in Asia/Jerusalem
      const summaryRes = await request(app)
        .get('/api/v1/meals/summary')
        .query({ from: '2026-01-14', to: '2026-01-16', timezone: tz })
        .set('Authorization', `Bearer ${user.accessToken}`);

      expect(summaryRes.status).toBe(200);
      expect(summaryRes.body).toEqual([
        {
          date: '2026-01-14',
          totalCalories: 200,
          totalProteinGrams: 10,
          totalCarbsGrams: 20,
          totalFatGrams: 8,
          totalWaterMl: 150,
          mealCount: 1,
        },
        {
          date: '2026-01-15',
          totalCalories: 1000,
          totalProteinGrams: 75.75,
          totalCarbsGrams: 95.5,
          totalFatGrams: 30.5,
          totalWaterMl: 850,
          mealCount: 2,
        },
        {
          date: '2026-01-16',
          totalCalories: 300,
          totalProteinGrams: 15,
          totalCarbsGrams: 30,
          totalFatGrams: 10,
          totalWaterMl: 250,
          mealCount: 1,
        },
      ]);
    });
  });
});
