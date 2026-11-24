import { Router } from 'express';
import { requireAuth } from '../../middlewares/requireAuth.middleware';
import { validateBody } from '../../middlewares/validate.middleware';
import { UpdateGoalsDtoSchema, UpdateSettingsDtoSchema } from './users.dto';
import { UsersController } from './users.controller';

export const usersRouter = Router();

usersRouter.use(requireAuth);

usersRouter.get('/me', UsersController.getMe);
usersRouter.put('/me/goals', validateBody(UpdateGoalsDtoSchema), UsersController.updateGoals);
usersRouter.patch('/settings', validateBody(UpdateSettingsDtoSchema), UsersController.updateSettings);
usersRouter.delete('/me', UsersController.deleteMe);