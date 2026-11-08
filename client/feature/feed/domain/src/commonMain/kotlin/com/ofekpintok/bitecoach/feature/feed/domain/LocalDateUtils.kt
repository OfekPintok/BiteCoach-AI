package com.ofekpintok.bitecoach.feature.feed.domain

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
public object LocalDateUtils {
    public fun epochMillisToLocalDate(epochMillis: Long, timeZone: TimeZone): LocalDate {
        return Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(timeZone)
            .date
    }

    public fun epochMillisToLocalTime(epochMillis: Long, timeZone: TimeZone): LocalTime {
        return Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(timeZone)
            .time
    }

    public fun epochMillisToLocalHour(epochMillis: Long, timeZone: TimeZone): Int {
        return Instant.fromEpochMilliseconds(epochMillis)
            .toLocalDateTime(timeZone)
            .hour
    }

    public fun currentLocalDate(
        clockProvider: ClockProvider,
        timeZoneProvider: TimeZoneProvider
    ): LocalDate {
        return epochMillisToLocalDate(
            epochMillis = clockProvider.nowEpochMillis(),
            timeZone = timeZoneProvider.currentTimeZone()
        )
    }
}
