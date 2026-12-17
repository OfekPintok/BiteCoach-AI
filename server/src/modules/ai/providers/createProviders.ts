import { GeminiProvider } from './gemini.provider';
import { LlmProvider } from './llm.provider';
import { OpenAiCompatibleProvider } from './openaiCompatible.provider';

export const DEFAULT_GROQ_BASE_URL = 'https://api.groq.com/openai/v1';
export const DEFAULT_OPENROUTER_BASE_URL = 'https://openrouter.ai/api/v1';

export interface ProviderEnvConfig {
  GEMINI_API_KEY?: string;
  GEMINI_MODEL?: string;
  GROQ_API_KEY?: string;
  GROQ_MODEL?: string;
  GROQ_BASE_URL?: string;
  OPENROUTER_API_KEY?: string;
  OPENROUTER_MODEL?: string;
  OPENROUTER_BASE_URL?: string;
}

export const createProviders = (config: ProviderEnvConfig): LlmProvider[] => {
  const providers: LlmProvider[] = [];

  const geminiApiKey = config.GEMINI_API_KEY?.trim();
  const geminiModel = config.GEMINI_MODEL?.trim();
  if (geminiApiKey && geminiModel) {
    providers.push(new GeminiProvider({ apiKey: geminiApiKey, model: geminiModel }));
  }

  const groqApiKey = config.GROQ_API_KEY?.trim();
  const groqModel = config.GROQ_MODEL?.trim();
  if (groqApiKey && groqModel) {
    const groqBaseUrl = config.GROQ_BASE_URL?.trim() || DEFAULT_GROQ_BASE_URL;
    providers.push(
      new OpenAiCompatibleProvider({
        name: 'groq',
        apiKey: groqApiKey,
        baseUrl: groqBaseUrl,
        model: groqModel,
      }),
    );
  }

  const openRouterApiKey = config.OPENROUTER_API_KEY?.trim();
  const openRouterModel = config.OPENROUTER_MODEL?.trim();
  if (openRouterApiKey && openRouterModel) {
    const openRouterBaseUrl = config.OPENROUTER_BASE_URL?.trim() || DEFAULT_OPENROUTER_BASE_URL;
    providers.push(
      new OpenAiCompatibleProvider({
        name: 'openrouter',
        apiKey: openRouterApiKey,
        baseUrl: openRouterBaseUrl,
        model: openRouterModel,
      }),
    );
  }

  return providers;
};
