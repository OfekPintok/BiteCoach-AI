import { Router } from 'express';
import { validateBody } from '../../middlewares/validate.middleware';
import { RegisterDtoSchema, LoginDtoSchema, GoogleAuthDtoSchema } from './auth.dto';
import { AuthController } from './auth.controller';

export const authRouter = Router();

authRouter.post('/register', validateBody(RegisterDtoSchema), AuthController.register);
authRouter.post('/login', validateBody(LoginDtoSchema), AuthController.login);
authRouter.post('/google', validateBody(GoogleAuthDtoSchema), AuthController.google);
