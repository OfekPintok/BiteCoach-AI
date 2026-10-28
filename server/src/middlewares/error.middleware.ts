import {Request, Response, NextFunction} from "express";

export const globalErrorHandler = (
    err: Error,
    req: Request,
    res: Response,
    _next: NextFunction
) => {
    console.error('[EXPRESS_ERROR] Unhandled request error:', err);
    if (!res.headersSent) {
        res.status(500).json({error: 'Internal Server Error' });
    }
};