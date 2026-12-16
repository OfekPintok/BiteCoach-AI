import { randomUUID } from 'node:crypto';
import { describe, expect, it } from 'vitest';
import {
  CreateMealDtoSchema,
  MealChatInteractionDtoSchema,
  MealIdSchema,
  MealItemDtoSchema,
  MealListQuerySchema,
  MealMacrosDtoSchema,
  MealSourceSchema,
  MealSummaryQuerySchema,
  UpdateMealDtoSchema,
} from './meals.dto';

describe('Meals DTO schemas', () => {
  describe('MealIdSchema', () => {
    it('accepts valid CUID2 identifiers of length >= 20', () => {
      expect(MealIdSchema.safeParse('clxyz1234567890abcdefghij').success).toBe(true);
    });

    it('rejects invalid or too-short IDs including UUIDs and uppercase strings', () => {
      for (const bad of ['', 'short', '1234567890123456789', randomUUID(), 'INVALID_ID_WITH_CAPS_1234']) {
        expect(MealIdSchema.safeParse(bad).success).toBe(false);
      }
    });
  });

  describe('MealSourceSchema', () => {
    it('accepts AI and MANUAL_EDITED and rejects others', () => {
      expect(MealSourceSchema.parse('AI')).toBe('AI');
      expect(MealSourceSchema.parse('MANUAL_EDITED')).toBe('MANUAL_EDITED');
      expect(MealSourceSchema.safeParse('MANUAL').success).toBe(false);
    });
  });

  describe('MealMacrosDtoSchema', () => {
    it('defaults waterMl to 0 and accepts zero/fractional macro grams', () => {
      const parsed = MealMacrosDtoSchema.parse({
        calories: 0,
        proteinGrams: 0,
        carbsGrams: 12.5,
        fatGrams: 3.2,
      });
      expect(parsed).toEqual({
        calories: 0,
        proteinGrams: 0,
        carbsGrams: 12.5,
        fatGrams: 3.2,
        waterMl: 0,
      });
    });

    it('rejects negative values and non-integer calories or waterMl', () => {
      const base = { calories: 100, proteinGrams: 10, carbsGrams: 10, fatGrams: 5, waterMl: 200 };
      expect(MealMacrosDtoSchema.safeParse({ ...base, calories: -1 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, calories: 100.5 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, waterMl: -10 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, waterMl: 250.5 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, proteinGrams: -0.1 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, carbsGrams: -1 }).success).toBe(false);
      expect(MealMacrosDtoSchema.safeParse({ ...base, fatGrams: -1 }).success).toBe(false);
    });
  });

  describe('MealItemDtoSchema & MealChatInteractionDtoSchema', () => {
    it('validates MealItemDtoSchema boundaries', () => {
      const validItem = {
        id: 'i1',
        name: 'Apple',
        emoji: '🍎',
        portionDescription: '1 medium',
        grams: 0,
        macros: { calories: 95, proteinGrams: 0.5, carbsGrams: 25, fatGrams: 0.3 },
      };
      expect(MealItemDtoSchema.safeParse(validItem).success).toBe(true);
      expect(MealItemDtoSchema.safeParse({ ...validItem, id: '' }).success).toBe(false);
      expect(MealItemDtoSchema.safeParse({ ...validItem, name: '' }).success).toBe(false);
      expect(MealItemDtoSchema.safeParse({ ...validItem, grams: -1 }).success).toBe(false);
      expect(MealItemDtoSchema.safeParse({ ...validItem, grams: 12.5 }).success).toBe(false);
    });

    it('validates MealChatInteractionDtoSchema boundaries', () => {
      const valid = {
        id: 'c1',
        rawInput: 'coffee',
        openingText: 'Logged coffee',
        timestampEpochMillis: 1_700_000_000_000,
      };
      expect(MealChatInteractionDtoSchema.safeParse(valid).success).toBe(true);
      expect(MealChatInteractionDtoSchema.safeParse({ ...valid, id: '' }).success).toBe(false);
      expect(MealChatInteractionDtoSchema.safeParse({ ...valid, timestampEpochMillis: 0 }).success).toBe(false);
      expect(MealChatInteractionDtoSchema.safeParse({ ...valid, timestampEpochMillis: -5 }).success).toBe(false);
      expect(MealChatInteractionDtoSchema.safeParse({ ...valid, timestampEpochMillis: 1.5 }).success).toBe(false);
    });
  });

  describe('CreateMealDtoSchema', () => {
    const minimalValid = {
      clientId: randomUUID(),
      timestampEpochMillis: 1_750_000_000_000,
      rawInput: '2 eggs',
      openingText: 'Logged 2 eggs',
      items: [],
      totals: { calories: 140, proteinGrams: 12, carbsGrams: 1, fatGrams: 10 },
    };

    it('applies default values for coachTip, source, chatInteractions, and totals.waterMl', () => {
      const parsed = CreateMealDtoSchema.parse(minimalValid);
      expect(parsed.coachTip).toBe('');
      expect(parsed.source).toBe('AI');
      expect(parsed.chatInteractions).toEqual([]);
      expect(parsed.totals.waterMl).toBe(0);
    });

    it('rejects non-UUID clientId, non-positive timestamp, and empty rawInput', () => {
      expect(CreateMealDtoSchema.safeParse({ ...minimalValid, clientId: 'not-a-uuid' }).success).toBe(false);
      expect(CreateMealDtoSchema.safeParse({ ...minimalValid, timestampEpochMillis: 0 }).success).toBe(false);
      expect(CreateMealDtoSchema.safeParse({ ...minimalValid, timestampEpochMillis: -100 }).success).toBe(false);
      expect(CreateMealDtoSchema.safeParse({ ...minimalValid, rawInput: '' }).success).toBe(false);
    });
  });

  describe('UpdateMealDtoSchema', () => {
    it('accepts empty partial updates and nullable note, rejects empty rawInput', () => {
      expect(UpdateMealDtoSchema.parse({})).toEqual({});
      expect(UpdateMealDtoSchema.parse({ note: null, source: 'MANUAL_EDITED' })).toEqual({
        note: null,
        source: 'MANUAL_EDITED',
      });
      expect(UpdateMealDtoSchema.safeParse({ rawInput: '' }).success).toBe(false);
    });
  });

  describe('MealListQuerySchema', () => {
    it('defaults timezone to UTC and accepts valid date + IANA timezone', () => {
      expect(MealListQuerySchema.parse({ date: '2026-06-15' })).toEqual({
        date: '2026-06-15',
        timezone: 'UTC',
      });
      expect(MealListQuerySchema.parse({ date: '2026-06-15', timezone: '  Asia/Jerusalem  ' })).toEqual({
        date: '2026-06-15',
        timezone: 'Asia/Jerusalem',
      });
    });

    it('rejects invalid dates and invalid timezones', () => {
      expect(MealListQuerySchema.safeParse({ date: '2026-02-30' }).success).toBe(false);
      expect(MealListQuerySchema.safeParse({ date: '15-06-2026' }).success).toBe(false);
      expect(MealListQuerySchema.safeParse({ date: '2026-06-15', timezone: 'Invalid/Zone' }).success).toBe(false);
    });
  });

  describe('MealSummaryQuerySchema', () => {
    it('accepts single-day range (0 days) and exact 366-day range, defaulting timezone to UTC', () => {
      expect(MealSummaryQuerySchema.parse({ from: '2026-06-15', to: '2026-06-15' })).toEqual({
        from: '2026-06-15',
        to: '2026-06-15',
        timezone: 'UTC',
      });
      // 2025-01-01 to 2026-01-02 is exactly 366 days
      expect(
        MealSummaryQuerySchema.safeParse({ from: '2025-01-01', to: '2026-01-02', timezone: 'Asia/Jerusalem' })
          .success,
      ).toBe(true);
    });

    it('rejects inverted date range (to < from) and ranges exceeding 366 days', () => {
      expect(
        MealSummaryQuerySchema.safeParse({ from: '2026-06-16', to: '2026-06-15' }).success,
      ).toBe(false);
      // 2025-01-01 to 2026-01-03 is 367 days
      expect(
        MealSummaryQuerySchema.safeParse({ from: '2025-01-01', to: '2026-01-03' }).success,
      ).toBe(false);
    });

    it('rejects invalid timezone', () => {
      expect(
        MealSummaryQuerySchema.safeParse({
          from: '2026-06-01',
          to: '2026-06-07',
          timezone: 'Not/Real',
        }).success,
      ).toBe(false);
    });
  });
});
