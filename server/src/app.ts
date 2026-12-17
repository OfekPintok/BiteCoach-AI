import cors from 'cors';
import express, { Express } from 'express';
import { env } from './config/env';
import { healthRouter } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import { usersRouter } from './modules/users/users.routes';
import { globalErrorHandler, notFoundHandler } from './middlewares/error.middleware';
import { requestContextMiddleware } from './middlewares/requestContext.middleware';
import { requireAuth } from './middlewares/requireAuth.middleware';
import { mealsRouter } from './modules/meals/meals.router';
import { createAiRouter } from './modules/ai/ai.routes';
import { AiService } from './modules/ai/ai.service';
import { createProviders } from './modules/ai/providers/createProviders';
import { logger } from './utils/logger';

export interface CreateAppDeps {
  aiService?: AiService;
}

export const createApp = (deps?: CreateAppDeps): Express => {
  const application = express();

  const resolvedAiService =
    deps?.aiService ??
    new AiService({
      providers: createProviders(env),
      providerTimeoutMs: env.AI_PROVIDER_TIMEOUT_MS,
      totalTimeoutMs: env.AI_TOTAL_TIMEOUT_MS,
      logger,
    });

  application.use(requestContextMiddleware);
  application.use(cors());
  application.use(express.json({ limit: '100kb' }));

  application.use('/api/health', healthRouter);
  application.use('/api/v1/auth', authRouter);
  application.use('/api/v1/users', usersRouter);
  application.use('/api/v1/meals', mealsRouter);
  application.use('/sdk/v1/ai', requireAuth, createAiRouter(resolvedAiService));

  application.use(notFoundHandler);
  application.use(globalErrorHandler);

  return application;
};

export const app = createApp();
