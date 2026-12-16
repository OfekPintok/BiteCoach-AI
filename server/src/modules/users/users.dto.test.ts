import { describe, expect, it } from 'vitest';
import {
  BodyMetricsSchema,
  NotificationPreferencesSchema,
  UpdateGoalsDtoSchema,
  UpdateSettingsDtoSchema,
} from './users.dto';

describe('Users DTO schemas', () => {
  describe('UpdateGoalsDtoSchema', () => {
    const validGoals = {
      dailyCalories: 2000,
      dailyProteinGrams: 150,
      dailyCarbsGrams: 200,
      dailyFatGrams: 67,
      dailyWaterMl: 2500,
    };

    it('accepts valid goals with zero macros and optional/null bodyMetrics', () => {
      expect(
        UpdateGoalsDtoSchema.parse({
          dailyCalories: 1,
          dailyProteinGrams: 0,
          dailyCarbsGrams: 0,
          dailyFatGrams: 0,
          dailyWaterMl: 1,
        }),
      ).toEqual({
        dailyCalories: 1,
        dailyProteinGrams: 0,
        dailyCarbsGrams: 0,
        dailyFatGrams: 0,
        dailyWaterMl: 1,
      });

      expect(
        UpdateGoalsDtoSchema.parse({
          ...validGoals,
          bodyMetrics: null,
        }).bodyMetrics,
      ).toBeNull();
    });

    it('rejects zero, negative, or fractional dailyCalories and dailyWaterMl', () => {
      for (const bad of [0, -100, 1999.5]) {
        expect(
          UpdateGoalsDtoSchema.safeParse({ ...validGoals, dailyCalories: bad }).success,
        ).toBe(false);
        expect(
          UpdateGoalsDtoSchema.safeParse({ ...validGoals, dailyWaterMl: bad }).success,
        ).toBe(false);
      }
    });

    it('rejects negative macro grams but allows fractional positive values', () => {
      expect(
        UpdateGoalsDtoSchema.safeParse({ ...validGoals, dailyProteinGrams: -0.1 }).success,
      ).toBe(false);
      expect(
        UpdateGoalsDtoSchema.safeParse({ ...validGoals, dailyCarbsGrams: -1 }).success,
      ).toBe(false);
      expect(
        UpdateGoalsDtoSchema.safeParse({ ...validGoals, dailyFatGrams: -5 }).success,
      ).toBe(false);

      expect(
        UpdateGoalsDtoSchema.safeParse({
          ...validGoals,
          dailyProteinGrams: 155.5,
          dailyCarbsGrams: 210.25,
          dailyFatGrams: 62.75,
        }).success,
      ).toBe(true);
    });

    it('validates BodyMetricsSchema bounds and allows loose extra keys', () => {
      const parsed = BodyMetricsSchema.parse({
        weight: 75.5,
        height: 180,
        age: 30,
        gender: 'male',
        customField: 'preserved',
      });
      expect(parsed).toMatchObject({ weight: 75.5, customField: 'preserved' });

      expect(BodyMetricsSchema.safeParse({ weight: 0 }).success).toBe(false);
      expect(BodyMetricsSchema.safeParse({ height: -10 }).success).toBe(false);
      expect(BodyMetricsSchema.safeParse({ age: 29.5 }).success).toBe(false);
      expect(BodyMetricsSchema.safeParse({ age: 0 }).success).toBe(false);
    });
  });

  describe('UpdateSettingsDtoSchema', () => {
    it('accepts empty payload and trims name and timezone', () => {
      expect(UpdateSettingsDtoSchema.parse({})).toEqual({});

      const parsed = UpdateSettingsDtoSchema.parse({
        name: '  Dana  ',
        languagePreference: 'he',
        timezone: '  Asia/Jerusalem  ',
        notificationPreferences: {
          skippedMealsEnabled: false,
          quietHours: { startTime: '23:00', endTime: '07:00' },
        },
      });
      expect(parsed).toEqual({
        name: 'Dana',
        languagePreference: 'he',
        timezone: 'Asia/Jerusalem',
        notificationPreferences: {
          skippedMealsEnabled: false,
          quietHours: { startTime: '23:00', endTime: '07:00' },
        },
      });
    });

    it('rejects unsupported languagePreference and whitespace-only strings', () => {
      expect(
        UpdateSettingsDtoSchema.safeParse({ languagePreference: 'fr' }).success,
      ).toBe(false);
      expect(UpdateSettingsDtoSchema.safeParse({ name: '   ' }).success).toBe(false);
      expect(UpdateSettingsDtoSchema.safeParse({ timezone: '   ' }).success).toBe(false);
    });

    it('rejects invalid quietHours inside notificationPreferences', () => {
      expect(
        NotificationPreferencesSchema.safeParse({
          quietHours: { startTime: '', endTime: '08:00' },
        }).success,
      ).toBe(false);
      expect(
        NotificationPreferencesSchema.safeParse({
          quietHours: { startTime: '22:00', endTime: '' },
        }).success,
      ).toBe(false);
    });
  });
});
