import cors from 'cors';
import express from 'express';
import { healthRouter } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import { usersRouter } from './modules/users/users.routes';
import { globalErrorHandler, notFoundHandler } from './middlewares/error.middleware';
import { requestContextMiddleware } from './middlewares/requestContext.middleware';
import { mealsRouter } from "./modules/meals/meals.router";

export const app = express();

app.use(requestContextMiddleware);
app.use(cors());
app.use(express.json({ limit: '100kb' }));

app.use('/api/health', healthRouter);
app.use('/api/v1/auth', authRouter);
app.use('/api/v1/users', usersRouter);
app.use('/api/v1/meals', mealsRouter);

app.use(notFoundHandler);
app.use(globalErrorHandler);
