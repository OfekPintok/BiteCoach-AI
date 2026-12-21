import { ParseMealRequest, ParseMealResponse } from './ai.dto';
import { AiError, ProviderUpstreamError } from './ai.errors';
import { normalizeAndBuildMealResponse } from './ai.json';
import { LlmProvider } from './providers/llm.provider';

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

interface LinkedAbort {
  /** Owner handle that triggers cancellation on timeout or parent abort. */
  controller: AbortController;
  didTimeout: () => boolean;
  cleanup: () => void;
}

type AttemptOutcome =
  | { kind: 'SUCCESS'; response: ParseMealResponse }
  | { kind: 'TIMEOUT' }
  | { kind: 'UPSTREAM_FAILED' };

type FailureLogParams =
  | {
      kind: 'TOTAL_TIMEOUT';
      provider: string;
      fallbackUsed: boolean;
      latencyMs: number;
    }
  | {
      kind: 'TIMEOUT';
      provider: string;
      fallbackUsed: boolean;
      latencyMs: number;
    }
  | {
      kind: 'UPSTREAM_FAILED';
      provider: string;
      fallbackUsed: boolean;
      latencyMs: number;
      statusCode: number | undefined;
      errorName: string;
    };

const createAbortError = (): Error => {
  const err = new Error('The operation was aborted');
  err.name = 'AbortError';
  return err;
};

/**
 * Creates a child `AbortController` bounded by `timeoutMs` and optionally linked to a
 * read-only `parentSignal` (like a Kotlin `Job` child scope with `withTimeout`).
 * Callers pass `controller.signal` downstream and MUST invoke `cleanup()` in `finally`:
 * `{ once: true }` does not remove listeners when no abort fires, and timers stay alive.
 */
const createLinkedAbort = (
  timeoutMs: number,
  timeoutReason: string,
  parentSignal?: AbortSignal,
): LinkedAbort => {
  const controller = new AbortController();
  let timedOut = false;

  const timer = setTimeout(() => {
    timedOut = true;
    controller.abort(new Error(timeoutReason));
  }, timeoutMs);

  const onParentAbort = (): void => {
    controller.abort(parentSignal?.reason ?? createAbortError());
  };

  // Abort events do not fire retroactively, so check `.aborted` before subscribing.
  if (parentSignal?.aborted) {
    onParentAbort();
  } else {
    parentSignal?.addEventListener('abort', onParentAbort, { once: true });
  }

  return {
    controller,
    didTimeout: () => timedOut,
    cleanup: () => {
      clearTimeout(timer);
      parentSignal?.removeEventListener('abort', onParentAbort);
    },
  };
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
    const overall = createLinkedAbort(this.totalTimeoutMs, 'Total AI timeout', callerSignal);
    let lastFailureWasTimeout = false;

    try {
      for (let index = 0; index < this.providers.length; index += 1) {
        this.assertCanContinue(callerSignal, overall.didTimeout());

        const outcome = await this.executeProviderAttempt(
          this.providers[index],
          input,
          callerSignal,
          overall,
          index > 0,
        );

        if (outcome.kind === 'SUCCESS') {
          return outcome.response;
        }
        lastFailureWasTimeout = outcome.kind === 'TIMEOUT';
      }

      if (lastFailureWasTimeout || overall.didTimeout()) {
        throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
      }

      throw new AiError('UPSTREAM_FAILED', 502, 'AI parsing failed');
    } finally {
      overall.cleanup();
    }
  }

  private assertCanContinue(callerSignal: AbortSignal | undefined, overallTimedOut: boolean): void {
    // Precedence: caller cancellation always beats timeout mapping (never return 504 on client abort).
    if (callerSignal?.aborted) {
      throw callerSignal.reason ?? createAbortError();
    }
    if (overallTimedOut) {
      throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
    }
  }

  private async executeProviderAttempt(
    provider: LlmProvider,
    input: ParseMealRequest,
    callerSignal: AbortSignal | undefined,
    overall: LinkedAbort,
    fallbackUsed: boolean,
  ): Promise<AttemptOutcome> {
    const attempt = createLinkedAbort(
      this.providerTimeoutMs,
      'Provider timeout',
      overall.controller.signal,
    );
    const startedAt = Date.now();

    try {
      const raw = await provider.parseMeal(input, attempt.controller.signal);
      this.assertCanContinue(callerSignal, overall.didTimeout());

      const normalized = normalizeAndBuildMealResponse(raw);
      if (normalized.kind === 'NOT_A_MEAL') {
        throw new AiError('NOT_A_MEAL', 422, 'Input does not describe a meal');
      }

      return { kind: 'SUCCESS', response: normalized.response };
    } catch (err) {
      // Domain errors (e.g. NOT_A_MEAL) are final answers — never retry them on another provider.
      if (err instanceof AiError) {
        throw err;
      }

      // Preserve the abort error so client disconnects are never misreported as 504 TIMEOUT.
      if (callerSignal?.aborted) {
        throw err;
      }

      const latencyMs = Date.now() - startedAt;

      if (overall.didTimeout()) {
        this.logAttemptFailure({
          kind: 'TOTAL_TIMEOUT',
          provider: provider.name,
          fallbackUsed,
          latencyMs,
        });
        throw new AiError('TIMEOUT', 504, 'AI parsing request timed out');
      }

      if (attempt.didTimeout()) {
        this.logAttemptFailure({
          kind: 'TIMEOUT',
          provider: provider.name,
          fallbackUsed,
          latencyMs,
        });
        return { kind: 'TIMEOUT' };
      }

      this.logAttemptFailure({
        kind: 'UPSTREAM_FAILED',
        provider: provider.name,
        fallbackUsed,
        latencyMs,
        statusCode: extractStatusCode(err),
        errorName: err instanceof Error ? err.name : 'UnknownError',
      });
      return { kind: 'UPSTREAM_FAILED' };
    } finally {
      attempt.cleanup();
    }
  }

  private logAttemptFailure(params: FailureLogParams): void {
    const { provider, fallbackUsed, latencyMs } = params;

    if (params.kind === 'TOTAL_TIMEOUT') {
      this.logger?.warn(
        { provider, fallbackUsed, latencyMs, statusCode: undefined, reason: 'TOTAL_TIMEOUT' },
        'AI total timeout budget exceeded',
      );
      return;
    }

    if (params.kind === 'TIMEOUT') {
      this.logger?.warn(
        { provider, fallbackUsed, latencyMs, statusCode: undefined, reason: 'TIMEOUT' },
        'AI provider request timed out',
      );
      return;
    }

    this.logger?.warn(
      {
        provider,
        fallbackUsed,
        latencyMs,
        statusCode: params.statusCode,
        reason: 'UPSTREAM_FAILED',
        errorName: params.errorName,
      },
      'AI provider failed to parse meal',
    );
  }
}
