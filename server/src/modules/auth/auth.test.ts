import express from 'express';
import request from 'supertest';
import { OAuth2Client } from 'google-auth-library';
import { afterAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { app } from '../../app';
import { prisma } from '../../config/prisma';
import { globalErrorHandler } from '../../middlewares/error.middleware';
import { requireAuth } from '../../middlewares/requireAuth.middleware';

const TEST_EMAILS = ['alice.auth.test@example.com', 'bob.auth.test@example.com', 'google.auth.test@example.com'];

async function cleanupTestUsers(): Promise<void> {
  await prisma.user.deleteMany({
    where: { email: { in: TEST_EMAILS } },
  });
}

describe('Auth module HTTP integration', () => {
  beforeEach(async () => {
    vi.restoreAllMocks();
    await cleanupTestUsers();
  });

  afterAll(async () => {
    vi.restoreAllMocks();
    await cleanupTestUsers();
    await prisma.$disconnect();
  });

  describe('POST /auth/register', () => {
    it('creates a new user and returns 201 with accessToken and user', async () => {
      const res = await request(app).post('/auth/register').send({
        email: '  Alice.Auth.Test@Example.COM  ',
        password: 'password123',
        name: 'Alice',
      });

      expect(res.status).toBe(201);
      expect(typeof res.body.accessToken).toBe('string');
      expect(res.body.accessToken.length).toBeGreaterThan(0);
      expect(res.body.user).toMatchObject({
        email: 'alice.auth.test@example.com',
        name: 'Alice',
        goalsConfigured: false,
      });
      expect(typeof res.body.user.id).toBe('string');
      expect(res.body.user.passwordHash).toBeUndefined();
    });

    it('returns 409 when registering a duplicate email including uppercase variants', async () => {
      const first = await request(app).post('/auth/register').send({
        email: 'alice.auth.test@example.com',
        password: 'password123',
        name: 'Alice',
      });
      expect(first.status).toBe(201);

      const duplicate = await request(app).post('/auth/register').send({
        email: 'ALICE.AUTH.TEST@EXAMPLE.COM',
        password: 'password123',
        name: 'Alice Duplicate',
      });
      expect(duplicate.status).toBe(409);
      expect(duplicate.body).toEqual({ error: 'Email already in use' });
    });
  });

  describe('POST /auth/login', () => {
    it('returns 200 with accessToken and user for valid credentials', async () => {
      await request(app).post('/auth/register').send({
        email: 'bob.auth.test@example.com',
        password: 'secretPassword1',
        name: 'Bob',
      });

      const res = await request(app).post('/auth/login').send({
        email: '  BOB.AUTH.TEST@EXAMPLE.COM ',
        password: 'secretPassword1',
      });

      expect(res.status).toBe(200);
      expect(typeof res.body.accessToken).toBe('string');
      expect(res.body.accessToken.length).toBeGreaterThan(0);
      expect(res.body.user).toMatchObject({
        email: 'bob.auth.test@example.com',
        name: 'Bob',
        goalsConfigured: false,
      });
    });

    it('returns 401 when password is incorrect', async () => {
      await request(app).post('/auth/register').send({
        email: 'bob.auth.test@example.com',
        password: 'secretPassword1',
        name: 'Bob',
      });

      const res = await request(app).post('/auth/login').send({
        email: 'bob.auth.test@example.com',
        password: 'wrongPassword',
      });

      expect(res.status).toBe(401);
      expect(res.body).toEqual({ error: 'Invalid email or password' });
    });
  });

  describe('POST /auth/google', () => {
    it('creates user and returns 200 when Google ID token is valid', async () => {
      vi.spyOn(OAuth2Client.prototype, 'verifyIdToken').mockResolvedValueOnce({
        getPayload: () => ({
          email: 'Google.Auth.Test@Example.com',
          name: 'Google User',
          email_verified: true,
        }),
      } as never);

      const res = await request(app).post('/auth/google').send({
        idToken: 'valid-google-id-token',
      });

      expect(res.status).toBe(200);
      expect(typeof res.body.accessToken).toBe('string');
      expect(res.body.user).toMatchObject({
        email: 'google.auth.test@example.com',
        name: 'Google User',
        goalsConfigured: false,
      });
    });

    it('returns 401 when Google ID token verification throws', async () => {
      vi.spyOn(OAuth2Client.prototype, 'verifyIdToken').mockRejectedValueOnce(new Error('Invalid token'));

      const res = await request(app).post('/auth/google').send({
        idToken: 'invalid-google-id-token',
      });

      expect(res.status).toBe(401);
      expect(res.body).toEqual({ error: 'Invalid Google token' });
    });
  });

  describe('requireAuth middleware', () => {
    const protectedApp = express();
    protectedApp.get('/protected', requireAuth, (req, res) => {
      res.status(200).json({ userId: req.userId });
    });
    protectedApp.use(globalErrorHandler);

    it('returns 401 when Authorization header is missing', async () => {
      const res = await request(protectedApp).get('/protected');
      expect(res.status).toBe(401);
    });

    it('returns 401 when Authorization header is malformed', async () => {
      const basicRes = await request(protectedApp).get('/protected').set('Authorization', 'Basic abc123');
      expect(basicRes.status).toBe(401);

      const emptyBearerRes = await request(protectedApp).get('/protected').set('Authorization', 'Bearer ');
      expect(emptyBearerRes.status).toBe(401);
    });

    it('returns 401 when JWT is invalid', async () => {
      const res = await request(protectedApp).get('/protected').set('Authorization', 'Bearer invalid.jwt.token');
      expect(res.status).toBe(401);
    });

    it('attaches req.userId when JWT is valid', async () => {
      const registerRes = await request(app).post('/auth/register').send({
        email: 'alice.auth.test@example.com',
        password: 'password123',
        name: 'Alice',
      });
      expect(registerRes.status).toBe(201);

      const res = await request(protectedApp)
        .get('/protected')
        .set('Authorization', `Bearer ${registerRes.body.accessToken}`);

      expect(res.status).toBe(200);
      expect(res.body).toEqual({ userId: registerRes.body.user.id });
    });
  });
});
