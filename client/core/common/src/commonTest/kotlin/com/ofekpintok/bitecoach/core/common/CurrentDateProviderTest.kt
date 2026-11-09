package com.ofekpintok.bitecoach.core.common

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentDateProviderTest {

    private class MutableClockProvider(var millis: Long) : ClockProvider {
        override fun nowEpochMillis(): Long = millis
    }

    private class MutableTimeZoneProvider(var tz: TimeZone) : TimeZoneProvider {
        override fun currentTimeZone(): TimeZone = tz
    }

    // 2026-11-08 23:59:50 UTC = 1794182390000L
    private val epochNov8_235950 = 1794182390000L

    @Test
    fun currentDateReturnsCurrentLocalDate() {
        val clock = MutableClockProvider(epochNov8_235950)
        val tz = MutableTimeZoneProvider(TimeZone.UTC)
        val provider = DefaultCurrentDateProvider(clock, tz)

        assertEquals(LocalDate(2026, 11, 8), provider.currentDate())
    }

    @Test
    fun observeCurrentDateEmitsInitialDateAndRolloverAtMidnight() = runTest {
        val clock = MutableClockProvider(epochNov8_235950)
        val tz = MutableTimeZoneProvider(TimeZone.UTC)
        val provider = DefaultCurrentDateProvider(clock, tz)

        provider.observeCurrentDate().test {
            assertEquals(LocalDate(2026, 11, 8), awaitItem())

            clock.millis += 15_000L
            advanceTimeBy(15_000L)

            assertEquals(LocalDate(2026, 11, 9), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeCurrentDateDeduplicatesTicksWithinSameDay() = runTest {
        val clock = MutableClockProvider(1794140000000L)
        val tz = MutableTimeZoneProvider(TimeZone.UTC)
        val provider = DefaultCurrentDateProvider(clock, tz)

        provider.observeCurrentDate().test {
            assertEquals(LocalDate(2026, 11, 8), awaitItem())

            clock.millis += 60_000L
            advanceTimeBy(60_000L)

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeCurrentDateEmitsNewDateWhenTimeZoneCrossesDateBoundary() = runTest {
        val clock = MutableClockProvider(epochNov8_235950)
        val tz = MutableTimeZoneProvider(TimeZone.UTC)
        val provider = DefaultCurrentDateProvider(clock, tz)

        provider.observeCurrentDate().test {
            assertEquals(LocalDate(2026, 11, 8), awaitItem())

            tz.tz = TimeZone.of("Asia/Jerusalem")
            clock.millis += 1_000L
            advanceTimeBy(1_000L)

            assertEquals(LocalDate(2026, 11, 9), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
