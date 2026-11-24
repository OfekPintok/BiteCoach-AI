import bcrypt from 'bcrypt';
import jwt from 'jsonwebtoken';
import { RegisterDto, LoginDto, GoogleAuthDto, normalizedEmailSchema } from './auth.dto';
import { env } from '../../config/env';
import { prisma } from '../../config/prisma';
import { AppError } from '../../core/AppError';

import { OAuth2Client } from 'google-auth-library';
import { User } from '../../generated/prisma/client';

const googleClient = new OAuth2Client(env.GOOGLE_CLIENT_ID);

const findUserByEmail = (email: string) =>
  prisma.user.findUnique({
    where: { email },
  });

const toAuthResponse = (user: User) => ({
  accessToken: AuthService.generateToken(user.id),
  user: {
    id: user.id,
    email: user.email,
    name: user.name,
    goalsConfigured: user.goalsConfigured,
  },
});

export const AuthService = {
  generateToken: (userId: string) => {
    return jwt.sign({ userId }, env.JWT_SECRET, { expiresIn: '7d' });
  },

  register: async (data: RegisterDto) => {
    const existingUser = await findUserByEmail(data.email);

    if (existingUser) {
      throw new AppError('Email already in use', 409);
    }

    const saltRounds = 10;
    const passwordHash = await bcrypt.hash(data.password, saltRounds);

    const user = await prisma.user.create({
      data: {
        email: data.email,
        passwordHash,
        name: data.name ?? '',
      },
    });

    return toAuthResponse(user);
  },

  login: async (data: LoginDto) => {
    const user = await findUserByEmail(data.email);

    if (!user || !user.passwordHash) {
      throw new AppError('Invalid email or password', 401);
    }

    const passwordMatches = await bcrypt.compare(data.password, user.passwordHash);
    if (!passwordMatches) {
      throw new AppError('Invalid email or password', 401);
    }

    return toAuthResponse(user);
  },

  loginWithGoogle: async (data: GoogleAuthDto) => {
    let ticket;
    try {
      ticket = await googleClient.verifyIdToken({
        idToken: data.idToken,
        audience: env.GOOGLE_CLIENT_ID,
      });
    } catch (e) {
      throw new AppError('Invalid Google token', 401);
    }

    const payload = ticket.getPayload();
    if (!payload?.email || payload.email_verified === false) {
      throw new AppError('Invalid Google token', 401);
    }

    const emailResult = normalizedEmailSchema.safeParse(payload.email);
    if (!emailResult.success) {
      throw new AppError('Invalid Google token', 401);
    }

    let user = await findUserByEmail(emailResult.data);

    if (!user) {
      user = await prisma.user.create({
        data: {
          email: emailResult.data,
          name: payload.name ?? '',
          authProvider: 'GOOGLE',
        },
      });
    }

    return toAuthResponse(user);
  },
};
