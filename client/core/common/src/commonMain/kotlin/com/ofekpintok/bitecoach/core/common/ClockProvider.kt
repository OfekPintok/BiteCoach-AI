package com.ofekpintok.bitecoach.core.common

import kotlinx.datetime.TimeZone
import kotlin.time.ExperimentalTime

public fun interface ClockProvider {
    public fun nowEpochMillis(): Long
}

public fun interface TimeZoneProvider {
    public fun currentTimeZone(): TimeZone
}

@OptIn(ExperimentalTime::class)
internal object SystemClockProvider : ClockProvider {
    override fun nowEpochMillis(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
}

internal object SystemTimeZoneProvider : TimeZoneProvider {
    override fun currentTimeZone(): TimeZone = TimeZone.currentSystemDefault()
}
