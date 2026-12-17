import { describe, expect, it } from 'vitest';
import { createProviders } from './createProviders';
import { GeminiProvider } from './gemini.provider';
import { OpenAiCompatibleProvider } from './openaiCompatible.provider';

describe('createProviders', () => {
  it('returns an empty array when no providers are configured', () => {
    expect(createProviders({})).toEqual([]);
    expect(
      createProviders({
        GEMINI_API_KEY: 'key-only',
        GROQ_MODEL: 'model-only',
        OPENROUTER_API_KEY: '   ',
        OPENROUTER_MODEL: 'or-model',
      }),
    ).toEqual([]);
  });

  it('orders configured providers strictly as Gemini -> Groq -> OpenRouter', () => {
    const providers = createProviders({
      OPENROUTER_API_KEY: 'or-key',
      OPENROUTER_MODEL: 'or-model',
      GROQ_API_KEY: 'groq-key',
      GROQ_MODEL: 'groq-model',
      GEMINI_API_KEY: 'gemini-key',
      GEMINI_MODEL: 'gemini-model',
    });

    expect(providers.map((p) => p.name)).toEqual(['gemini', 'groq', 'openrouter']);
    expect(providers[0]).toBeInstanceOf(GeminiProvider);
    expect(providers[1]).toBeInstanceOf(OpenAiCompatibleProvider);
    expect(providers[2]).toBeInstanceOf(OpenAiCompatibleProvider);
  });

  it('preserves relative order when only a subset of providers is configured', () => {
    const groqAndOpenRouter = createProviders({
      GROQ_API_KEY: 'groq-key',
      GROQ_MODEL: 'groq-model',
      OPENROUTER_API_KEY: 'or-key',
      OPENROUTER_MODEL: 'or-model',
    });
    expect(groqAndOpenRouter.map((p) => p.name)).toEqual(['groq', 'openrouter']);

    const geminiAndOpenRouter = createProviders({
      GEMINI_API_KEY: 'gemini-key',
      GEMINI_MODEL: 'gemini-model',
      OPENROUTER_API_KEY: 'or-key',
      OPENROUTER_MODEL: 'or-model',
    });
    expect(geminiAndOpenRouter.map((p) => p.name)).toEqual(['gemini', 'openrouter']);
  });
});
