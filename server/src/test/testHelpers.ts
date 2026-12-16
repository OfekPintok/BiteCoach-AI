import { randomUUID } from 'node:crypto';
import jwt from 'jsonwebtoken';
import { env } from '../config/env';
import { prisma } from '../config/prisma';
import type { CreateMealDto } from '../modules/meals/meals.dto';

export function uniqueEmail(prefix: string): string {
  return `${prefix}.${randomUUID()}@test.bitecoach.local`;
}

export function signTestToken(
  payload: Record<string, unknown>,
  options?: jwt.SignOptions,
): string {
  return jwt.sign(payload, env.JWT_SECRET, options);
}

export function signUserToken(userId: string, options?: jwt.SignOptions): string {
  return signTestToken({ userId }, options);
}

export async function cleanupUsersById(userIds: string[]): Promise<void> {
  if (userIds.length === 0) return;
  await prisma.user.deleteMany({
    where: { id: { in: userIds } },
  });
}

export async function cleanupUsersByEmail(emails: string[]): Promise<void> {
  if (emails.length === 0) return;
  await prisma.user.deleteMany({
    where: { email: { in: emails } },
  });
}

export function buildValidMealPayload(overrides: Partial<CreateMealDto> = {}): CreateMealDto {
  return {
    clientId: randomUUID(),
    timestampEpochMillis: Date.UTC(2026, 5, 15, 12, 0, 0),
    rawInput: 'Grilled chicken breast with rice and a glass of water',
    openingText: 'Logged your grilled chicken and rice.',
    items: [
      {
        id: 'item-1',
        name: 'Grilled Chicken Breast',
        emoji: '🍗',
        portionDescription: '150g',
        grams: 150,
        macros: {
          calories: 248,
          proteinGrams: 46.5,
          carbsGrams: 0,
          fatGrams: 5.4,
          waterMl: 0,
        },
      },
      {
        id: 'item-2',
        name: 'Steamed Rice',
        emoji: '🍚',
        portionDescription: '1 cup',
        grams: 158,
        macros: {
          calories: 205,
          proteinGrams: 4.3,
          carbsGrams: 44.5,
          fatGrams: 0.4,
          waterMl: 0,
        },
      },
    ],
    totals: {
      calories: 453,
      proteinGrams: 50.8,
      carbsGrams: 44.5,
      fatGrams: 5.8,
      waterMl: 300,
    },
    coachTip: 'Great lean protein balance!',
    note: 'Post-workout lunch',
    source: 'AI',
    chatInteractions: [
      {
        id: 'chat-1',
        rawInput: 'Grilled chicken breast with rice and a glass of water',
        openingText: 'Logged your grilled chicken and rice.',
        timestampEpochMillis: Date.UTC(2026, 5, 15, 12, 0, 0),
      },
    ],
    ...overrides,
  };
}
