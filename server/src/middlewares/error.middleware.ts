import { Request, Response, NextFunction } from 'express';
import { ZodError } from 'zod';
import { AppError } from '../core/AppError';
import { logger } from '../utils/logger';

export function isPrismaErrorWithCode(err: unknown, code: string): boolean {
  return typeof err === 'object' && err !== null && 'code' in err && (err as { code?: unknown }).code === code;
}

const isMalformedJsonError = (err: unknown): boolean =>
    err instanceof SyntaxError && 'body' in err;

export const globalErrorHandler = (err: unknown, req: Request, res: Response, next: NextFunction): void => {
  if (res.headersSent) {
    next(err);
    return;
  }

  const baseContext = { method: req.method, path: req.path };

  if (err instanceof ZodError) {
    const details = err.issues.map((issue) => ({
      path: issue.path.join('.'),
      message: issue.message,
    }));
    logger.warn({ ...baseContext, statusCode: 400, issues: details }, 'Validation failed');
    res.status(400).json({
      error: details[0]?.message ?? 'Invalid request data',
      details,
    });
    return;
  }

  if (isMalformedJsonError(err)) {
    logger.warn({ ...baseContext, statusCode: 400 }, 'Malformed JSON payload');
    res.status(400).json({ error: 'Malformed JSON payload' });
    return;
  }

  if (err instanceof AppError) {
    const context = { ...baseContext, err, statusCode: err.statusCode };
    if (err.statusCode >= 500) {
      logger.error(context, 'Application server error');
    } else {
      logger.warn(context, 'Client error');
    }
    res.status(err.statusCode).json({ error: err.message });
    return;
  }

  if (isPrismaErrorWithCode(err, 'P2002')) {
    logger.warn({ ...baseContext, err, statusCode: 409 }, 'Resource already exists');
    res.status(409).json({ error: 'Resource already exists' });
    return;
  }

  logger.error({ ...baseContext, err, statusCode: 500 }, 'Unhandled request error');
  res.status(500).json({ error: 'Internal Server Error' });
};

export const notFoundHandler = (req: Request, _res: Response, next: NextFunction): void => {
  next(new AppError(`Route ${req.method} ${req.path} not found`, 404));
};