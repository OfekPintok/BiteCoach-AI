import { Router } from 'express';
import { createAiController } from './ai.controller';
import { AiService } from './ai.service';

export const createAiRouter = (aiService: AiService): Router => {
  const router = Router();
  const controller = createAiController(aiService);

  router.post('/parse', controller.parseMeal);

  return router;
};
