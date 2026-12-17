import { NextFunction, Request, Response } from 'express';
import { ParseMealRequestSchema } from './ai.dto';
import { AiError } from './ai.errors';
import { AiService } from './ai.service';

export const createAiController = (aiService: AiService) => {
  const parseMeal = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    const parsed = ParseMealRequestSchema.safeParse(req.body);
    if (!parsed.success) {
      next(parsed.error);
      return;
    }

    const controller = new AbortController();
    const onClose = (): void => {
      if (!res.writableEnded) {
        controller.abort();
      }
    };
    res.on('close', onClose);

    try {
      const result = await aiService.parseMeal(parsed.data, { signal: controller.signal });
      if (controller.signal.aborted || res.writableEnded) {
        return;
      }
      res.status(200).json(result);
    } catch (err) {
      if (controller.signal.aborted || res.writableEnded) {
        return;
      }
      if (err instanceof AiError) {
        res.status(err.statusCode).json({ error: err.message });
        return;
      }
      next(err);
    } finally {
      res.off('close', onClose);
    }
  };

  return { parseMeal };
};
