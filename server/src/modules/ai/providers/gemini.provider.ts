import { GoogleGenAI } from '@google/genai';
import { buildMealParsePrompts } from '../ai.prompts';
import { LlmParseMealInput, LlmProvider } from './llm.provider';

export interface GeminiProviderConfig {
  apiKey: string;
  model: string;
}

const extractResponseText = (text: unknown): string => {
  if (typeof text !== 'string' || text.trim().length === 0) {
    throw new Error('Gemini returned an empty response');
  }
  return text;
};

export class GeminiProvider implements LlmProvider {
  public readonly name = 'gemini';
  private readonly apiKey: string;
  private readonly model: string;
  private client?: GoogleGenAI;

  constructor(config: GeminiProviderConfig) {
    this.apiKey = config.apiKey;
    this.model = config.model;
  }

  private getClient(): GoogleGenAI {
    if (!this.client) {
      // Lazily constructed so tests/startups that never call Gemini skip SDK setup.
      // Retries are disabled so AiService owns timeout budgets and provider fallback directly.
      this.client = new GoogleGenAI({
        apiKey: this.apiKey,
        httpOptions: {
          retryOptions: {
            attempts: 1,
          },
        },
      });
    }
    return this.client;
  }

  public async parseMeal(input: LlmParseMealInput, signal: AbortSignal): Promise<string> {
    const { systemPrompt, userPrompt } = buildMealParsePrompts(input);

    const response = await this.getClient().models.generateContent({
      model: this.model,
      contents: userPrompt,
      config: {
        systemInstruction: systemPrompt,
        responseMimeType: 'application/json',
        abortSignal: signal,
      },
    });

    return extractResponseText(response.text);
  }
}
