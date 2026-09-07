import express from 'express';
import type { Request, Response, NextFunction } from 'express';
import cors from 'cors';
import dotenv from 'dotenv';

// Load environment variables
dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;

// Base Requirements 1: CORS & JSON parsing middleware
app.use(cors());
app.use(express.json());

// Base Requirements 2: Basic /api/health route
app.get('/api/health', (req: Request, res: Response) => {
  res.status(200).json({
    status: 'ok',
    uptime: process.uptime(),
    timestamp: new Date().toISOString(),
  });
});

// Express global request error handler middleware
app.use((err: Error, req: Request, res: Response, _next: NextFunction) => {
  console.error('[EXPRESS_ERROR] Unhandled request error:', err);
  if (!res.headersSent) {
    res.status(500).json({ error: 'Internal Server Error' });
  }
});

// Start Express server
const server = app.listen(PORT, () => {
  console.log(`[SERVER] Express server listening on port ${PORT}`);
});

// Resilience & Lifecycle Requirement 1: Global Error Handling
process.on('uncaughtException', (error: Error) => {
  console.error('[FATAL] Uncaught Exception caught at process level:', error);
  process.exit(1);
});

process.on('unhandledRejection', (reason: unknown) => {
  console.error('[FATAL] Unhandled Rejection caught at process level:', reason);
  process.exit(1);
});

// Resilience & Lifecycle Requirement 2: Graceful Shutdown Mechanism
let isShuttingDown = false;

const gracefulShutdown = (signal: string) => {
  if (isShuttingDown) {
    console.log(`[SHUTDOWN] Shutdown already in progress. Ignoring duplicate signal: ${signal}`);
    return;
  }
  isShuttingDown = true;
  console.log(`[SHUTDOWN] Received signal ${signal}. Initiating graceful shutdown...`);

  // 15-second hard timeout to prevent zombie process from staying alive
  const forceExitTimeout = setTimeout(() => {
    console.error('[SHUTDOWN] Forced shutdown initiated due to 15s timeout expiration.');
    process.exit(1);
  }, 15000);

  // Unref the timer so it doesn't keep the event loop alive if everything closes earlier
  forceExitTimeout.unref();

  // Stop accepting new connections and allow living ones to finish peacefully
  server.closeIdleConnections()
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

export { app, server };
