package com.ofekpintok.bitecoach.core.testing

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.DispatcherProvider
import com.ofekpintok.bitecoach.core.common.IdGenerator
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.datetime.TimeZone

public class FakeClockProvider(
    public var currentMillis: Long = 1_762_171_200_000L
) : ClockProvider {
    override fun nowEpochMillis(): Long = currentMillis
}

public class FakeTimeZoneProvider(
    public var timeZone: TimeZone = TimeZone.UTC
) : TimeZoneProvider {
    override fun currentTimeZone(): TimeZone = timeZone
}

public class FakeIdGenerator(
    private val prefix: String = "test-id"
) : IdGenerator {
    private var counter: Int = 0
    override fun newId(): String {
        counter += 1
        return "$prefix-$counter"
    }
}

public class TestDispatcherProvider(
    public val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : DispatcherProvider {
    override val main: CoroutineDispatcher get() = testDispatcher
    override val io: CoroutineDispatcher get() = testDispatcher
    override val default: CoroutineDispatcher get() = testDispatcher
}
