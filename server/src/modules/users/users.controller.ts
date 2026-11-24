import { Request, Response, NextFunction } from 'express';
import { UsersService } from './users.service';

export const UsersController = {
  getMe: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await UsersService.getMe(req.userId!);
      res.status(200).json(result);
    } catch (err) {
      next(err);
    }
  },

  updateGoals: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await UsersService.updateGoals(req.userId!, req.body);
      res.status(200).json(result);
    } catch (err) {
      next(err);
    }
  },

  updateSettings: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await UsersService.updateSettings(req.userId!, req.body);
      res.status(200).json(result);
    } catch (err) {
      next(err);
    }
  },

  deleteMe: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      await UsersService.deleteMe(req.userId!);
      res.status(204).send();
    } catch (err) {
      next(err);
    }
  },
};
