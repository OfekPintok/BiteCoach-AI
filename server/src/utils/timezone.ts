import {AppError} from '../core/AppError';

export const getDayBoundsEpochMillis = (
    dateStr: string,
    timeZone: string
): { startMs: bigint; endMs: bigint } => {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) {
        throw new AppError(`Invalid date: ${dateStr}`, 400);
    }

    const [year, month, day] = dateStr.split('-').map(Number);
    const parsed = new Date(Date.UTC(year, month - 1, day));
    if (
        parsed.getUTCFullYear() !== year ||
        parsed.getUTCMonth() + 1 !== month ||
        parsed.getUTCDate() !== day
    ) {
        throw new AppError(`Invalid date: ${dateStr}`, 400);
    }

    try {
        Intl.DateTimeFormat(undefined, {timeZone});
    } catch {
        throw new AppError(`Invalid timezone: ${timeZone}`, 400);
    }

    const localMidnightToUtcMs = (y: number, m: number, d: number): number => {
        const utcGuess = Date.UTC(y, m - 1, d, 0, 0, 0, 0);
        const getOffsetMs = (utcMs: number): number => {
            const parts = new Intl.DateTimeFormat('en-US', {
                timeZone,
                year: 'numeric',
                month: '2-digit',
                day: '2-digit',
                hour: '2-digit',
                minute: '2-digit',
                second: '2-digit',
                hourCycle: 'h23',
            }).formatToParts(new Date(utcMs));

            const map = Object.fromEntries(parts.map((p) => [p.type, Number(p.value)]));
            const wallClockAsUtc = Date.UTC(
                map.year,
                map.month - 1,
                map.day,
                map.hour,
                map.minute,
                map.second
            );
            return wallClockAsUtc - utcMs;
        };

        const firstPass = utcGuess - getOffsetMs(utcGuess);
        return utcGuess - getOffsetMs(firstPass);
    };

    const startMs = localMidnightToUtcMs(year, month, day);

    const nextDay = new Date(Date.UTC(year, month - 1, day + 1));
    const endMs = localMidnightToUtcMs(
        nextDay.getUTCFullYear(),
        nextDay.getUTCMonth() + 1,
        nextDay.getUTCDate()
    );

    return {
        startMs: BigInt(startMs),
        endMs: BigInt(endMs),
    };
};

export const toLocalDateString = (epochMs: bigint, timeZone: string): string => {
    return new Intl.DateTimeFormat('en-CA', {timeZone}).format(new Date(Number(epochMs)));
};

export const parseUtcDateMs = (dateStr: string): number => {
    const [y, m, d] = dateStr.split('-').map(Number);
    return Date.UTC(y, m - 1, d);
};

export const isValidTimeZone = (timeZone: string): boolean => {
    try {
        Intl.DateTimeFormat(undefined, { timeZone });
        return true;
    } catch {
        return false;
    }
};