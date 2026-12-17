import { ParseMealRequest, ParseMealResponse } from './ai.dto';
import { AiError } from './ai.errors';
import { normalizeAndBuildMealResponse } from './ai.json';
import { LlmProvider } from './providers/llm.provider';
import { ProviderUpstreamError } from './providers/openaiCompatible.provider';

export interface AiLogger {
  warn(obj: Record<string, unknown>, msg: string): void;
}

export interface AiServiceOptions {
  providers: LlmProvider[];
  providerTimeoutMs: number;
  totalTimeoutMs: number;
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

const extractStatusCode = (err: unknown): number | undefined => {
  if (err instanceof ProviderUpstreamError) {
    return err.statusCode;
  }
  if (typeof err === 'object' && err !== null) {
    const candidate = err as { statusCode?: unknown; status?: unknown };
    if (typeof candidate.statusCode === 'number') {
      return candidate.statusCode;
    }
    if (typeof candidate.status === 'number') {
      return candidate.status;
    }
  }
  return undefined;
};

export class AiService {
  private readonly providers: LlmProvider[];
  private readonly providerTimeoutMs: number;
  private readonly totalTimeoutMs: number;
  private readonly logger?: AiLogger;

  constructor(options: AiServiceOptions) {
    this.providers = options.providers;
    this.providerTimeoutMs = options.providerTimeoutMs;
    this.totalTimeoutMs = options.totalTimeoutMs;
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

    const overallController = new AbortController();
    let overallTimedOut = false;

    const overallTimer = setTimeout(() => {
      overallTimedOut = true;
      overallController.abort(new Error('Total AI timeout'));
    }, this.totalTimeoutMs);

    const onCallerAbort = (): void => {
      overallController.abort(callerSignal?.reason ?? createAbortError());
    };

    callerSignal?.addEventListener('abort', onCallerAbort, { once: true });

    let lastFailureWasTimeout = false;

    try {
      for (let index = 0; index < this.providers.length; index += 1) {
        if (callerSignal?.aborted) {
          throw callerSignal.reason ?? createAbortError();
        }
        if (overallTimedOut) {
          throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
        }

        const provider = this.providers[index];
        const fallbackUsed = index > 0;
        const attemptController = new AbortController();
        let providerTimedOut = false;

        const providerTimer = setTimeout(() => {
          providerTimedOut = true;
          attemptController.abort(new Error('Provider timeout'));
        }, this.providerTimeoutMs);

        const onOverallAbort = (): void => {
          attemptController.abort(overallController.signal.reason);
        };

        if (overallController.signal.aborted) {
          attemptController.abort(overallController.signal.reason);
        } else {
          overallController.signal.addEventListener('abort', onOverallAbort, { once: true });
        }

        const startedAt = Date.now();
        try {
          const raw = await provider.parseMeal(input, attemptController.signal);

          if (callerSignal?.aborted) {
            throw callerSignal.reason ?? createAbortError();
          }
          if (overallTimedOut) {
            throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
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

          if (overallTimedOut) {
            this.logger?.warn(
              {
                provider: provider.name,
                fallbackUsed,
                latencyMs,
                statusCode: undefined,
                reason: 'TOTAL_TIMEOUT',
              },
              'AI total timeout budget exceeded',
            );
            throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
          }

          if (providerTimedOut) {
            lastFailureWasTimeout = true;
            this.logger?.warn(
              {
                provider: provider.name,
                fallbackUsed,
                latencyMs,
                statusCode: undefined,
                reason: 'TIMEOUT',
              },
              'AI provider request timed out',
            );
            continue;
          }

          lastFailureWasTimeout = false;
          this.logger?.warn(
            {
              provider: provider.name,
              fallbackUsed,
              latencyMs,
              statusCode: extractStatusCode(err),
              reason: 'UPSTREAM_FAILED',
              errorName: err instanceof Error ? err.name : 'UnknownError',
            },
            'AI provider failed to parse meal',
          );
        } finally {
          clearTimeout(providerTimer);
          overallController.signal.removeEventListener('abort', onOverallAbort);
        }
      }

      if (lastFailureWasTimeout || overallTimedOut) {
        throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
      }

      throw new AiError('UPSTREAM_FAILED', 502, 'AI parsing failed');
    } finally {
      clearTimeout(overallTimer);
      callerSignal?.removeEventListener('abort', onCallerAbort);
    }
  }
}
