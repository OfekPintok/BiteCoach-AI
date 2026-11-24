import { prisma } from '../../config/prisma';
import { Prisma } from '../../generated/prisma/client';
import { AppError } from '../../core/AppError';
import { UpdateGoalsDto, UpdateSettingsDto, toUserProfileResponse } from './users.dto';

const isRecordNotFoundError = (err: unknown): boolean =>
  err instanceof Prisma.PrismaClientKnownRequestError && err.code === 'P2025';

export const UsersService = {
  getMe: async (userId: string) => {
    const user = await prisma.user.findUnique({
      where: { id: userId },
    });

    if (!user) {
      throw new AppError('User not found', 404);
    }

    return toUserProfileResponse(user);
  },

  updateGoals: async (userId: string, data: UpdateGoalsDto) => {
    const bodyMetricsValue =
      data.bodyMetrics === undefined
        ? undefined
        : data.bodyMetrics === null
          ? Prisma.JsonNull
          : (data.bodyMetrics as Prisma.InputJsonValue);

    try {
      const updatedUser = await prisma.user.update({
        where: { id: userId },
        data: {
          dailyCalories: data.dailyCalories,
          dailyProteinGrams: data.dailyProteinGrams,
          dailyCarbsGrams: data.dailyCarbsGrams,
          dailyFatGrams: data.dailyFatGrams,
          dailyWaterMl: data.dailyWaterMl,
          bodyMetrics: bodyMetricsValue,
          goalsConfigured: true,
        },
      });

      return toUserProfileResponse(updatedUser);
    } catch (err) {
      if (isRecordNotFoundError(err)) {
        throw new AppError('User not found', 404);
      }
      throw err;
    }
  },

  updateSettings: async (userId: string, data: UpdateSettingsDto) => {
    let mergedPrefs: Prisma.InputJsonValue | undefined;

    if (data.notificationPreferences) {
      const existingUser = await prisma.user.findUnique({
        where: { id: userId },
      });

      if (!existingUser) {
        throw new AppError('User not found', 404);
      }

      const existingPrefs = (existingUser.notificationPreferences as Record<string, unknown>) ?? {};
      mergedPrefs = {
        ...existingPrefs,
        ...data.notificationPreferences,
      } as Prisma.InputJsonValue;
    }

    try {
      const updatedUser = await prisma.user.update({
        where: { id: userId },
        data: {
          name: data.name,
          languagePreference: data.languagePreference,
          timezone: data.timezone,
          notificationPreferences: mergedPrefs,
        },
      });

      return toUserProfileResponse(updatedUser);
    } catch (err) {
      if (isRecordNotFoundError(err)) {
        throw new AppError('User not found', 404);
      }
      throw err;
    }
  },

  deleteMe: async (userId: string) => {
    try {
      await prisma.user.delete({
        where: { id: userId },
      });
    } catch (err) {
      if (isRecordNotFoundError(err)) {
        throw new AppError('User not found', 404);
      }
      throw err;
    }
  },
};
