import {Server} from "node:http";

export const setupProcessHandlers = (server: Server) => {
    process.on('uncaughtException', (error: Error) => {
        console.error('[FATAL] Uncaught Exception caught at process level:', error);
        process.exit(1)
    })

    process.on('unhandledRejection', (reason: unknown) => {
        console.error('[FATAL] Unhandled Rejection caught at process level:', reason);
        process.exit(1);
    });

    let isShuttingDown = false;

    const gracefulShutdown = (signal: string) => {
        if (isShuttingDown) {
            console.log(`[SHUTDOWN] Shutdown already in progress. Ignoring duplicate signal: ${signal}`);
            return;
        }
        isShuttingDown = true;
        console.log(`[SHUTDOWN] Received signal ${signal}. Initiating graceful shutdown...`);

        const forceExitTimeout = setTimeout(() => {
            console.error('[SHUTDOWN] Forced shutdown initiated due to 15s timeout expiration.');
            process.exit(1);
        }, 15000);

        forceExitTimeout.unref();

        server.closeIdleConnections();
        server.close((err) => {
            if (err) {
                console.error('[SHUTDOWN] Error while closing HTTP server:', err);
                process.exit(1);
            }
            console.log('[SHUTDOWN] HTTP server closed gracefully. Exiting process.');
            process.exit(0);
        });
    };

    process.on('SIGINT', () => gracefulShutdown('SIGINT'));
    process.on('SIGTERM', () => gracefulShutdown('SIGTERM'));
}