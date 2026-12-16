import jwt from 'jsonwebtoken';
import request from 'supertest';
import { OAuth2Client } from 'google-auth-library';
import { afterAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { app } from '../../app';
import { env } from '../../config/env';
import { prisma } from '../../config/prisma';
import { cleanupUsersByEmail, uniqueEmail } from '../../test/testHelpers';

describe('Auth module HTTP integration', () => {
  const createdEmails: string[] = [];

  const trackEmail = (prefix: string): string => {
    const email = uniqueEmail(prefix);
    createdEmails.push(email);
    return email;
  };

  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterAll(async () => {
    vi.restoreAllMocks();
    await cleanupUsersByEmail(createdEmails);
    await prisma.$disconnect();
  });

  describe('POST /api/v1/auth/register', () => {
    it('creates a new user and returns 201 with verifiable JWT accessToken and user without passwordHash', async () => {
      const email = trackEmail('auth-reg');
      const res = await request(app)
        .post('/api/v1/auth/register')
        .send({
          email: `  ${email.toUpperCase()}  `,
          password: 'password123',
          name: 'Alice',
        });

      expect(res.status).toBe(201);
      expect(typeof res.body.accessToken).toBe('string');
      expect(res.body.accessToken.length).toBeGreaterThan(0);

      const decoded = jwt.verify(res.body.accessToken, env.JWT_SECRET) as { userId: string };
      expect(decoded.userId).toBe(res.body.user.id);

      expect(res.body.user).toMatchObject({
        email,
        name: 'Alice',
        goalsConfigured: false,
      });
      expect(typeof res.body.user.id).toBe('string');
      expect('passwordHash' in res.body.user).toBe(false);
    });

    it('returns 409 when registering a duplicate email including uppercase variants', async () => {
      const email = trackEmail('auth-dup');

      const first = await request(app).post('/api/v1/auth/register').send({
        email,
        password: 'password123',
        name: 'Alice',
      });
      expect(first.status).toBe(201);

      const duplicate = await request(app).post('/api/v1/auth/register').send({
        email: email.toUpperCase(),
        password: 'password123',
        name: 'Alice Duplicate',
      });
      expect(duplicate.status).toBe(409);
      expect(typeof duplicate.body.error).toBe('string');
    });

    it('returns 400 on invalid email or short password', async () => {
      const badEmail = await request(app).post('/api/v1/auth/register').send({
        email: 'not-an-email',
        password: 'password123',
      });
      expect(badEmail.status).toBe(400);

      const shortPass = await request(app).post('/api/v1/auth/register').send({
        email: uniqueEmail('auth-short'),
        password: '123',
      });
      expect(shortPass.status).toBe(400);
    });
  });

  describe('POST /api/v1/auth/login', () => {
    it('returns 200 with accessToken and user for valid credentials (case-insensitive email)', async () => {
      const email = trackEmail('auth-login');
      const reg = await request(app).post('/api/v1/auth/register').send({
        email,
        password: 'secretPassword1',
        name: 'Bob',
      });
      expect(reg.status).toBe(201);

      const res = await request(app)
        .post('/api/v1/auth/login')
        .send({
          email: `  ${email.toUpperCase()} `,
          password: 'secretPassword1',
        });

      expect(res.status).toBe(200);
      expect(typeof res.body.accessToken).toBe('string');
      const decoded = jwt.verify(res.body.accessToken, env.JWT_SECRET) as { userId: string };
      expect(decoded.userId).toBe(reg.body.user.id);
      expect(res.body.user).toMatchObject({
        id: reg.body.user.id,
        email,
        name: 'Bob',
        goalsConfigured: false,
      });
      expect('passwordHash' in res.body.user).toBe(false);
    });

    it('returns 401 when password is incorrect or user does not exist', async () => {
      const email = trackEmail('auth-wrongpw');
      await request(app).post('/api/v1/auth/register').send({
        email,
        password: 'secretPassword1',
        name: 'Bob',
      });

      const wrongPass = await request(app).post('/api/v1/auth/login').send({
        email,
        password: 'wrongPassword',
      });
      expect(wrongPass.status).toBe(401);
      expect(typeof wrongPass.body.error).toBe('string');

      const unknownUser = await request(app).post('/api/v1/auth/login').send({
        email: uniqueEmail('auth-nonexistent'),
        password: 'secretPassword1',
      });
      expect(unknownUser.status).toBe(401);
    });

    it('returns 400 when payload fails schema validation', async () => {
      const res = await request(app).post('/api/v1/auth/login').send({
        email: 'bad-email',
        password: '',
      });
      expect(res.status).toBe(400);
    });
  });

  describe('POST /api/v1/auth/google', () => {
    it('creates user and returns 200 when Google ID token is valid', async () => {
      const email = trackEmail('auth-google');
      vi.spyOn(OAuth2Client.prototype, 'verifyIdToken').mockResolvedValueOnce({
        getPayload: () => ({
          email: email.toUpperCase(),
          name: 'Google User',
          email_verified: true,
        }),
      } as never);

      const res = await request(app).post('/api/v1/auth/google').send({
        idToken: 'valid-google-id-token',
      });

      expect(res.status).toBe(200);
      expect(typeof res.body.accessToken).toBe('string');
      expect(res.body.user).toMatchObject({
        email,
        name: 'Google User',
        goalsConfigured: false,
      });
      expect('passwordHash' in res.body.user).toBe(false);
    });

    it('returns 401 when Google ID token verification throws', async () => {
      vi.spyOn(OAuth2Client.prototype, 'verifyIdToken').mockRejectedValueOnce(
        new Error('Invalid token'),
      );

      const res = await request(app).post('/api/v1/auth/google').send({
        idToken: 'invalid-google-id-token',
      });

      expect(res.status).toBe(401);
      expect(typeof res.body.error).toBe('string');
    });

    it('returns 400 when idToken is missing or empty', async () => {
      const res = await request(app).post('/api/v1/auth/google').send({ idToken: '' });
      expect(res.status).toBe(400);
    });
  });
});
