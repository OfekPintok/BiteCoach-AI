import { SupportedLanguage } from '../ai.dto';

export interface LlmParseMealInput {
  text: string;
  language?: SupportedLanguage;
}

export interface LlmProvider {
  readonly name: string;
  parseMeal(input: LlmParseMealInput, signal: AbortSignal): Promise<string>;
}
