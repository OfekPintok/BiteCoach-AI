import { NextFunction, Request, Response } from 'express';
import { ParseMealRequestSchema } from './ai.dto';
import { AiError } from './ai.errors';
import { AiService } from './ai.service';

/**
 * Links client disconnects to an `AbortSignal` passed into `AiService`.
 * Uses `res.on('close')` guarded by `!res.writableEnded` because in modern Node `req.on('close')`
 * fires as soon as the request body finishes reading rather than when the client disconnects.
 */
const wireClientDisconnectAbort = (res: Response): { signal: AbortSignal; cleanup: () => void } => {
  const controller = new AbortController();
  const onClose = (): void => {
    if (!res.writableEnded) {
      controller.abort();
    }
  };
  res.on('close', onClose);

  return {
    signal: controller.signal,
    cleanup: () => {
      res.off('close', onClose);
    },
  };
};

const handleParseMealError = (err: unknown, res: Response, next: NextFunction): void => {
  if (err instanceof AiError) {
    res.status(err.statusCode).json({ error: err.message });
    return;
  }
  next(err);
};

export const createAiController = (aiService: AiService) => {
  const parseMeal = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    const parsed = ParseMealRequestSchema.safeParse(req.body);
    if (!parsed.success) {
      next(parsed.error);
      return;
    }

    const disconnect = wireClientDisconnectAbort(res);

    try {
      const result = await aiService.parseMeal(parsed.data, { signal: disconnect.signal });
      if (disconnect.signal.aborted || res.writableEnded) {
        return;
      }
      res.status(200).json(result);
    } catch (err) {
      if (disconnect.signal.aborted || res.writableEnded) {
        return;
      }
      handleParseMealError(err, res, next);
    } finally {
      disconnect.cleanup();
    }
  };

  return { parseMeal };
};
