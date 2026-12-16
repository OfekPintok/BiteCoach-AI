import {describe, it, expect} from 'vitest';
import {getDayBoundsEpochMillis, toLocalDateString} from './timezone';
import {AppError} from '../core/AppError';

describe('timezone utils', () => {
    describe('getDayBoundsEpochMillis', () => {
        it('returns exact [startMs, endMs) bounds for UTC', () => {
            const {startMs, endMs} = getDayBoundsEpochMillis('2026-06-15', 'UTC');
            expect(startMs).toBe(BigInt(Date.UTC(2026, 5, 15, 0, 0, 0, 0)));
            expect(endMs).toBe(BigInt(Date.UTC(2026, 5, 16, 0, 0, 0, 0)));
            expect(endMs - startMs).toBe(24n * 60n * 60n * 1000n);
        });

        it('returns exact [startMs, endMs) bounds for Asia/Jerusalem (winter UTC+2)', () => {
            const {startMs, endMs} = getDayBoundsEpochMillis('2026-01-15', 'Asia/Jerusalem');
            // 2026-01-15 00:00:00+02:00 === 2026-01-14 22:00:00Z
            expect(startMs).toBe(BigInt(Date.UTC(2026, 0, 14, 22, 0, 0, 0)));
            expect(endMs).toBe(BigInt(Date.UTC(2026, 0, 15, 22, 0, 0, 0)));
            expect(endMs - startMs).toBe(24n * 60n * 60n * 1000n);
        });

        it('handles DST spring forward in Asia/Jerusalem (23-hour day)', () => {
            // Israel DST 2026 starts Friday, March 27
            const {startMs, endMs} = getDayBoundsEpochMillis('2026-03-27', 'Asia/Jerusalem');
            expect(endMs - startMs).toBe(23n * 60n * 60n * 1000n);
            expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-03-27');
            expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-03-27');
            expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-03-28');
        });

        it('handles DST fall back in Asia/Jerusalem (25-hour day)', () => {
            // Israel DST 2026 ends Sunday, October 25
            const {startMs, endMs} = getDayBoundsEpochMillis('2026-10-25', 'Asia/Jerusalem');
            expect(endMs - startMs).toBe(25n * 60n * 60n * 1000n);
            expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-10-25');
            expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-10-25');
            expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-10-26');
        });

        it('throws AppError(400) for an invalid timezone', () => {
            expect(() => getDayBoundsEpochMillis('2026-06-15', 'Invalid/Zone')).toThrow(AppError);
            try {
                getDayBoundsEpochMillis('2026-06-15', 'Invalid/Zone');
            } catch (err) {
                expect(err).toBeInstanceOf(AppError);
                expect((err as AppError).statusCode).toBe(400);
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
        it('formats timestamps consistently right before and after local midnight', () => {
            const {startMs, endMs} = getDayBoundsEpochMillis('2026-06-15', 'Asia/Jerusalem');
            expect(toLocalDateString(startMs - 1n, 'Asia/Jerusalem')).toBe('2026-06-14');
            expect(toLocalDateString(startMs, 'Asia/Jerusalem')).toBe('2026-06-15');
            expect(toLocalDateString(endMs - 1n, 'Asia/Jerusalem')).toBe('2026-06-15');
            expect(toLocalDateString(endMs, 'Asia/Jerusalem')).toBe('2026-06-16');
        });
    });
});
