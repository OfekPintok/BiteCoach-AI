import { Router } from "express";
import { MealsController } from "./meals.controller";
import { requireAuth } from "../../middlewares/requireAuth.middleware";

export const mealsRouter = Router()

mealsRouter.use(requireAuth)

mealsRouter.get('/summary', MealsController.getDailySummary)
mealsRouter.post('/', MealsController.createMeal)
mealsRouter.get('/', MealsController.getMeals)
mealsRouter.delete('/:id', MealsController.deleteMeal)
mealsRouter.patch('/:id', MealsController.updateMeal)
