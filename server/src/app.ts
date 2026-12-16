import cors from 'cors';
import express from 'express';
import { healthRouter } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import { usersRouter } from './modules/users/users.routes';
import { globalErrorHandler } from './middlewares/error.middleware';
import { requestContextMiddleware } from './middlewares/requestContext.middleware';

export const app = express();

app.use(requestContextMiddleware);
app.use(cors());
app.use(express.json());

app.use('/api/health', healthRouter);
app.use('/auth', authRouter);
app.use('/api/v1/users', usersRouter);

app.use(globalErrorHandler);
