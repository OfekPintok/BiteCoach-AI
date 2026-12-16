import { withAuth } from '../../middlewares/requireAuth.middleware';
import { UsersService } from './users.service';

export const UsersController = {
  getMe: withAuth(async (req, res): Promise<void> => {
    const result = await UsersService.getMe(req.userId);
    res.status(200).json(result);
  }),

  updateGoals: withAuth(async (req, res): Promise<void> => {
    const result = await UsersService.updateGoals(req.userId, req.body);
    res.status(200).json(result);
  }),

  updateSettings: withAuth(async (req, res): Promise<void> => {
    const result = await UsersService.updateSettings(req.userId, req.body);
    res.status(200).json(result);
  }),

  deleteMe: withAuth(async (req, res): Promise<void> => {
    await UsersService.deleteMe(req.userId);
    res.status(204).send();
  }),
};
