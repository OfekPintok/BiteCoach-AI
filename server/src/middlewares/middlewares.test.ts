import express from 'express';
import jwt from 'jsonwebtoken';
import request from 'supertest';
import { describe, expect, it } from 'vitest';
import { z } from 'zod';
import { app } from '../app';
import { AppError } from '../core/AppError';
import { signTestToken, signUserToken } from '../test/testHelpers';
import { globalErrorHandler, notFoundHandler } from './error.middleware';
import { requireAuth, withAuth } from './requireAuth.middleware';
import { validateBody } from './validate.middleware';

describe('Layer 2 — Cross-cutting middlewares & error pipeline', () => {
  describe('requireAuth & withAuth', () => {
    const authTestApp = express();
    authTestApp.get('/protected', requireAuth, (req, res) => {
      res.status(200).json({ userId: req.userId });
    });
    authTestApp.get(
      '/with-auth-only',
      withAuth(async (req, res) => {
        res.status(200).json({ userId: req.userId });
      }),
    );
    authTestApp.get(
      '/with-auth-protected',
      requireAuth,
      withAuth(async (req, res) => {
        res.status(200).json({ userId: req.userId });
      }),
    );
    authTestApp.get(
      '/with-auth-throws',
      requireAuth,
      withAuth(async () => {
        throw new AppError('Domain failure inside handler', 422);
      }),
    );
    authTestApp.use(globalErrorHandler);

    it('returns 401 when Authorization header is missing', async () => {
      const res = await request(authTestApp).get('/protected');
      expect(res.status).toBe(401);
      expect(res.headers['content-type']).toMatch(/application\/json/);
      expect(typeof res.body.error).toBe('string');
    });

    it('returns 401 for malformed Bearer schemes', async () => {
      const malformedHeaders = ['Basic dXNlcjpwYXNz', 'Token abc123', 'Bearer', 'Bearer '];
      for (const header of malformedHeaders) {
        const res = await request(authTestApp).get('/protected').set('Authorization', header);
        expect(res.status).toBe(401);
        expect(typeof res.body.error).toBe('string');
      }
    });

    it('returns 401 for expired JWT', async () => {
      const expiredToken = signUserToken('user-123', { expiresIn: -10 });
      const res = await request(authTestApp)
        .get('/protected')
        .set('Authorization', `Bearer ${expiredToken}`);
      expect(res.status).toBe(401);
      expect(typeof res.body.error).toBe('string');
    });

    it('returns 401 for tampered JWT or wrong signing secret', async () => {
      const validToken = signUserToken('user-123');
      const parts = validToken.split('.');
      const tampered = `${parts[0]}.${parts[1]}.tamperedSignature`;

      const tamperedRes = await request(authTestApp)
        .get('/protected')
        .set('Authorization', `Bearer ${tampered}`);
      expect(tamperedRes.status).toBe(401);

      const wrongSecretToken = jwt.sign({ userId: 'user-123' }, 'definitely-not-the-real-secret');
      const wrongSecretRes = await request(authTestApp)
        .get('/protected')
        .set('Authorization', `Bearer ${wrongSecretToken}`);
      expect(wrongSecretRes.status).toBe(401);
    });

    it('returns 401 for valid signature with missing, empty, or non-string userId claim', async () => {
      const missingUserId = signTestToken({ sub: 'user-123' });
      const emptyUserId = signTestToken({ userId: '' });
      const numericUserId = signTestToken({ userId: 12345 });

      for (const token of [missingUserId, emptyUserId, numericUserId]) {
        const res = await request(authTestApp)
          .get('/protected')
          .set('Authorization', `Bearer ${token}`);
        expect(res.status).toBe(401);
        expect(typeof res.body.error).toBe('string');
      }
    });

    it('attaches req.userId and succeeds for valid JWT', async () => {
      const token = signUserToken('user-abc-123');
      const res = await request(authTestApp)
        .get('/protected')
        .set('Authorization', `Bearer ${token}`);
      expect(res.status).toBe(200);
      expect(res.body).toEqual({ userId: 'user-abc-123' });
    });

    it('withAuth returns 401 when req.userId is missing', async () => {
      const res = await request(authTestApp).get('/with-auth-only');
      expect(res.status).toBe(401);
      expect(res.body).toEqual({ error: 'Unauthorized' });
    });

    it('withAuth executes handler when authenticated and forwards async errors to globalErrorHandler', async () => {
      const token = signUserToken('user-xyz-789');

      const okRes = await request(authTestApp)
        .get('/with-auth-protected')
        .set('Authorization', `Bearer ${token}`);
      expect(okRes.status).toBe(200);
      expect(okRes.body).toEqual({ userId: 'user-xyz-789' });

      const errRes = await request(authTestApp)
        .get('/with-auth-throws')
        .set('Authorization', `Bearer ${token}`);
      expect(errRes.status).toBe(422);
      expect(errRes.body).toEqual({ error: 'Domain failure inside handler' });
    });
  });

  describe('validateBody', () => {
    const schema = z.object({
      name: z.string().trim().min(2),
      count: z.number().int().positive().default(1),
    });

    const validationApp = express();
    validationApp.use(express.json());
    validationApp.post('/items', validateBody(schema), (req, res) => {
      res.status(200).json(req.body);
    });
    validationApp.use(globalErrorHandler);

    it('returns 400 with structured details on invalid body', async () => {
      const res = await request(validationApp).post('/items').send({ name: 'a', count: -2 });
      expect(res.status).toBe(400);
      expect(res.body.error).toBe('Validation failed');
      expect(Array.isArray(res.body.details)).toBe(true);
      expect(res.body.details.length).toBeGreaterThanOrEqual(2);
    });

    it('replaces req.body with parsed and defaulted values when valid', async () => {
      const res = await request(validationApp).post('/items').send({ name: '  Apple  ' });
      expect(res.status).toBe(200);
      expect(res.body).toEqual({ name: 'Apple', count: 1 });
    });
  });

  describe('globalErrorHandler & notFoundHandler', () => {
    const errorApp = express();
    errorApp.use(express.json());

    errorApp.post('/zod-error', (req, _res, next) => {
      try {
        z.object({ email: z.email(), age: z.number().int().positive() }).parse(req.body);
      } catch (err) {
        next(err);
      }
    });

    errorApp.get('/app-error/:status', (req, _res, next) => {
      const status = Number(req.params.status);
      next(new AppError(`Custom error ${status}`, status));
    });

    errorApp.get('/prisma-p2002', (_req, _res, next) => {
      next({ code: 'P2002', message: 'Unique constraint failed on the fields: (`email`)' });
    });

    errorApp.get('/unhandled-error', () => {
      throw new Error('Sensitive database connection string: postgres://user:secret@host/db');
    });

    errorApp.use(notFoundHandler);
    errorApp.use(globalErrorHandler);

    it('maps ZodError to 400 with structured details', async () => {
      const res = await request(errorApp)
        .post('/zod-error')
        .send({ email: 'not-an-email', age: -5 });

      expect(res.status).toBe(400);
      expect(typeof res.body.error).toBe('string');
      expect(Array.isArray(res.body.details)).toBe(true);
      expect(res.body.details).toEqual(
        expect.arrayContaining([
          expect.objectContaining({ path: 'email', message: expect.any(String) }),
          expect.objectContaining({ path: 'age', message: expect.any(String) }),
        ]),
      );
    });

    it('maps malformed JSON payload to 400 JSON response', async () => {
      const res = await request(errorApp)
        .post('/zod-error')
        .set('Content-Type', 'application/json')
        .send('{"broken": ');

      expect(res.status).toBe(400);
      expect(res.body).toEqual({ error: 'Malformed JSON payload' });
    });

    it('maps AppError to exact HTTP status code and message', async () => {
      for (const status of [400, 403, 404, 409, 503]) {
        const res = await request(errorApp).get(`/app-error/${status}`);
        expect(res.status).toBe(status);
        expect(res.body).toEqual({ error: `Custom error ${status}` });
      }
    });

    it('maps Prisma P2002 error to 409 without leaking DB details', async () => {
      const res = await request(errorApp).get('/prisma-p2002');
      expect(res.status).toBe(409);
      expect(res.body).toEqual({ error: 'Resource already exists' });
    });

    it('maps unhandled errors to 500 without leaking internal message or stack trace', async () => {
      const res = await request(errorApp).get('/unhandled-error');
      expect(res.status).toBe(500);
      expect(res.body).toEqual({ error: 'Internal Server Error' });
      expect(JSON.stringify(res.body)).not.toContain('postgres://');
      expect(JSON.stringify(res.body)).not.toContain('at ');
    });

    it('returns 404 JSON (never HTML) for unknown routes on the real Express app', async () => {
      const getRes = await request(app).get('/api/v1/does-not-exist');
      expect(getRes.status).toBe(404);
      expect(getRes.headers['content-type']).toMatch(/application\/json/);
      expect(getRes.body).toEqual({ error: 'Route GET /api/v1/does-not-exist not found' });

      const postRes = await request(app).post('/completely/unknown');
      expect(postRes.status).toBe(404);
      expect(postRes.headers['content-type']).toMatch(/application\/json/);
      expect(postRes.body).toEqual({ error: 'Route POST /completely/unknown not found' });
    });
  });
});
