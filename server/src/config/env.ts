import { z } from 'zod';
import dotenv from 'dotenv';

// Loads variables from server/.env into process.env
dotenv.config();

const optionalTrimmedString = z
  .string()
  .trim()
  .optional()
  .transform((value) => (value && value.length > 0 ? value : undefined));

const optionalUrlWithDefault = (defaultUrl: string) =>
  z.preprocess((value) => {
    if (typeof value === 'string') {
      const trimmed = value.trim();
      return trimmed.length > 0 ? trimmed : undefined;
    }
    return value;
  }, z.string().url().default(defaultUrl));

const positiveIntWithDefault = (defaultValue: number) =>
  z.preprocess(
    (value) => (value === '' || value === undefined ? undefined : value),
    z.coerce.number().int().positive().default(defaultValue),
  );

const envSchema = z
  .object({
    NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),
    PORT: z.string().default('3000'),
    DATABASE_URL: z.string().min(1, 'DATABASE_URL is required'),
    JWT_SECRET: z.string().min(1, 'JWT_SECRET is required'),
    GEMINI_API_KEY: optionalTrimmedString,
    GEMINI_MODEL: optionalTrimmedString,
    GROQ_API_KEY: optionalTrimmedString,
    GROQ_MODEL: optionalTrimmedString,
    GROQ_BASE_URL: optionalUrlWithDefault('https://api.groq.com/openai/v1'),
    OPENROUTER_API_KEY: optionalTrimmedString,
    OPENROUTER_MODEL: optionalTrimmedString,
    OPENROUTER_BASE_URL: optionalUrlWithDefault('https://openrouter.ai/api/v1'),
    AI_PROVIDER_TIMEOUT_MS: positiveIntWithDefault(9000),
    AI_TOTAL_TIMEOUT_MS: positiveIntWithDefault(20000),
    GOOGLE_CLIENT_ID: z.string().optional(),
  })
  .superRefine((data, ctx) => {
    const providerPairs = [
      {
        keyName: 'GEMINI_API_KEY',
        modelName: 'GEMINI_MODEL',
        apiKey: data.GEMINI_API_KEY,
        model: data.GEMINI_MODEL,
      },
      {
        keyName: 'GROQ_API_KEY',
        modelName: 'GROQ_MODEL',
        apiKey: data.GROQ_API_KEY,
        model: data.GROQ_MODEL,
      },
      {
        keyName: 'OPENROUTER_API_KEY',
        modelName: 'OPENROUTER_MODEL',
        apiKey: data.OPENROUTER_API_KEY,
        model: data.OPENROUTER_MODEL,
      },
    ] as const;

    for (const pair of providerPairs) {
      if (pair.apiKey && !pair.model) {
        ctx.addIssue({
          code: 'custom',
          path: [pair.modelName],
          message: `${pair.modelName} is required when ${pair.keyName} is set`,
        });
      }
    }

    const hasAnyProviderKey = providerPairs.some((pair) => Boolean(pair.apiKey));
    if (data.NODE_ENV === 'production' && !hasAnyProviderKey) {
      ctx.addIssue({
        code: 'custom',
        path: ['GEMINI_API_KEY'],
        message:
          'At least one AI provider key (GEMINI_API_KEY, GROQ_API_KEY, or OPENROUTER_API_KEY) is required in production',
      });
    }
  });

export type Env = z.infer<typeof envSchema>;

export const parseEnv = (rawEnv: NodeJS.ProcessEnv): Env => envSchema.parse(rawEnv);

export const env = parseEnv(process.env);
