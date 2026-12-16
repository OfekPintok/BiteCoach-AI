import { Request, Response, NextFunction } from 'express';
import { AppError } from '../core/AppError';
import { logger } from '../utils/logger';

export function isPrismaErrorWithCode(err: unknown, code: string): boolean {
  return typeof err === 'object' && err !== null && 'code' in err && (err as { code?: unknown }).code === code;
}

export const globalErrorHandler = (err: unknown, req: Request, res: Response, next: NextFunction): void => {
  if (res.headersSent) {
    next(err);
    return;
  }

  if (err instanceof AppError) {
    const context = { err, statusCode: err.statusCode, method: req.method, path: req.originalUrl };
    if (err.statusCode >= 500) {
      logger.error(context, 'Application server error');
    } else {
      logger.warn(context, 'Client error');
    }
    res.status(err.statusCode).json({ error: err.message });
    return;
  }

  if (isPrismaErrorWithCode(err, 'P2002')) {
    logger.warn({ err, statusCode: 409, method: req.method, path: req.originalUrl }, 'Resource already exists');
    res.status(409).json({ error: 'Resource already exists' });
    return;
  }

  logger.error({ err, statusCode: 500, method: req.method, path: req.originalUrl }, 'Unhandled request error');
  res.status(500).json({ error: 'Internal Server Error' });
};
