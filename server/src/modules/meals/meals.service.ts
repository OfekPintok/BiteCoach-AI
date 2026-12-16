import { prisma } from '../../config/prisma';
import { AppError } from '../../core/AppError';
import {
    CreateMealDto,
    UpdateMealDto,
    MealListQuery,
    MealSummaryQuery,
    toMealResponse, DailySummaryResponse, MealMacrosDtoSchema,
} from './meals.dto';
import { isPrismaErrorWithCode } from "../../middlewares/error.middleware";
import { getDayBoundsEpochMillis, toLocalDateString } from '../../utils/timezone';
import { logger } from "../../utils/logger";

const findByClientId = (userId: string, clientId: string) =>
    prisma.meal.findUnique({
        where: {
            userId_clientId: { userId, clientId }
        },
    });

export const MealsService = {
    // POST /api/v1/meals (Idempotent via userId + clientId)
    createMeal: async (userId: string, data: CreateMealDto) => {
        const existingMeal = await findByClientId(userId, data.clientId)

        if (existingMeal) {
            return {
                meal: toMealResponse(existingMeal),
                isNew: false
            }
        }

        try {
            const created = await prisma.meal.create({
                data: {
                    userId,
                    clientId: data.clientId,
                    timestampEpochMillis: BigInt(data.timestampEpochMillis),
                    rawInput: data.rawInput,
                    openingText: data.openingText,
                    items: data.items,
                    totals: data.totals,
                    coachTip: data.coachTip,
                    note: data.note ?? null,
                    source: data.source,
                    chatInteractions: data.chatInteractions,
                }
            })

            return {
                meal: toMealResponse(created),
                isNew: true
            }
        } catch (e) {
            if (isPrismaErrorWithCode(e, 'P2002')) {
                const concurrentMeal = await findByClientId(userId, data.clientId);
                if (concurrentMeal) {
                    return {
                        meal: toMealResponse(concurrentMeal),
                        isNew: false
                    };
                }
            }
            throw e
        }
    },

    // GET /api/v1/meals
    getMeals: async (userId: string, query: MealListQuery) => {
        const { startMs, endMs } = getDayBoundsEpochMillis(query.date, query.timezone)

        const meals = await prisma.meal.findMany({
            where: {
                userId,
                timestampEpochMillis: {
                    gte: startMs,
                    lt: endMs,
                },
            },
            orderBy: { timestampEpochMillis: 'desc' },
        });

        return meals.map(toMealResponse)
    },

    // PATCH /api/v1/meals/:id
    updateMeal: async (userId: string, mealId: string, data: UpdateMealDto) => {
        try {
            const updated = await prisma.meal.update({
                where: { userId, id: mealId },
                data: {
                    items: data.items,
                    totals: data.totals,
                    note: data.note,
                    source: data.source,
                    rawInput: data.rawInput,
                    openingText: data.openingText,
                    coachTip: data.coachTip,
                    chatInteractions: data.chatInteractions,
                },
            })
            return toMealResponse(updated);
        } catch (e) {
            if (isPrismaErrorWithCode(e, 'P2025')) {
                throw new AppError('Meal not found', 404)
            }
            throw e
        }
    },

    // DELETE /api/v1/meals/:id
    deleteMeal: async (userId: string, mealId: string) => {
        try {
            await prisma.meal.delete({
                where: {
                    id: mealId,
                    userId
                }
            })
        } catch (e) {
            if (isPrismaErrorWithCode(e, 'P2025')) {
                throw new AppError('Meal not found', 404)
            }
            throw e
        }
    },

    // GET /api/v1/meals/summary
    getDailySummary: async (userId: string, query: MealSummaryQuery) => {
        const { startMs } = getDayBoundsEpochMillis(query.from, query.timezone)
        const { endMs } = getDayBoundsEpochMillis(query.to, query.timezone)

        if (endMs <= startMs) {
            throw new AppError('Invalid date range: from must be before or equal to to', 400)
        }

        const meals = await prisma.meal.findMany({
            where: {
                userId,
                timestampEpochMillis: {
                    gte: startMs,
                    lt: endMs
                }
            },
            orderBy: {
                timestampEpochMillis: 'asc'
            }
        })

        const result = new Map<string, DailySummaryResponse>()

        for (const meal of meals) {
            const dateString = toLocalDateString(meal.timestampEpochMillis, query.timezone)
            const parsedTotals = MealMacrosDtoSchema.safeParse(meal.totals)
            if (!parsedTotals.success) {
                logger.error({ mealId: meal.id, issues: parsedTotals.error.issues }, 'Corrupted meal totals in DB')
                throw new AppError('Corrupted meal data', 500);
            }

            let currentSummary = result.get(dateString)
            if (!currentSummary) {
                currentSummary = {
                    date: dateString,
                    totalCalories: 0,
                    totalProteinGrams: 0,
                    totalCarbsGrams: 0,
                    totalFatGrams: 0,
                    totalWaterMl: 0,
                    mealCount: 0,
                }
                result.set(dateString, currentSummary)
            }

            currentSummary.totalCalories += parsedTotals.data.calories
            currentSummary.totalProteinGrams += parsedTotals.data.proteinGrams
            currentSummary.totalCarbsGrams += parsedTotals.data.carbsGrams
            currentSummary.totalFatGrams += parsedTotals.data.fatGrams
            currentSummary.totalWaterMl += parsedTotals.data.waterMl
            currentSummary.mealCount += 1
        }

        return Array.from(result.values());
    },
};