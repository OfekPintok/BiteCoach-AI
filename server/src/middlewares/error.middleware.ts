import { Request, Response, NextFunction } from 'express';
import { AppError } from '../core/AppError';

function isPrismaErrorWithCode(err: unknown, code: string): boolean {
  return typeof err === 'object' && err !== null && 'code' in err && (err as { code?: unknown }).code === code;
}

export const globalErrorHandler = (err: unknown, _req: Request, res: Response, next: NextFunction): void => {
  if (res.headersSent) {
    next(err);
    return;
  }

  if (err instanceof AppError) {
    res.status(err.statusCode).json({ error: err.message });
    return;
  }

  if (isPrismaErrorWithCode(err, 'P2002')) {
    res.status(409).json({ error: 'Resource already exists' });
    return;
  }

  console.error('[EXPRESS_ERROR] Unhandled request error:', err);
  res.status(500).json({ error: 'Internal Server Error' });
};
