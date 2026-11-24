import cors from 'cors';
import express from 'express';
import { healthRouter } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import { globalErrorHandler } from './middlewares/error.middleware';

export const app = express();

app.use(cors());
app.use(express.json());

app.use('/api/health', healthRouter);
app.use('/auth', authRouter);

app.use(globalErrorHandler);
