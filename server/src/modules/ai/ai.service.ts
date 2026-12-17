import { ParseMealRequest, ParseMealResponse } from './ai.dto';
import { AiError } from './ai.errors';
import { normalizeAndBuildMealResponse } from './ai.json';
import { LlmProvider } from './providers/llm.provider';

export interface AiLogger {
  warn(obj: Record<string, unknown>, msg: string): void;
}

export interface AiServiceOptions {
  providers: LlmProvider[];
  providerTimeoutMs: number;
  logger?: AiLogger;
}

export interface ParseMealOptions {
  signal?: AbortSignal;
}

const createAbortError = (): Error => {
  const err = new Error('The operation was aborted');
  err.name = 'AbortError';
  return err;
};

export class AiService {
  private readonly providers: LlmProvider[];
  private readonly providerTimeoutMs: number;
  private readonly logger?: AiLogger;

  constructor(options: AiServiceOptions) {
    this.providers = options.providers;
    this.providerTimeoutMs = options.providerTimeoutMs;
    this.logger = options.logger;
  }

  public async parseMeal(
    input: ParseMealRequest,
    options?: ParseMealOptions,
  ): Promise<ParseMealResponse> {
    if (this.providers.length === 0) {
      throw new AiError('SERVICE_UNAVAILABLE', 503, 'AI parsing service is not configured');
    }

    const callerSignal = options?.signal;
    if (callerSignal?.aborted) {
      throw callerSignal.reason ?? createAbortError();
    }

    const provider = this.providers[0];
    const attemptController = new AbortController();
    let timedOut = false;

    const timer = setTimeout(() => {
      timedOut = true;
      attemptController.abort(new Error('Provider timeout'));
    }, this.providerTimeoutMs);

    const onCallerAbort = (): void => {
      attemptController.abort(callerSignal?.reason);
    };

    callerSignal?.addEventListener('abort', onCallerAbort, { once: true });

    const startedAt = Date.now();
    try {
      const raw = await provider.parseMeal(input, attemptController.signal);

      if (callerSignal?.aborted) {
        throw callerSignal.reason ?? createAbortError();
      }

      const normalized = normalizeAndBuildMealResponse(raw);
      if (normalized.kind === 'NOT_A_MEAL') {
        throw new AiError('NOT_A_MEAL', 422, 'Input does not describe a meal');
      }

      return normalized.response;
    } catch (err) {
      if (err instanceof AiError) {
        throw err;
      }

      if (callerSignal?.aborted) {
        throw err;
      }

      const latencyMs = Date.now() - startedAt;

      if (timedOut) {
        this.logger?.warn(
          { provider: provider.name, latencyMs, reason: 'TIMEOUT' },
          'AI provider request timed out',
        );
        throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
      }

      this.logger?.warn(
        {
          provider: provider.name,
          latencyMs,
          reason: 'UPSTREAM_FAILED',
          errorName: err instanceof Error ? err.name : 'UnknownError',
        },
        'AI provider failed to parse meal',
      );
      throw new AiError('UPSTREAM_FAILED', 502, 'AI parsing failed');
    } finally {
      clearTimeout(timer);
      callerSignal?.removeEventListener('abort', onCallerAbort);
    }
  }
}
