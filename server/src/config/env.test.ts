import { describe, expect, it, vi } from 'vitest';
import { parseEnv } from './env';

const baseEnv = {
  DATABASE_URL: 'postgresql://user:pass@localhost:5432/bitecoach',
  JWT_SECRET: 'test-jwt-secret',
};

describe('parseEnv AI configuration validation', () => {
  it('fails in production when GEMINI_API_KEY is missing', () => {
    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'production',
      }),
    ).toThrow(/GEMINI_API_KEY/);
  });

  it('fails when GEMINI_API_KEY is set without GEMINI_MODEL', () => {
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
  });

  it('passes in production when both GEMINI_API_KEY and GEMINI_MODEL are set', () => {
    const parsed = parseEnv({
      ...baseEnv,
      NODE_ENV: 'production',
      GEMINI_API_KEY: '  test-key  ',
      GEMINI_MODEL: '  gemini-test-model  ',
      AI_PROVIDER_TIMEOUT_MS: '12000',
    });

    expect(parsed.GEMINI_API_KEY).toBe('test-key');
    expect(parsed.GEMINI_MODEL).toBe('gemini-test-model');
    expect(parsed.AI_PROVIDER_TIMEOUT_MS).toBe(12000);
  });

  it('passes silently in test and development when both Gemini vars are omitted', () => {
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
      expect(testEnv.GEMINI_MODEL).toBeUndefined();
      expect(testEnv.AI_PROVIDER_TIMEOUT_MS).toBe(9000);
      expect(devEnv.GEMINI_API_KEY).toBeUndefined();
      expect(devEnv.GEMINI_MODEL).toBeUndefined();
      expect(devEnv.AI_PROVIDER_TIMEOUT_MS).toBe(9000);
      expect(warnSpy).not.toHaveBeenCalled();
      expect(logSpy).not.toHaveBeenCalled();
    } finally {
      warnSpy.mockRestore();
      logSpy.mockRestore();
    }
  });

  it('rejects invalid AI_PROVIDER_TIMEOUT_MS values', () => {
    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
        AI_PROVIDER_TIMEOUT_MS: '0',
      }),
    ).toThrow();

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
        AI_PROVIDER_TIMEOUT_MS: '-100',
      }),
    ).toThrow();

    expect(() =>
      parseEnv({
        ...baseEnv,
        NODE_ENV: 'test',
        AI_PROVIDER_TIMEOUT_MS: '12.5',
      }),
    ).toThrow();
  });
});
