import { describe, expect, it, vi } from 'vitest';
import { parseEnv } from './env';

const baseEnv = {
  DATABASE_URL: 'postgresql://user:pass@localhost:5432/bitecoach',
  JWT_SECRET: 'test-jwt-secret',
};

describe('parseEnv AI configuration validation', () => {
  it('fails in production when zero provider keys are configured', () => {
    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'production',
      }),
    ).toThrow(/GEMINI_API_KEY.*GROQ_API_KEY.*OPENROUTER_API_KEY/);
  });

  it('passes in production with ONLY Gemini configured', () => {
    const parsed = parseEnv({
      ...baseEnv,
      NODE_ENV: 'production',
      GEMINI_API_KEY: '  gemini-key  ',
      GEMINI_MODEL: '  test-gemini-model  ',
      AI_PROVIDER_TIMEOUT_MS: '12000',
      AI_TOTAL_TIMEOUT_MS: '25000',
    });

    expect(parsed.GEMINI_API_KEY).toBe('gemini-key');
    expect(parsed.GEMINI_MODEL).toBe('test-gemini-model');
    expect(parsed.GROQ_API_KEY).toBeUndefined();
    expect(parsed.OPENROUTER_API_KEY).toBeUndefined();
    expect(parsed.GROQ_BASE_URL).toBe('https://api.groq.com/openai/v1');
    expect(parsed.OPENROUTER_BASE_URL).toBe('https://openrouter.ai/api/v1');
    expect(parsed.AI_PROVIDER_TIMEOUT_MS).toBe(12000);
    expect(parsed.AI_TOTAL_TIMEOUT_MS).toBe(25000);
  });

  it('passes in production with ONLY Groq configured', () => {
    const parsed = parseEnv({
      ...baseEnv,
      NODE_ENV: 'production',
      GROQ_API_KEY: '  groq-key  ',
      GROQ_MODEL: '  test-groq-model  ',
    });

    expect(parsed.GROQ_API_KEY).toBe('groq-key');
    expect(parsed.GROQ_MODEL).toBe('test-groq-model');
    expect(parsed.GROQ_BASE_URL).toBe('https://api.groq.com/openai/v1');
  });

  it('passes in production with ONLY OpenRouter configured', () => {
    const parsed = parseEnv({
      ...baseEnv,
      NODE_ENV: 'production',
      OPENROUTER_API_KEY: '  openrouter-key  ',
      OPENROUTER_MODEL: '  test-openrouter-model  ',
    });

    expect(parsed.OPENROUTER_API_KEY).toBe('openrouter-key');
    expect(parsed.OPENROUTER_MODEL).toBe('test-openrouter-model');
    expect(parsed.OPENROUTER_BASE_URL).toBe('https://openrouter.ai/api/v1');
  });

  it('fails when any provider key is set without its matching *_MODEL', () => {
    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'development',
        GEMINI_API_KEY: 'test-key',
      }),
    ).toThrow(/GEMINI_MODEL/);

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'production',
        GEMINI_API_KEY: 'test-key',
        GEMINI_MODEL: '   ',
      }),
    ).toThrow(/GEMINI_MODEL/);

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'development',
        GROQ_API_KEY: 'test-groq-key',
      }),
    ).toThrow(/GROQ_MODEL/);

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'production',
        GROQ_API_KEY: 'test-groq-key',
        GROQ_MODEL: '   ',
      }),
    ).toThrow(/GROQ_MODEL/);

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'development',
        OPENROUTER_API_KEY: 'test-or-key',
      }),
    ).toThrow(/OPENROUTER_MODEL/);

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'production',
        OPENROUTER_API_KEY: 'test-or-key',
        OPENROUTER_MODEL: '   ',
      }),
    ).toThrow(/OPENROUTER_MODEL/);
  });

  it('fails when GROQ_BASE_URL or OPENROUTER_BASE_URL is not a valid URL', () => {
    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
        GROQ_BASE_URL: 'not-a-url',
      }),
    ).toThrow();

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
        OPENROUTER_BASE_URL: 'ftp//missing-colon',
      }),
    ).toThrow();
  });

  it('passes silently in test and development when zero provider keys are configured', () => {
    const warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {});
    const logSpy = vi.spyOn(console, 'log').mockImplementation(() => {});

    try {
      const testEnv = parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
      });
      const devEnv = parseEnv({
        ...baseEnv,
        NODE_ENV: 'development',
      });

      expect(testEnv.GEMINI_API_KEY).toBeUndefined();
      expect(testEnv.GROQ_API_KEY).toBeUndefined();
      expect(testEnv.OPENROUTER_API_KEY).toBeUndefined();
      expect(testEnv.AI_PROVIDER_TIMEOUT_MS).toBe(9000);
      expect(testEnv.AI_TOTAL_TIMEOUT_MS).toBe(20000);
      expect(testEnv.GROQ_BASE_URL).toBe('https://api.groq.com/openai/v1');
      expect(testEnv.OPENROUTER_BASE_URL).toBe('https://openrouter.ai/api/v1');

      expect(devEnv.GEMINI_API_KEY).toBeUndefined();
      expect(devEnv.GROQ_API_KEY).toBeUndefined();
      expect(devEnv.OPENROUTER_API_KEY).toBeUndefined();
      expect(devEnv.AI_PROVIDER_TIMEOUT_MS).toBe(9000);
      expect(devEnv.AI_TOTAL_TIMEOUT_MS).toBe(20000);

      expect(warnSpy).not.toHaveBeenCalled();
      expect(logSpy).not.toHaveBeenCalled();
    } finally {
      warnSpy.mockRestore();
      logSpy.mockRestore();
    }
  });

  it('rejects invalid AI_PROVIDER_TIMEOUT_MS and AI_TOTAL_TIMEOUT_MS values', () => {
    for (const field of ['AI_PROVIDER_TIMEOUT_MS', 'AI_TOTAL_TIMEOUT_MS'] as const) {
      expect(() =>
        parseEnv({
          ...baseEnv,
          NODE_ENV: 'test',
          [field]: '0',
        }),
      ).toThrow();

      expect(() =>
        parseEnv({
          ...baseEnv,
          NODE_ENV: 'test',
          [field]: '-100',
        }),
      ).toThrow();

      expect(() =>
        parseEnv({
          ...baseEnv,
          NODE_ENV: 'test',
          [field]: '12.5',
        }),
      ).toThrow();
    }
  });
});
