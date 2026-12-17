import { z } from 'zod';
import { buildMealParsePrompts } from '../ai.prompts';
import { LlmParseMealInput, LlmProvider } from './llm.provider';

export interface OpenAiCompatibleProviderConfig {
  name: string;
  apiKey: string;
  baseUrl: string;
  model: string;
}

export interface ProviderUpstreamErrorOptions {
  provider: string;
  statusCode: number;
  message: string;
}

export class ProviderUpstreamError extends Error {
  public readonly provider: string;
  public readonly statusCode: number;

  constructor(options: ProviderUpstreamErrorOptions) {
    super(options.message);
    this.name = 'ProviderUpstreamError';
    this.provider = options.provider;
    this.statusCode = options.statusCode;
    Object.setPrototypeOf(this, new.target.prototype);
  }
}

const OpenAiChatCompletionResponseSchema = z.object({
  choices: z
    .array(
      z.object({
        message: z.object({
          content: z.string().min(1),
        }),
      }),
    )
    .min(1),
});

const MAX_ERROR_SNIPPET_LENGTH = 200;

const createAbortError = (): Error => {
  const err = new Error('The operation was aborted');
  err.name = 'AbortError';
  return err;
};

const sanitizeErrorSnippet = (rawBody: string, apiKey: string): string => {
  const withoutSecret = apiKey.length > 0 ? rawBody.split(apiKey).join('[REDACTED]') : rawBody;
  const normalized = withoutSecret.replace(/\s+/g, ' ').trim();
  if (normalized.length <= MAX_ERROR_SNIPPET_LENGTH) {
    return normalized;
  }
  return `${normalized.slice(0, MAX_ERROR_SNIPPET_LENGTH)}...`;
};

export class OpenAiCompatibleProvider implements LlmProvider {
  public readonly name: string;
  private readonly apiKey: string;
  private readonly endpointUrl: string;
  private readonly model: string;

  constructor(config: OpenAiCompatibleProviderConfig) {
    this.name = config.name;
    this.apiKey = config.apiKey;
    const normalizedBaseUrl = config.baseUrl.trim().replace(/\/+$/, '');
    this.endpointUrl = `${normalizedBaseUrl}/chat/completions`;
    this.model = config.model;
  }

  public async parseMeal(input: LlmParseMealInput, signal: AbortSignal): Promise<string> {
    const { systemPrompt, userPrompt } = buildMealParsePrompts(input);

    const response = await fetch(this.endpointUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${this.apiKey}`,
      },
      body: JSON.stringify({
        model: this.model,
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPrompt },
        ],
        response_format: { type: 'json_object' },
      }),
      signal,
    });

    if (!response.ok) {
      if (signal.aborted) {
        throw signal.reason ?? createAbortError();
      }

      let rawErrorBody = '';
      try {
        rawErrorBody = await response.text();
      } catch (readErr) {
        if (signal.aborted) {
          throw readErr;
        }
      }

      const snippet = sanitizeErrorSnippet(rawErrorBody, this.apiKey);
      const message = snippet
        ? `${this.name} upstream error (${response.status}): ${snippet}`
        : `${this.name} upstream error (${response.status})`;

      throw new ProviderUpstreamError({
        provider: this.name,
        statusCode: response.status,
        message,
      });
    }

    const payload: unknown = await response.json();
    const parsed = OpenAiChatCompletionResponseSchema.parse(payload);
    const content = parsed.choices[0].message.content;

    if (content.trim().length === 0) {
      throw new Error(`${this.name} returned an empty response`);
    }

    return content;
  }
}
