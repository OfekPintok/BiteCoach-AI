import { z } from 'zod';
import { ProviderUpstreamError, type ProviderUpstreamErrorOptions } from '../ai.errors';
import { buildMealParsePrompts } from '../ai.prompts';
import { LlmParseMealInput, LlmProvider } from './llm.provider';

// Re-exported for backwards compatibility with existing imports and tests.
export { ProviderUpstreamError, type ProviderUpstreamErrorOptions };

export interface OpenAiCompatibleProviderConfig {
  name: string;
  apiKey: string;
  baseUrl: string;
  model: string;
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

const normalizeEndpointUrl = (baseUrl: string): string =>
  `${baseUrl.trim().replace(/\/+$/, '')}/chat/completions`;

const buildChatCompletionRequestInit = (
  apiKey: string,
  model: string,
  input: LlmParseMealInput,
  signal: AbortSignal,
): RequestInit => {
  const { systemPrompt, userPrompt } = buildMealParsePrompts(input);

  return {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify({
      model,
      messages: [
        { role: 'system', content: systemPrompt },
        { role: 'user', content: userPrompt },
      ],
      response_format: { type: 'json_object' },
    }),
    signal,
  };
};

const sanitizeErrorSnippet = (rawBody: string, apiKey: string): string => {
  const withoutSecret = apiKey.length > 0 ? rawBody.split(apiKey).join('[REDACTED]') : rawBody;
  const normalized = withoutSecret.replace(/\s+/g, ' ').trim();
  if (normalized.length <= MAX_ERROR_SNIPPET_LENGTH) {
    return normalized;
  }
  return `${normalized.slice(0, MAX_ERROR_SNIPPET_LENGTH)}...`;
};

const buildUpstreamError = async (
  providerName: string,
  response: Response,
  apiKey: string,
  signal: AbortSignal,
): Promise<ProviderUpstreamError> => {
  if (signal.aborted) {
    throw signal.reason ?? createAbortError();
  }

  // Read error bodies as text rather than JSON: gateways and proxies often return HTML or plain text.
  let rawErrorBody = '';
  try {
    rawErrorBody = await response.text();
  } catch (readErr) {
    if (signal.aborted) {
      throw readErr;
    }
  }

  const snippet = sanitizeErrorSnippet(rawErrorBody, apiKey);
  const message = snippet
    ? `${providerName} upstream error (${response.status}): ${snippet}`
    : `${providerName} upstream error (${response.status})`;

  return new ProviderUpstreamError({
    provider: providerName,
    statusCode: response.status,
    message,
  });
};

const extractMessageContent = async (providerName: string, response: Response): Promise<string> => {
  const payload: unknown = await response.json();
  const parsed = OpenAiChatCompletionResponseSchema.parse(payload);
  const content = parsed.choices[0].message.content;

  if (content.trim().length === 0) {
    throw new Error(`${providerName} returned an empty response`);
  }

  return content;
};

export class OpenAiCompatibleProvider implements LlmProvider {
  public readonly name: string;
  private readonly apiKey: string;
  private readonly endpointUrl: string;
  private readonly model: string;

  constructor(config: OpenAiCompatibleProviderConfig) {
    this.name = config.name;
    this.apiKey = config.apiKey;
    this.endpointUrl = normalizeEndpointUrl(config.baseUrl);
    this.model = config.model;
  }

  public async parseMeal(input: LlmParseMealInput, signal: AbortSignal): Promise<string> {
    const response = await fetch(
      this.endpointUrl,
      buildChatCompletionRequestInit(this.apiKey, this.model, input, signal),
    );

    // Unlike Axios, `fetch` resolves on 4xx/5xx responses and only rejects on network or abort failures.
    if (!response.ok) {
      throw await buildUpstreamError(this.name, response, this.apiKey, signal);
    }

    return extractMessageContent(this.name, response);
  }
}
