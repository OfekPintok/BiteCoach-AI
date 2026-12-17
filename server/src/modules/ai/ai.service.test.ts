import { describe, expect, it, vi } from 'vitest';
import { AiError } from './ai.errors';
import { AiService } from './ai.service';
import { LlmProvider } from './providers/llm.provider';
import { ProviderUpstreamError } from './providers/openaiCompatible.provider';

const validMealJson = JSON.stringify({
  isMeal: true,
  openingText: 'Nice lunch!',
  items: [
    {
      name: 'Grilled Chicken',
      emoji: '🍗',
      portionDescription: '1 breast',
      grams: 150,
      macros: {
        calories: 248,
        proteinGrams: 46.5,
        carbsGrams: 0,
        fatGrams: 5.4,
      },
    },
  ],
  coachTip: 'Solid lean protein choice.',
});

const createHangingProvider = (name: string): LlmProvider => ({
  name,
  parseMeal: vi.fn().mockImplementation(
    (_input, signal: AbortSignal) =>
      new Promise<string>((_resolve, reject) => {
        signal.addEventListener(
          'abort',
          () => {
            const err = new Error('aborted');
            err.name = 'AbortError';
            reject(err);
          },
          { once: true },
        );
      }),
  ),
});

describe('AiService', () => {
  it('throws SERVICE_UNAVAILABLE (503) when no providers are configured', async () => {
    const service = new AiService({
      providers: [],
      providerTimeoutMs: 1000,
      totalTimeoutMs: 5000,
    });

    await expect(service.parseMeal({ text: 'apple' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'SERVICE_UNAVAILABLE',
      statusCode: 503,
    });
  });

  it('calls only primary provider when primary succeeds', async () => {
    const primary: LlmProvider = {
      name: 'gemini',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };
    const secondary: LlmProvider = {
      name: 'groq',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };
    const tertiary: LlmProvider = {
      name: 'openrouter',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };

    const service = new AiService({
      providers: [primary, secondary, tertiary],
      providerTimeoutMs: 1000,
      totalTimeoutMs: 5000,
    });

    const result = await service.parseMeal({ text: 'grilled chicken', language: 'en' });

    expect(result.openingText).toBe('Nice lunch!');
    expect(result.items).toHaveLength(1);
    expect(result.items[0].id).toBeTruthy();
    expect(result.totals).toEqual({
      calories: 248,
      proteinGrams: 46.5,
      carbsGrams: 0,
      fatGrams: 5.4,
      waterMl: 0,
    });
    expect(result.coachTip).toBe('Solid lean protein choice.');
    expect(primary.parseMeal).toHaveBeenCalledTimes(1);
    expect(secondary.parseMeal).not.toHaveBeenCalled();
    expect(tertiary.parseMeal).not.toHaveBeenCalled();
  });

  it('falls back across Gemini -> Groq -> OpenRouter on 429, 500, timeout, invalid JSON, and Zod errors', async () => {
    const warn = vi.fn();

    const failureModes: Array<() => LlmProvider> = [
      () => ({
        name: 'gemini',
        parseMeal: vi.fn().mockRejectedValue(
          new ProviderUpstreamError({ provider: 'gemini', statusCode: 429, message: 'rate limit' }),
        ),
      }),
      () => ({
        name: 'gemini',
        parseMeal: vi.fn().mockRejectedValue(
          new ProviderUpstreamError({ provider: 'gemini', statusCode: 500, message: 'server error' }),
        ),
      }),
      () => createHangingProvider('gemini'),
      () => ({
        name: 'gemini',
        parseMeal: vi.fn().mockResolvedValue('{invalid json'),
      }),
      () => ({
        name: 'gemini',
        parseMeal: vi
          .fn()
          .mockResolvedValue(
            JSON.stringify({ isMeal: true, openingText: 'hi', items: [], coachTip: 'tip' }),
          ),
      }),
    ];

    for (const makePrimary of failureModes) {
      warn.mockClear();
      const primary = makePrimary();
      const secondary: LlmProvider = {
        name: 'groq',
        parseMeal: vi.fn().mockRejectedValue(
          new ProviderUpstreamError({ provider: 'groq', statusCode: 503, message: 'unavailable' }),
        ),
      };
      const tertiary: LlmProvider = {
        name: 'openrouter',
        parseMeal: vi.fn().mockResolvedValue(validMealJson),
      };

      const service = new AiService({
        providers: [primary, secondary, tertiary],
        providerTimeoutMs: 30,
        totalTimeoutMs: 2000,
        logger: { warn },
      });

      const secretMealText = 'secret-meal-text-do-not-log';
      const result = await service.parseMeal({ text: secretMealText, language: 'en' });

      expect(result.items).toHaveLength(1);
      expect(primary.parseMeal).toHaveBeenCalledTimes(1);
      expect(secondary.parseMeal).toHaveBeenCalledTimes(1);
      expect(tertiary.parseMeal).toHaveBeenCalledTimes(1);

      expect(warn).toHaveBeenCalledTimes(2);
      expect(warn.mock.calls[0][0]).toMatchObject({
        provider: 'gemini',
        fallbackUsed: false,
      });
      expect(warn.mock.calls[1][0]).toMatchObject({
        provider: 'groq',
        fallbackUsed: true,
        statusCode: 503,
        reason: 'UPSTREAM_FAILED',
      });
      expect(JSON.stringify(warn.mock.calls)).not.toContain(secretMealText);
    }
  });

  it('stops chain immediately on NOT_A_MEAL (422) without calling fallback providers', async () => {
    const primary: LlmProvider = {
      name: 'gemini',
      parseMeal: vi.fn().mockResolvedValue('{"isMeal": false}'),
    };
    const secondary: LlmProvider = {
      name: 'groq',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };
    const tertiary: LlmProvider = {
      name: 'openrouter',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };

    const service = new AiService({
      providers: [primary, secondary, tertiary],
      providerTimeoutMs: 1000,
      totalTimeoutMs: 5000,
    });

    await expect(
      service.parseMeal({ text: 'what is the capital of France?' }),
    ).rejects.toMatchObject({
      name: 'AiError',
      code: 'NOT_A_MEAL',
      statusCode: 422,
    });

    expect(primary.parseMeal).toHaveBeenCalledTimes(1);
    expect(secondary.parseMeal).not.toHaveBeenCalled();
    expect(tertiary.parseMeal).not.toHaveBeenCalled();
  });

  it('stops chain immediately on caller AbortSignal without fallback or mapping to TIMEOUT', async () => {
    const callerController = new AbortController();
    const primary = createHangingProvider('gemini');
    const secondary: LlmProvider = {
      name: 'groq',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };

    const service = new AiService({
      providers: [primary, secondary],
      providerTimeoutMs: 5000,
      totalTimeoutMs: 10000,
    });

    const promise = service.parseMeal({ text: 'pasta' }, { signal: callerController.signal });
    setTimeout(() => callerController.abort(), 15);

    try {
      await promise;
      expect.unreachable('Expected parseMeal to reject on caller abort');
    } catch (err) {
      expect(err).not.toBeInstanceOf(AiError);
      expect((err as Error).name).toBe('AbortError');
    }

    expect(primary.parseMeal).toHaveBeenCalledTimes(1);
    expect(secondary.parseMeal).not.toHaveBeenCalled();
  });

  it('stops chain cleanly with TIMEOUT (504) when overall totalTimeoutMs budget expires', async () => {
    const primary = createHangingProvider('gemini');
    const secondary = createHangingProvider('groq');
    const tertiary: LlmProvider = {
      name: 'openrouter',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };

    const service = new AiService({
      providers: [primary, secondary, tertiary],
      providerTimeoutMs: 100,
      totalTimeoutMs: 40,
    });

    await expect(service.parseMeal({ text: 'slow meal' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'TIMEOUT',
      statusCode: 504,
    });

    expect(primary.parseMeal).toHaveBeenCalledTimes(1);
    expect(secondary.parseMeal).not.toHaveBeenCalled();
    expect(tertiary.parseMeal).not.toHaveBeenCalled();
  });

  it('throws UPSTREAM_FAILED (502) when all providers fail with non-timeout errors', async () => {
    const primary = createHangingProvider('gemini');
    const secondary: LlmProvider = {
      name: 'groq',
      parseMeal: vi.fn().mockRejectedValue(
        new ProviderUpstreamError({ provider: 'groq', statusCode: 500, message: 'down' }),
      ),
    };

    const service = new AiService({
      providers: [primary, secondary],
      providerTimeoutMs: 25,
      totalTimeoutMs: 2000,
    });

    await expect(service.parseMeal({ text: 'apple' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'UPSTREAM_FAILED',
      statusCode: 502,
    });
  });

  it('throws TIMEOUT (504) when all providers fail and the last failure is a timeout', async () => {
    const primary: LlmProvider = {
      name: 'gemini',
      parseMeal: vi.fn().mockRejectedValue(
        new ProviderUpstreamError({ provider: 'gemini', statusCode: 429, message: 'quota' }),
      ),
    };
    const secondary = createHangingProvider('groq');

    const service = new AiService({
      providers: [primary, secondary],
      providerTimeoutMs: 30,
      totalTimeoutMs: 2000,
    });

    await expect(service.parseMeal({ text: 'slow meal' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'TIMEOUT',
      statusCode: 504,
    });
  });
});
