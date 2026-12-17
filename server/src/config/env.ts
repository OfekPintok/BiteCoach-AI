import { z } from 'zod';
import dotenv from 'dotenv';

// Loads variables from server/.env into process.env
dotenv.config();

const optionalTrimmedString = z
  .string()
  .trim()
  .optional()
  .transform((value) => (value && value.length > 0 ? value : undefined));

const envSchema = z
  .object({
    NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),
    PORT: z.string().default('3000'),
    DATABASE_URL: z.string().min(1, 'DATABASE_URL is required'),
    JWT_SECRET: z.string().min(1, 'JWT_SECRET is required'),
    GEMINI_API_KEY: optionalTrimmedString,
    GEMINI_MODEL: optionalTrimmedString,
    AI_PROVIDER_TIMEOUT_MS: z.preprocess(
      (value) => (value === '' || value === undefined ? undefined : value),
      z.coerce.number().int().positive().default(9000),
    ),
    GOOGLE_CLIENT_ID: z.string().optional(),
  })
  .superRefine((data, ctx) => {
    if (data.GEMINI_API_KEY && !data.GEMINI_MODEL) {
      ctx.addIssue({
        code: 'custom',
        path: ['GEMINI_MODEL'],
        message: 'GEMINI_MODEL is required when GEMINI_API_KEY is set',
      });
    }

    if (data.NODE_ENV === 'production' && !data.GEMINI_API_KEY) {
      ctx.addIssue({
        code: 'custom',
        path: ['GEMINI_API_KEY'],
        message: 'GEMINI_API_KEY is required in production',
      });
    }
  });

export type Env = z.infer<typeof envSchema>;

export const parseEnv = (rawEnv: NodeJS.ProcessEnv): Env => envSchema.parse(rawEnv);

export const env = parseEnv(process.env);