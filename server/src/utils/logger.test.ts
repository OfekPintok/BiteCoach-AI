import { Writable } from 'node:stream';
import express from 'express';
import request from 'supertest';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AppError } from '../core/AppError';
import { globalErrorHandler } from '../middlewares/error.middleware';
import { requestContextMiddleware } from '../middlewares/requestContext.middleware';
import { buildLoggerOptions, createLogger, logger, runWithRequestContext } from './logger';

const createMemoryDestination = () => {
  const records: Array<Record<string, unknown>> = [];
  const stream = new Writable({
    write(chunk, _encoding, callback) {
      const line = chunk.toString().trim();
      if (line) {
        records.push(JSON.parse(line) as Record<string, unknown>);
      }
      callback();
    },
  });
  return { stream, records };
};

describe('logger', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('attaches requestId via AsyncLocalStorage mixin across async boundaries and omits it outside', async () => {
    const { stream, records } = createMemoryDestination();
    const testLogger = createLogger(stream);

    testLogger.info('outside context');

    await runWithRequestContext({ requestId: 'req-123' }, async () => {
      await Promise.resolve();
      testLogger.info('inside async context');
    });

    expect(records).toHaveLength(2);
    expect(records[0].requestId).toBeUndefined();
    expect(records[1].requestId).toBe('req-123');
    expect(records[1].msg).toBe('inside async context');
  });

  it('redacts sensitive fields with [REDACTED]', () => {
    const { stream, records } = createMemoryDestination();
    const testLogger = createLogger(stream);

    testLogger.info(
      {
        payload: {
          password: 'secret-password',
          token: 'tok',
          accessToken: 'acc',
          refreshToken: 'ref',
          secret: 'sec',
          apiKey: 'key',
          authorization: 'Bearer abc',
          cookie: 'sid=123',
        },
        req: {
          headers: {
            authorization: 'Bearer header-token',
            cookie: 'session=xyz',
          },
        },
      },
      'sensitive log',
    );

    expect(records).toHaveLength(1);
    const payload = records[0].payload as Record<string, unknown>;
    expect(payload.password).toBe('[REDACTED]');
    expect(payload.token).toBe('[REDACTED]');
    expect(payload.accessToken).toBe('[REDACTED]');
    expect(payload.refreshToken).toBe('[REDACTED]');
    expect(payload.secret).toBe('[REDACTED]');
    expect(payload.apiKey).toBe('[REDACTED]');
    expect(payload.authorization).toBe('[REDACTED]');
    expect(payload.cookie).toBe('[REDACTED]');

    const reqObj = records[0].req as { headers: Record<string, unknown> };
    expect(reqObj.headers.authorization).toBe('[REDACTED]');
    expect(reqObj.headers.cookie).toBe('[REDACTED]');
  });

  it('serializes Error objects under err', () => {
    const { stream, records } = createMemoryDestination();
    const testLogger = createLogger(stream);

    testLogger.error({ err: new Error('boom') }, 'failure');

    expect(records).toHaveLength(1);
    const errObj = records[0].err as Record<string, unknown>;
    expect(errObj.type).toBe('Error');
    expect(errObj.message).toBe('boom');
    expect(typeof errObj.stack).toBe('string');
  });

  it('enables pino-pretty transport only in development', () => {
    const devOptions = buildLoggerOptions('development');
    const prodOptions = buildLoggerOptions('production');
    const testOptions = buildLoggerOptions('test');

    expect(devOptions.transport).toEqual({
      target: 'pino-pretty',
      options: {
        colorize: true,
        translateTime: 'SYS:standard',
        ignore: 'pid,hostname',
      },
    });
    expect(prodOptions.transport).toBeUndefined();
    expect(testOptions.transport).toBeUndefined();
  });

  describe('requestContextMiddleware and globalErrorHandler', () => {
    const buildTestApp = () => {
      const testApp = express();
      testApp.use(requestContextMiddleware);

      testApp.get('/api/health', (_req, res) => {
        res.status(200).json({ status: 'ok' });
      });

      testApp.get('/ok', (_req, res) => {
        res.status(200).json({ ok: true });
      });

      testApp.get('/client-error', () => {
        throw new AppError('Bad request', 400);
      });

      testApp.get('/server-error', () => {
        throw new Error('Unexpected crash');
      });

      testApp.use(globalErrorHandler);
      return testApp;
    };

    it('uses incoming x-request-id, sets X-Request-Id header, and logs request completion', async () => {
      const infoSpy = vi.spyOn(logger, 'info').mockImplementation(() => undefined);
      const testApp = buildTestApp();

      const res = await request(testApp).get('/ok').set('x-request-id', 'custom-id-42');

      expect(res.status).toBe(200);
      expect(res.headers['x-request-id']).toBe('custom-id-42');
      expect(infoSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          method: 'GET',
          path: '/ok',
          statusCode: 200,
          durationMs: expect.any(Number),
        }),
        'Request completed',
      );
    });

    it('generates a UUID when x-request-id is absent and skips completion log for /api/health', async () => {
      const infoSpy = vi.spyOn(logger, 'info').mockImplementation(() => undefined);
      const testApp = buildTestApp();

      const res = await request(testApp).get('/api/health');

      expect(res.status).toBe(200);
      expect(res.headers['x-request-id']).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i);
      expect(infoSpy).not.toHaveBeenCalled();
    });

    it('logs 4xx AppError with logger.warn and 5xx unhandled errors with logger.error', async () => {
      const warnSpy = vi.spyOn(logger, 'warn').mockImplementation(() => undefined);
      const errorSpy = vi.spyOn(logger, 'error').mockImplementation(() => undefined);
      vi.spyOn(logger, 'info').mockImplementation(() => undefined);
      const testApp = buildTestApp();

      const clientRes = await request(testApp).get('/client-error');
      expect(clientRes.status).toBe(400);
      expect(warnSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          err: expect.any(AppError),
          statusCode: 400,
          method: 'GET',
          path: '/client-error',
        }),
        'Client error',
      );

      const serverRes = await request(testApp).get('/server-error');
      expect(serverRes.status).toBe(500);
      expect(errorSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          err: expect.any(Error),
          statusCode: 500,
          method: 'GET',
          path: '/server-error',
        }),
        'Unhandled request error',
      );
    });
  });
});
