import { AsyncLocalStorage } from 'node:async_hooks';
import pino, { DestinationStream, Logger, LoggerOptions } from 'pino';

export interface RequestContext {
  requestId: string;
}

const requestContextStorage = new AsyncLocalStorage<RequestContext>();

export const runWithRequestContext = <T>(context: RequestContext, fn: () => T): T => {
  return requestContextStorage.run(context, fn);
};

export const REDACT_PATHS = [
  '*.password',
  '*.token',
  '*.accessToken',
  '*.refreshToken',
  '*.secret',
  '*.apiKey',
  '*.authorization',
  '*.cookie',
  'req.headers.authorization',
  'req.headers.cookie',
];

export const buildLoggerOptions = (nodeEnv: string | undefined = process.env.NODE_ENV): LoggerOptions => {
  const isDevelopment = nodeEnv === 'development';

  return {
    level: process.env.LOG_LEVEL || 'info',
    serializers: {
      err: pino.stdSerializers.err,
    },
    redact: {
      paths: REDACT_PATHS,
      censor: '[REDACTED]',
    },
    mixin() {
      const store = requestContextStorage.getStore();
      return store ? { requestId: store.requestId } : {};
    },
    ...(isDevelopment
      ? {
          transport: {
            target: 'pino-pretty',
            options: {
              colorize: true,
              translateTime: 'SYS:standard',
              ignore: 'pid,hostname',
            },
          },
        }
      : {}),
  };
};

export const createLogger = (destination?: DestinationStream): Logger => {
  const options = buildLoggerOptions();
  return destination ? pino(options, destination) : pino(options);
};

export const logger: Logger = createLogger();
