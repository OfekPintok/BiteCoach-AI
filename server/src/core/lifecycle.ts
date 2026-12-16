import { Server } from 'node:http';
import { logger } from '../utils/logger';

export const setupProcessHandlers = (server: Server) => {
  process.on('uncaughtException', (error: Error) => {
    logger.error({ err: error }, 'Uncaught exception caught at process level');
    process.exit(1);
  });

  process.on('unhandledRejection', (reason: unknown) => {
    logger.error({ err: reason }, 'Unhandled rejection caught at process level');
    process.exit(1);
  });

  let isShuttingDown = false;

  const gracefulShutdown = (signal: string) => {
    if (isShuttingDown) {
      logger.warn({ signal }, 'Shutdown already in progress; ignoring duplicate signal');
      return;
    }
    isShuttingDown = true;
    logger.info({ signal }, 'Received shutdown signal; initiating graceful shutdown');

    const forceExitTimeout = setTimeout(() => {
      logger.error('Forced shutdown initiated due to 15s timeout expiration');
      process.exit(1);
    }, 15000);

    forceExitTimeout.unref();

    server.closeIdleConnections();
    server.close((err) => {
      if (err) {
        logger.error({ err }, 'Error while closing HTTP server');
        process.exit(1);
      }
      logger.info('HTTP server closed gracefully; exiting process');
      process.exit(0);
    });
  };

  process.on('SIGINT', () => gracefulShutdown('SIGINT'));
  process.on('SIGTERM', () => gracefulShutdown('SIGTERM'));
};
