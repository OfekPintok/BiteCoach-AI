import { z } from 'zod';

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
