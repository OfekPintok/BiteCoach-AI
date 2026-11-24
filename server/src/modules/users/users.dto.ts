import { z } from 'zod';
import { User } from '../../generated/prisma/client';

export const BodyMetricsSchema = z
  .object({
    weight: z.number().positive().optional(),
    height: z.number().positive().optional(),
    age: z.number().int().positive().optional(),
    gender: z.string().min(1).optional(),
    activityLevel: z.string().min(1).optional(),
    goalType: z.string().min(1).optional(),
  })
  .loose();

// PUT /api/v1/users/me/goals
export const UpdateGoalsDtoSchema = z.object({
  dailyCalories: z.number().int().positive('Daily calories must be a positive integer'),
  dailyProteinGrams: z.number().nonnegative('Daily protein must be a non-negative number'),
  dailyCarbsGrams: z.number().nonnegative('Daily carbs must be a non-negative number'),
  dailyFatGrams: z.number().nonnegative('Daily fat must be a non-negative number'),
  dailyWaterMl: z.number().int().positive('Daily water must be a positive integer'),
  bodyMetrics: BodyMetricsSchema.nullable().optional(),
});
export type UpdateGoalsDto = z.infer<typeof UpdateGoalsDtoSchema>;

export const QuietHoursSchema = z.object({
  startTime: z.string().min(1, 'Start time is required'),
  endTime: z.string().min(1, 'End time is required'),
});

export const NotificationPreferencesSchema = z.object({
  skippedMealsEnabled: z.boolean().optional(),
  hydrationAlertsEnabled: z.boolean().optional(),
  quietHours: QuietHoursSchema.optional(),
});

// PATCH /api/v1/users/settings
export const UpdateSettingsDtoSchema = z.object({
  name: z.string().trim().min(1, 'Name must be at least 1 character').optional(),
  languagePreference: z.enum(['en', 'he']).optional(),
  timezone: z.string().trim().min(1, 'Timezone must be at least 1 character').optional(),
  notificationPreferences: NotificationPreferencesSchema.optional(),
});
export type UpdateSettingsDto = z.infer<typeof UpdateSettingsDtoSchema>;

export const toUserProfileResponse = (user: User) => ({
  id: user.id,
  email: user.email,
  name: user.name,
  authProvider: user.authProvider,
  goalsConfigured: user.goalsConfigured,
  dailyGoals: {
    calories: user.dailyCalories,
    proteinGrams: user.dailyProteinGrams,
    carbsGrams: user.dailyCarbsGrams,
    fatGrams: user.dailyFatGrams,
    waterMl: user.dailyWaterMl,
  },
  bodyMetrics: user.bodyMetrics,
  settings: {
    notificationPreferences: user.notificationPreferences,
    languagePreference: user.languagePreference,
    timezone: user.timezone,
  },
});

export type UserProfileResponse = ReturnType<typeof toUserProfileResponse>;
