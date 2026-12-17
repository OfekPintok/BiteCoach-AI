import { describe, expect, it } from 'vitest';
import { ParseMealRequestSchema } from './ai.dto';
import { normalizeAndBuildMealResponse, stripJsonFences } from './ai.json';

describe('ParseMealRequestSchema', () => {
  it('trims text and accepts valid payloads with optional language', () => {
    const parsed = ParseMealRequestSchema.parse({
      text: '  2 scrambled eggs and toast  ',
      language: 'en',
    });

    expect(parsed).toEqual({
      text: '2 scrambled eggs and toast',
      language: 'en',
    });

    const withoutLang = ParseMealRequestSchema.parse({ text: 'שקשוקה עם לחם' });
    expect(withoutLang).toEqual({ text: 'שקשוקה עם לחם' });

    const hebrew = ParseMealRequestSchema.parse({ text: 'שקשוקה', language: 'he' });
    expect(hebrew.language).toBe('he');
  });

  it('rejects empty/whitespace text, >1000 char text, and unsupported language', () => {
    expect(ParseMealRequestSchema.safeParse({ text: '   ' }).success).toBe(false);
    expect(ParseMealRequestSchema.safeParse({ text: 'a'.repeat(1000) }).success).toBe(true);
    expect(ParseMealRequestSchema.safeParse({ text: 'a'.repeat(1001) }).success).toBe(false);
    expect(ParseMealRequestSchema.safeParse({ text: 'apple', language: 'fr' }).success).toBe(false);
  });
});

describe('stripJsonFences', () => {
  it('strips markdown json fences and generic code fences', () => {
    expect(stripJsonFences('```json\n{"isMeal":false}\n```')).toBe('{"isMeal":false}');
    expect(stripJsonFences('  ```\n{"isMeal":false}\n```  ')).toBe('{"isMeal":false}');
    expect(stripJsonFences('  {"isMeal":false}  ')).toBe('{"isMeal":false}');
  });

  it('does not scrape JSON out of surrounding prose', () => {
    const prose = 'Here is your JSON:\n```json\n{"isMeal":false}\n```';
    expect(stripJsonFences(prose)).toBe(prose);
  });
});

describe('normalizeAndBuildMealResponse', () => {
  it('returns NOT_A_MEAL when isMeal is false and ignores extra fields', () => {
    const result = normalizeAndBuildMealResponse(
      '```json\n{"isMeal": false, "reason": "not food", "extra": 123}\n```',
    );
    expect(result).toEqual({ kind: 'NOT_A_MEAL' });
  });

  it('normalizes numbers, avoids -0, assigns fresh UUIDs, and computes deterministic totals', () => {
    const raw = JSON.stringify({
      isMeal: true,
      openingText: 'Logged your breakfast!',
      items: [
        {
          name: 'Oatmeal',
          emoji: '🥣',
          portionDescription: '1 bowl',
          grams: 249.6,
          macros: {
            calories: 150.4,
            proteinGrams: 0.14,
            carbsGrams: 27.06,
            fatGrams: -0,
            waterMl: 120.7,
          },
        },
        {
          name: 'Black Coffee',
          emoji: '☕',
          portionDescription: '1 cup',
          grams: 240.2,
          macros: {
            calories: 5.2,
            proteinGrams: 0.24,
            carbsGrams: 0.14,
            fatGrams: 0.04,
            waterMl: 239.6,
          },
        },
        {
          name: 'Apple',
          emoji: '🍎',
          portionDescription: '1 medium',
          grams: 182.4,
          macros: {
            calories: 95.4,
            proteinGrams: 0.5,
            carbsGrams: 25.1,
            fatGrams: 0.3,
          },
        },
      ],
      coachTip: 'Great fiber start to the day.',
    });

    const first = normalizeAndBuildMealResponse(raw);
    const second = normalizeAndBuildMealResponse(raw);

    expect(first.kind).toBe('MEAL');
    expect(second.kind).toBe('MEAL');
    if (first.kind !== 'MEAL' || second.kind !== 'MEAL') return;

    expect(first.response.items).toHaveLength(3);
    expect(first.response.items[0].id).not.toBe(first.response.items[1].id);
    expect(first.response.items[0].id).not.toBe(second.response.items[0].id);

    expect(first.response.items[0].grams).toBe(250);
    expect(first.response.items[0].macros).toEqual({
      calories: 150,
      proteinGrams: 0.1,
      carbsGrams: 27.1,
      fatGrams: 0,
      waterMl: 121,
    });
    expect(Object.is(first.response.items[0].macros.fatGrams, -0)).toBe(false);

    // Omitted waterMl defaults to 0
    expect(first.response.items[2].macros.waterMl).toBe(0);

    // Totals: calories summed directly (150 + 5 + 95 = 250, NOT 4P+4C+9F = 216),
    // floating-point 0.1 + 0.2 + 0.5 = 0.8 cleanly rounded to 1 decimal, waterMl = 121 + 240 + 0 = 361
    expect(first.response.totals).toEqual({
      calories: 250,
      proteinGrams: 0.8,
      carbsGrams: 52.3,
      fatGrams: 0.3,
      waterMl: 361,
    });
  });

  it('rejects isMeal: true with empty items array', () => {
    const raw = JSON.stringify({
      isMeal: true,
      openingText: 'Nothing here',
      items: [],
      coachTip: 'Try again',
    });

    expect(() => normalizeAndBuildMealResponse(raw)).toThrow();
  });

  it('rejects malformed JSON and prose-wrapped JSON', () => {
    expect(() => normalizeAndBuildMealResponse('not json at all')).toThrow();
    expect(() =>
      normalizeAndBuildMealResponse('Sure! Here you go:\n```json\n{"isMeal":false}\n```'),
    ).toThrow();
  });
});
