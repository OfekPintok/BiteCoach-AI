import { MealsService } from "./meals.service";
import { withAuth } from "../../middlewares/requireAuth.middleware";
import {
    CreateMealDtoSchema,
    MealIdSchema,
    MealListQuerySchema,
    MealSummaryQuerySchema,
    UpdateMealDtoSchema
} from "./meals.dto";

export const MealsController = {
    createMeal: withAuth(async (req, res) => {
        const dto = CreateMealDtoSchema.parse(req.body)
        const { isNew, meal } = await MealsService.createMeal(req.userId, dto)
        res.status(isNew ? 201 : 200).json(meal)
    }),

    getMeals: withAuth(async (req, res) => {
        const query = MealListQuerySchema.parse(req.query)
        const meals = await MealsService.getMeals(req.userId, query)
        res.status(200).json(meals)
    }),

    updateMeal: withAuth(async (req, res) => {
        const mealId = MealIdSchema.parse(req.params.id);
        const dto = UpdateMealDtoSchema.parse(req.body)
        const meal = await MealsService.updateMeal(
            req.userId,
            mealId,
            dto
        )
        res.status(200).json(meal)
    }),

    deleteMeal: withAuth(async (req, res) => {
        await MealsService.deleteMeal(req.userId, MealIdSchema.parse(req.params.id))
        res.status(204).send()
    }),

    getDailySummary: withAuth(async (req, res) => {
        const query = MealSummaryQuerySchema.parse(req.query)
        const summary = await MealsService.getDailySummary(req.userId, query)
        res.status(200).json(summary)
    }),
}