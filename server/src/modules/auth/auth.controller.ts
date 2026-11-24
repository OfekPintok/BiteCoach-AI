import { Request, Response, NextFunction } from 'express';
import { AuthService } from './auth.service';

export const AuthController = {
  register: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await AuthService.register(req.body);
      res.status(201).json(result);
    } catch (err) {
      next(err);
    }
  },

  login: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await AuthService.login(req.body);
      res.status(200).json(result);
    } catch (err) {
      next(err);
    }
  },

  google: async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await AuthService.loginWithGoogle(req.body);
      res.status(200).json(result);
    } catch (err) {
      next(err);
    }
  },
};
