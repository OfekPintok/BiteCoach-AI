package com.ofekpintok.bitecoach.core.common

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

public interface CurrentDateProvider {
    /** Returns the instantaneous local date based on current clock and time zone. */
    public fun currentDate(): LocalDate

    /** Emits the current local date immediately, then emits subsequent dates as local midnight is crossed. */
    public fun observeCurrentDate(): Flow<LocalDate>
}

@OptIn(ExperimentalTime::class)
public class DefaultCurrentDateProvider(
    private val clockProvider: ClockProvider,
    private val timeZoneProvider: TimeZoneProvider
) : CurrentDateProvider {

    override fun currentDate(): LocalDate {
        val now = clockProvider.nowEpochMillis()
        val tz = timeZoneProvider.currentTimeZone()
        return epochMillisToLocalDate(now, tz)
    }

    override fun observeCurrentDate(): Flow<LocalDate> = flow {
        while (currentCoroutineContext().isActive) {
            val now = clockProvider.nowEpochMillis()
            val tz = timeZoneProvider.currentTimeZone()
            val date = epochMillisToLocalDate(now, tz)
            emit(date)

            val delayMs = computeDelayUntilNextMidnight(now, tz)
            val sleepMs = delayMs.coerceIn(50L, 30_000L)
            delay(sleepMs)
        }
    }.distinctUntilChanged()

    private fun epochMillisToLocalDate(nowEpochMillis: Long, tz: TimeZone): LocalDate {
        return Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(tz).date
    }

    private fun computeDelayUntilNextMidnight(nowEpochMillis: Long, tz: TimeZone): Long {
        val currentDateTime = Instant.fromEpochMilliseconds(nowEpochMillis).toLocalDateTime(tz)
        val tomorrow = currentDateTime.date.plus(1, DateTimeUnit.DAY)
        val tomorrowMidnight = LocalDateTime(tomorrow, LocalTime(0, 0, 0, 0))
        val nextMidnightEpoch = tomorrowMidnight.toInstant(tz).toEpochMilliseconds()
        return (nextMidnightEpoch - nowEpochMillis + 20L).coerceAtLeast(50L)
    }
}
