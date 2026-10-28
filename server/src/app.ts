import cors from 'cors';
import {healthRouter} from "./modules/health/health.routes";
import {globalErrorHandler} from "./middlewares/error.middleware";
import express from 'express';

export const app = express();

app.use(cors());
app.use(express.json());

app.use('/api/health', healthRouter)

app.use(globalErrorHandler)