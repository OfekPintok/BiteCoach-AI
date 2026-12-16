import { z } from 'zod';
import { Meal } from '../../generated/prisma/client';
import { isValidTimeZone, parseUtcDateMs } from "../../utils/timezone";

const dateStringSchema = z.iso.date('Date must be in YYYY-MM-DD format');
const timeZoneSchema = z
    .string()
    .trim()
    .min(1)
    .default('UTC')
    .refine(isValidTimeZone, { message: 'Invalid timezone' })

export const MealIdSchema = z.cuid2('Invalid meal ID').min(20, 'Invalid meal ID');

export const MealSourceSchema = z.enum(['AI', 'MANUAL_EDITED']);

export const MealMacrosDtoSchema = z.object({
    calories: z.number().int().nonnegative('calories must be a non-negative integer'),
    proteinGrams: z.number().nonnegative('proteinGrams must be a non-negative number'),
    carbsGrams: z.number().nonnegative('carbsGrams must be a non-negative number'),
    fatGrams: z.number().nonnegative('fatGrams must be a non-negative number'),
    waterMl: z.number().int().nonnegative('waterMl must be a non-negative integer').default(0),
});
export type MealMacrosDto = z.infer<typeof MealMacrosDtoSchema>;

export const MealItemDtoSchema = z.object({
    id: z.string().min(1, 'Meal item id is required'),
    name: z.string().min(1, 'Meal item name is required'),
    emoji: z.string(),
    portionDescription: z.string(),
    grams: z.number().int().nonnegative('grams must be a non-negative integer'),
    macros: MealMacrosDtoSchema,
});
export type MealItemDto = z.infer<typeof MealItemDtoSchema>;

export const MealChatInteractionDtoSchema = z.object({
    id: z.string().min(1, 'Interaction id is required'),
    rawInput: z.string(),
    openingText: z.string(),
    timestampEpochMillis: z.number().int().positive('timestampEpochMillis must be a positive integer'),
});
export type MealChatInteractionDto = z.infer<typeof MealChatInteractionDtoSchema>;

// POST /api/v1/meals
export const CreateMealDtoSchema = z.object({
    clientId: z.uuid('clientId must be a valid UUID'),
    timestampEpochMillis: z.number().int().positive('timestampEpochMillis must be a positive integer'),
    rawInput: z.string().min(1, 'rawInput is required'),
    openingText: z.string(),
    items: z.array(MealItemDtoSchema),
    totals: MealMacrosDtoSchema,
    coachTip: z.string().default(''),
    note: z.string().nullable().optional(),
    source: MealSourceSchema.default('AI'),
    chatInteractions: z.array(MealChatInteractionDtoSchema).default([]),
});
export type CreateMealDto = z.infer<typeof CreateMealDtoSchema>;

// PATCH /api/v1/meals/:id
export const UpdateMealDtoSchema = z.object({
    items: z.array(MealItemDtoSchema).optional(),
    totals: MealMacrosDtoSchema.optional(),
    note: z.string().nullable().optional(),
    source: MealSourceSchema.optional(),
    rawInput: z.string().min(1, 'rawInput cannot be empty').optional(),
    openingText: z.string().optional(),
    coachTip: z.string().optional(),
    chatInteractions: z.array(MealChatInteractionDtoSchema).optional(),
});
export type UpdateMealDto = z.infer<typeof UpdateMealDtoSchema>;

// GET /api/v1/meals
export const MealListQuerySchema = z.object({
    date: dateStringSchema,
    timezone: timeZoneSchema
});
export type MealListQuery = z.infer<typeof MealListQuerySchema>;

const MS_PER_DAY = 86_400_000;
const MAX_SUMMARY_RANGE_DAYS = 366;

// GET /api/v1/meals/summary
export const MealSummaryQuerySchema = z.object({
    from: dateStringSchema,
    to: dateStringSchema,
    timezone: timeZoneSchema,
}).refine(
    (data) => {
        const fromMs = parseUtcDateMs(data.from)
        const toMs = parseUtcDateMs(data.to)
        if (Number.isNaN(fromMs) || Number.isNaN(toMs)) return true;

        const diffDays = (toMs - fromMs) / MS_PER_DAY
        return diffDays >= 0 && diffDays <= MAX_SUMMARY_RANGE_DAYS
    },
    {
        message: `Date range must be between 0 and ${MAX_SUMMARY_RANGE_DAYS} days`,
        path: ['to'],
    }
);
export type MealSummaryQuery = z.infer<typeof MealSummaryQuerySchema>;

export const toMealResponse = (meal: Meal) => ({
    serverId: meal.id,
    clientId: meal.clientId,
    timestampEpochMillis: Number(meal.timestampEpochMillis),
    rawInput: meal.rawInput,
    openingText: meal.openingText,
    items: meal.items,
    totals: meal.totals,
    coachTip: meal.coachTip,
    note: meal.note,
    source: meal.source,
    chatInteractions: meal.chatInteractions,
});

export type MealResponse = ReturnType<typeof toMealResponse>;

export type DailySummaryResponse = {
    date: string;
    totalCalories: number;
    totalProteinGrams: number;
    totalCarbsGrams: number;
    totalFatGrams: number;
    totalWaterMl: number;
    mealCount: number;
};