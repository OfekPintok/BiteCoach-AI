import { z } from 'zod';
import dotenv from 'dotenv';

// Loads variables from server/.env into process.env
dotenv.config();

const envSchema = z.object({
    NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),
    PORT: z.string().default('3000'),
    DATABASE_URL: z.string().min(1, 'DATABASE_URL is required'),
    JWT_SECRET: z.string().min(1, 'JWT_SECRET is required'),
    GEMINI_API_KEY: z.string().optional(),
    GOOGLE_CLIENT_ID: z.string().optional(),
});

export const env = envSchema.parse(process.env);