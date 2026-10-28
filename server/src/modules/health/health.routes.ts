import {Router} from "express";
import {Request, Response} from "express";

export const healthRouter = Router()

healthRouter.get('/', (req: Request, res: Response) => {
    res.status(200).json({
        status: 'ok',
        uptime: process.uptime(),
        timestamp: new Date().toISOString()
    })
})