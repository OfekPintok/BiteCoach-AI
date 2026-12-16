import 'dotenv/config';
import { app } from './app';
import { setupProcessHandlers } from './core/lifecycle';
import { logger } from './utils/logger';

const PORT = process.env.PORT || 3000;

const server = app.listen(PORT, () => {
  logger.info({ port: PORT }, 'Express server listening');
});

setupProcessHandlers(server);
