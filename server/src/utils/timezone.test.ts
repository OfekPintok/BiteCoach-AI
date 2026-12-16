import { describe, it, expect } from 'vitest';
import {
  getDayBoundsEpochMillis,
  isValidTimeZone,
  parseUtcDateMs,
  toLocalDateString,
} from './timezone';
import { AppError } from '../core/AppError';

describe('timezone utils', () => {
  describe('getDayBoundsEpochMillis', () => {
    it('returns exact [startMs, endMs) bounds for UTC', () => {
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-06-15', 'UTC');
      expect(startMs).toBe(BigInt(Date.UTC(2026, 5, 15, 0, 0, 0, 0)));
      expect(endMs).toBe(BigInt(Date.UTC(2026, 5, 16, 0, 0, 0, 0)));
      expect(endMs - startMs).toBe(24n * 60n * 60n * 1000n);
    });

    it('returns exact [startMs, endMs) bounds for Asia/Jerusalem (winter UTC+2)', () => {
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-01-15', 'Asia/Jerusalem');
      // 2026-01-15 00:00:00+02:00 === 2026-01-14 22:00:00Z
      expect(startMs).toBe(BigInt(Date.UTC(2026, 0, 14, 22, 0, 0, 0)));
      expect(endMs).toBe(BigInt(Date.UTC(2026, 0, 15, 22, 0, 0, 0)));
      expect(endMs - startMs).toBe(24n * 60n * 60n * 1000n);
    });

    it('returns exact [startMs, endMs) bounds for America/New_York (winter UTC-5)', () => {
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-01-15', 'America/New_York');
      // 2026-01-15 00:00:00-05:00 === 2026-01-15 05:00:00Z
      expect(startMs).toBe(BigInt(Date.UTC(2026, 0, 15, 5, 0, 0, 0)));
      expect(endMs).toBe(BigInt(Date.UTC(2026, 0, 16, 5, 0, 0, 0)));
      expect(endMs - startMs).toBe(24n * 60n * 60n * 1000n);
    });

    it('handles DST spring forward in Asia/Jerusalem (23-hour day)', () => {
      // Israel DST 2026 starts Friday, March 27
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-03-27', 'Asia/Jerusalem');
      expect(endMs - startMs).toBe(23n * 60n * 60n * 1000n);
      expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-03-27');
      expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-03-27');
      expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-03-28');
    });

    it('handles DST fall back in Asia/Jerusalem (25-hour day)', () => {
      // Israel DST 2026 ends Sunday, October 25
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-10-25', 'Asia/Jerusalem');
      expect(endMs - startMs).toBe(25n * 60n * 60n * 1000n);
      expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-10-25');
      expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-10-25');
      expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-10-26');
    });

    it('handles DST spring forward and fall back in America/New_York', () => {
      // US DST 2026: March 8 (23h) and November 1 (25h)
      const spring = getDayBoundsEpochMillis('2026-03-08', 'America/New_York');
      expect(spring.endMs - spring.startMs).toBe(23n * 60n * 60n * 1000n);

      const fall = getDayBoundsEpochMillis('2026-11-01', 'America/New_York');
      expect(fall.endMs - fall.startMs).toBe(25n * 60n * 60n * 1000n);
    });

    it('handles leap day (2024-02-29) and year boundaries (2025-12-31)', () => {
      const leap = getDayBoundsEpochMillis('2024-02-29', 'UTC');
      expect(leap.startMs).toBe(BigInt(Date.UTC(2024, 1, 29, 0, 0, 0, 0)));
      expect(leap.endMs).toBe(BigInt(Date.UTC(2024, 2, 1, 0, 0, 0, 0)));

      const nye = getDayBoundsEpochMillis('2025-12-31', 'Asia/Jerusalem');
      expect(toLocalDateString(nye.startMs, 'Asia/Jerusalem')).toBe('2025-12-31');
      expect(toLocalDateString(nye.endMs - 1n, 'Asia/Jerusalem')).toBe('2025-12-31');
      expect(toLocalDateString(nye.endMs, 'Asia/Jerusalem')).toBe('2026-01-01');
    });

    it('throws AppError(400) for an invalid timezone', () => {
      for (const badTz of ['Invalid/Zone', '', 'Mars/Phobos', 'Not_A_Zone']) {
        expect(() => getDayBoundsEpochMillis('2026-06-15', badTz)).toThrow(AppError);
        try {
          getDayBoundsEpochMillis('2026-06-15', badTz);
        } catch (err) {
          expect(err).toBeInstanceOf(AppError);
          expect((err as AppError).statusCode).toBe(400);
        }
      }
    });

    it('throws AppError(400) for malformed dateStr', () => {
      for (const bad of ['2026-6-15', '15-06-2026', 'not-a-date', '2026/06/15', '']) {
        expect(() => getDayBoundsEpochMillis(bad, 'UTC')).toThrow(AppError);
        try {
          getDayBoundsEpochMillis(bad, 'UTC');
        } catch (err) {
          expect(err).toBeInstanceOf(AppError);
          expect((err as AppError).statusCode).toBe(400);
        }
      }
    });

    it('throws AppError(400) for rollover calendar dates like 2026-02-30', () => {
      for (const rollover of ['2026-02-30', '2026-02-29', '2026-04-31', '2026-13-01']) {
        expect(() => getDayBoundsEpochMillis(rollover, 'UTC')).toThrow(AppError);
        try {
          getDayBoundsEpochMillis(rollover, 'UTC');
        } catch (err) {
          expect(err).toBeInstanceOf(AppError);
          expect((err as AppError).statusCode).toBe(400);
        }
      }
    });
  });

  describe('toLocalDateString', () => {
    it('formats timestamps consistently right before and after local midnight in positive offset', () => {
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-06-15', 'Asia/Jerusalem');
      expect(toLocalDateString(startMs - 1n, 'Asia/Jerusalem')).toBe('2026-06-14');
      expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-06-15');
      expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-06-15');
      expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-06-16');
    });

    it('formats timestamps consistently right before and after local midnight in negative offset', () => {
      const { startMs, endMs } = getDayBoundsEpochMillis('2026-01-15', 'America/New_York');
      expect(toLocalDateString(startMs - 1n, 'America/New_York')).toBe('2026-01-14');
      expect(toLocalDateString(startMs, 'America/New_York')).toBe('2026-01-15');
      expect(toLocalDateString(endMs - 1n, 'America/New_York')).toBe('2026-01-15');
      expect(toLocalDateString(endMs, 'America/New_York')).toBe('2026-01-16');
    });
  });

  describe('parseUtcDateMs', () => {
    it('parses YYYY-MM-DD into exact UTC midnight epoch milliseconds', () => {
      expect(parseUtcDateMs('2026-01-01')).toBe(Date.UTC(2026, 0, 1));
      expect(parseUtcDateMs('2026-12-31')).toBe(Date.UTC(2026, 11, 31));
      expect(parseUtcDateMs('2026-01-02') - parseUtcDateMs('2026-01-01')).toBe(86_400_000);
    });
  });

  describe('isValidTimeZone', () => {
    it('returns true for valid IANA timezones', () => {
      for (const tz of ['UTC', 'Asia/Jerusalem', 'America/New_York', 'Europe/London', 'Pacific/Auckland']) {
        expect(isValidTimeZone(tz)).toBe(true);
      }
    });

    it('returns false for invalid timezone identifiers', () => {
      for (const tz of ['', 'Invalid/Zone', 'Mars/Olympus', 'GMT+25', '   ']) {
        expect(isValidTimeZone(tz)).toBe(false);
      }
    });
  });
});
