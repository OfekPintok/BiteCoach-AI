export type AiErrorCode =
  | 'NOT_A_MEAL'
  | 'UPSTREAM_FAILED'
  | 'TIMEOUT'
  | 'SERVICE_UNAVAILABLE';

export class AiError extends Error {
  public readonly code: AiErrorCode;
  public readonly statusCode: number;

  constructor(code: AiErrorCode, statusCode: number, message: string) {
    super(message);
    this.name = 'AiError';
    this.code = code;
    this.statusCode = statusCode;
    Object.setPrototypeOf(this, new.target.prototype);
  }
}

export interface ProviderUpstreamErrorOptions {
  provider: string;
  statusCode: number;
  message: string;
}

/**
 * Vendor-agnostic upstream HTTP error raised by LLM provider adapters.
 * Kept here so `AiService` never depends on a concrete provider implementation.
 */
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
