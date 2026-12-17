import { describe, expect, it, vi } from 'vitest';
import { AiError } from './ai.errors';
import { AiService } from './ai.service';
import { LlmProvider } from './providers/llm.provider';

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

describe('AiService', () => {
  it('throws SERVICE_UNAVAILABLE (503) when no providers are configured', async () => {
    const service = new AiService({ providers: [], providerTimeoutMs: 1000 });

    await expect(service.parseMeal({ text: 'apple' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'SERVICE_UNAVAILABLE',
      statusCode: 503,
    });
  });

  it('returns normalized ParseMealResponse on provider success', async () => {
    const provider: LlmProvider = {
      name: 'mock-gemini',
      parseMeal: vi.fn().mockResolvedValue(validMealJson),
    };
    const service = new AiService({ providers: [provider], providerTimeoutMs: 1000 });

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
  });

  it('throws NOT_A_MEAL (422) when provider returns isMeal: false', async () => {
    const provider: LlmProvider = {
      name: 'mock-gemini',
      parseMeal: vi.fn().mockResolvedValue('{"isMeal": false}'),
    };
    const service = new AiService({ providers: [provider], providerTimeoutMs: 1000 });

    await expect(service.parseMeal({ text: 'what is the capital of France?' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'NOT_A_MEAL',
      statusCode: 422,
    });
  });

  it('maps upstream error, invalid JSON, and Zod failure to UPSTREAM_FAILED (502) without logging meal text', async () => {
    const warn = vi.fn();
    const cases: Array<() => Promise<string>> = [
      () => Promise.reject(new Error('500 upstream failure')),
      () => Promise.resolve('{invalid json'),
      () => Promise.resolve(JSON.stringify({ isMeal: true, openingText: 'hi', items: [], coachTip: 'tip' })),
    ];

    for (const impl of cases) {
      warn.mockClear();
      const provider: LlmProvider = {
        name: 'mock-gemini',
        parseMeal: vi.fn().mockImplementation(impl),
      };
      const service = new AiService({
        providers: [provider],
        providerTimeoutMs: 1000,
        logger: { warn },
      });

      const secretMealText = 'secret-meal-text-do-not-log';
      await expect(service.parseMeal({ text: secretMealText })).rejects.toMatchObject({
        name: 'AiError',
        code: 'UPSTREAM_FAILED',
        statusCode: 502,
      });

      expect(warn).toHaveBeenCalledTimes(1);
      const serializedLog = JSON.stringify(warn.mock.calls[0]);
      expect(serializedLog).not.toContain(secretMealText);
      expect(warn.mock.calls[0][0]).toMatchObject({
        provider: 'mock-gemini',
        reason: 'UPSTREAM_FAILED',
      });
    }
  });

  it('throws TIMEOUT (504) when provider exceeds providerTimeoutMs', async () => {
    const warn = vi.fn();
    const provider: LlmProvider = {
      name: 'mock-gemini',
      parseMeal: vi.fn().mockImplementation(
        (_input, signal: AbortSignal) =>
          new Promise<string>((_resolve, reject) => {
            signal.addEventListener(
              'abort',
              () => reject(new Error('aborted by timeout')),
              { once: true },
            );
          }),
      ),
    };
    const service = new AiService({
      providers: [provider],
      providerTimeoutMs: 30,
      logger: { warn },
    });

    await expect(service.parseMeal({ text: 'slow meal' })).rejects.toMatchObject({
      name: 'AiError',
      code: 'TIMEOUT',
      statusCode: 504,
    });

    expect(warn).toHaveBeenCalledWith(
      expect.objectContaining({
        provider: 'mock-gemini',
        reason: 'TIMEOUT',
      }),
      expect.any(String),
    );
  });

  it('rethrows caller abort cleanly without mapping to TIMEOUT', async () => {
    const callerController = new AbortController();
    const provider: LlmProvider = {
      name: 'mock-gemini',
      parseMeal: vi.fn().mockImplementation(
        (_input, signal: AbortSignal) =>
          new Promise<string>((_resolve, reject) => {
            signal.addEventListener(
              'abort',
              () => {
                const err = new Error('client disconnected');
                err.name = 'AbortError';
                reject(err);
              },
              { once: true },
            );
          }),
      ),
    };
    const service = new AiService({ providers: [provider], providerTimeoutMs: 5000 });

    const promise = service.parseMeal({ text: 'pasta' }, { signal: callerController.signal });
    setTimeout(() => callerController.abort(), 15);

    try {
      await promise;
      expect.unreachable('Expected parseMeal to reject on caller abort');
    } catch (err) {
      expect(err).not.toBeInstanceOf(AiError);
      expect((err as Error).name).toBe('AbortError');
    }
  });
});
