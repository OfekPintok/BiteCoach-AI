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
