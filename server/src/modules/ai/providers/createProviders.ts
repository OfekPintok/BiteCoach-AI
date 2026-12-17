import { GeminiProvider } from './gemini.provider';
import { LlmProvider } from './llm.provider';

export interface ProviderEnvConfig {
  GEMINI_API_KEY?: string;
  GEMINI_MODEL?: string;
}

export const createProviders = (config: ProviderEnvConfig): LlmProvider[] => {
  const apiKey = config.GEMINI_API_KEY?.trim();
  const model = config.GEMINI_MODEL?.trim();

  if (apiKey && model) {
    return [new GeminiProvider({ apiKey, model })];
  }

  return [];
};
