import { Request, Response, NextFunction, RequestHandler } from 'express';
import jwt from 'jsonwebtoken';
import { env } from '../config/env';
import { AppError } from '../core/AppError';

declare global {
    namespace Express {
        interface Request {
            userId?: string;
        }
    }
}

interface JwtPayload {
    userId: string;
}

export const requireAuth = (req: Request, _res: Response, next: NextFunction) => {
    const authHeader = req.headers.authorization
    if (!authHeader?.startsWith('Bearer ')) {
        throw new AppError('Missing or invalid authHeader header', 401)
    }

    const accessToken = authHeader.split(' ')[1]
    if (!accessToken) {
        throw new AppError('Missing token', 401)
    }

    let decoded: string | jwt.JwtPayload;
    try {
        decoded = jwt.verify(accessToken, env.JWT_SECRET);
    } catch {
        throw new AppError('Invalid or expired token', 401);
    }

    if (typeof decoded === 'string' || typeof decoded.userId !== 'string' || !decoded.userId) {
        throw new AppError('Invalid token payload', 401);
    }

    req.userId = decoded.userId;
    next();
};

export interface AuthenticatedRequest extends Request {
    userId: string;
}

type AuthenticatedHandler = (
    req: AuthenticatedRequest,
    res: Response,
    next: NextFunction,
) => Promise<void> | void;

export const withAuth = (handler: AuthenticatedHandler): RequestHandler => {
    return async (req, res, next) => {
        if (!req.userId) {
            return next(new AppError('Unauthorized', 401));
        }
        try {
            await handler(req as AuthenticatedRequest, res, next);
        } catch (err) {
            next(err);
        }
    };
};