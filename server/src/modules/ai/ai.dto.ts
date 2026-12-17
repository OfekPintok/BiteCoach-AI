import { z } from 'zod';
import {
  MealItemDto,
  MealItemDtoSchema,
  MealMacrosDto,
  MealMacrosDtoSchema,
} from '../../contracts/meal.contracts';

export const SupportedLanguageSchema = z.enum(['he', 'en']);
export type SupportedLanguage = z.infer<typeof SupportedLanguageSchema>;

export const ParseMealRequestSchema = z.object({
  text: z.string().trim().min(1, 'text must not be empty').max(1000, 'text must be at most 1000 characters'),
  language: SupportedLanguageSchema.optional(),
});
export type ParseMealRequest = z.infer<typeof ParseMealRequestSchema>;

export const RawLlmMacrosSchema = z.object({
  calories: z.number().finite().nonnegative(),
  proteinGrams: z.number().finite().nonnegative(),
  carbsGrams: z.number().finite().nonnegative(),
  fatGrams: z.number().finite().nonnegative(),
  waterMl: z.number().finite().nonnegative().optional(),
});
export type RawLlmMacros = z.infer<typeof RawLlmMacrosSchema>;

export const RawLlmMealItemSchema = z.object({
  name: z.string().trim().min(1),
  emoji: z.string(),
  portionDescription: z.string(),
  grams: z.number().finite().nonnegative(),
  macros: RawLlmMacrosSchema,
});
export type RawLlmMealItem = z.infer<typeof RawLlmMealItemSchema>;

export const RawLlmMealResponseSchema = z.discriminatedUnion('isMeal', [
  z.object({
    isMeal: z.literal(false),
  }),
  z.object({
    isMeal: z.literal(true),
    openingText: z.string(),
    items: z.array(RawLlmMealItemSchema).min(1),
    coachTip: z.string(),
  }),
]);
export type RawLlmMealResponse = z.infer<typeof RawLlmMealResponseSchema>;

export const ParseMealResponseSchema = z.object({
  openingText: z.string(),
  items: z.array(MealItemDtoSchema).min(1),
  totals: MealMacrosDtoSchema,
  coachTip: z.string(),
});
export type ParseMealResponse = z.infer<typeof ParseMealResponseSchema>;

export type { MealItemDto, MealMacrosDto };
