import dotenv from "dotenv";
import {app} from "./app";
import {setupProcessHandlers} from "./core/lifecycle";

dotenv.config()

const PORT = process.env.PORT || 3000;

const server = app.listen(PORT, () => {
    console.log(`[SERVER] Express server listening on port ${PORT}`);
})

setupProcessHandlers(server)