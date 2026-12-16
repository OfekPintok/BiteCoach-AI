import { randomUUID } from 'node:crypto';
import { NextFunction, Request, Response } from 'express';
import { logger, runWithRequestContext } from '../utils/logger';

const HEALTHCHECK_PATH = '/api/health';
const REQUEST_ID_REGEX = /^[a-zA-Z0-9_-]{1,64}$/;

const isHealthcheckRequest = (req: Request): boolean => {
  const pathname = req.originalUrl.split('?')[0];
  return pathname === HEALTHCHECK_PATH || pathname === `${HEALTHCHECK_PATH}/`;
};

export const requestContextMiddleware = (req: Request, res: Response, next: NextFunction): void => {
  const incomingRequestId = req.header('x-request-id')?.trim();
  const requestId =
    incomingRequestId && REQUEST_ID_REGEX.test(incomingRequestId)
      ? incomingRequestId
      : randomUUID();

  res.setHeader('X-Request-Id', requestId);

  const startTime = process.hrtime.bigint();

  res.on('finish', () => {
    if (isHealthcheckRequest(req)) {
      return;
    }

    const durationMs = Math.round(Number(process.hrtime.bigint() - startTime) / 1e6);

    runWithRequestContext({ requestId }, () => {
      logger.info(
        {
          method: req.method,
          path: req.originalUrl,
          statusCode: res.statusCode,
          durationMs,
        },
        'Request completed',
      );
    });
  });

  runWithRequestContext({ requestId }, () => {
    next();
  });
};
