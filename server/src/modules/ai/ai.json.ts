import { randomUUID } from 'node:crypto';
import {
  MealItemDto,
  MealMacrosDto,
  ParseMealResponse,
  ParseMealResponseSchema,
  RawLlmMealResponseSchema,
} from './ai.dto';

export type NormalizedMealResult =
  | { kind: 'NOT_A_MEAL' }
  | { kind: 'MEAL'; response: ParseMealResponse };

const FENCED_JSON_REGEX = /^```(?:json)?[ \t]*(?:\r?\n)?([\s\S]*?)(?:\r?\n)?```$/i;

export const stripJsonFences = (raw: string): string => {
  const trimmed = raw.trim();
  const match = FENCED_JSON_REGEX.exec(trimmed);
  if (match) {
    return match[1].trim();
  }
  return trimmed;
};

const roundNonNegativeInt = (value: number): number => {
  const rounded = Math.round(value);
  return Object.is(rounded, -0) ? 0 : rounded;
};

const roundOneDecimal = (value: number): number => {
  const rounded = Math.round(value * 10) / 10;
  return Object.is(rounded, -0) ? 0 : rounded;
};

export const normalizeAndBuildMealResponse = (raw: string): NormalizedMealResult => {
  const cleaned = stripJsonFences(raw);
  const parsedJson: unknown = JSON.parse(cleaned);
  const validated = RawLlmMealResponseSchema.parse(parsedJson);

  if (!validated.isMeal) {
    return { kind: 'NOT_A_MEAL' };
  }

  const items: MealItemDto[] = validated.items.map((item) => ({
    id: randomUUID(),
    name: item.name,
    emoji: item.emoji,
    portionDescription: item.portionDescription,
    grams: roundNonNegativeInt(item.grams),
    macros: {
      calories: roundNonNegativeInt(item.macros.calories),
      proteinGrams: roundOneDecimal(item.macros.proteinGrams),
      carbsGrams: roundOneDecimal(item.macros.carbsGrams),
      fatGrams: roundOneDecimal(item.macros.fatGrams),
      waterMl: roundNonNegativeInt(item.macros.waterMl ?? 0),
    },
  }));

  const totals: MealMacrosDto = items.reduce<MealMacrosDto>(
    (acc, item) => ({
      calories: acc.calories + item.macros.calories,
      proteinGrams: roundOneDecimal(acc.proteinGrams + item.macros.proteinGrams),
      carbsGrams: roundOneDecimal(acc.carbsGrams + item.macros.carbsGrams),
      fatGrams: roundOneDecimal(acc.fatGrams + item.macros.fatGrams),
      waterMl: acc.waterMl + item.macros.waterMl,
    }),
    {
      calories: 0,
      proteinGrams: 0,
      carbsGrams: 0,
      fatGrams: 0,
      waterMl: 0,
    },
  );

  const response = ParseMealResponseSchema.parse({
    openingText: validated.openingText,
    items,
    totals,
    coachTip: validated.coachTip,
  });

  return { kind: 'MEAL', response };
};
