package com.ofekpintok.bitecoach.core.common.di

import com.ofekpintok.bitecoach.core.common.ClockProvider
import com.ofekpintok.bitecoach.core.common.CurrentDateProvider
import com.ofekpintok.bitecoach.core.common.DefaultCurrentDateProvider
import com.ofekpintok.bitecoach.core.common.DefaultDispatcherProvider
import com.ofekpintok.bitecoach.core.common.DispatcherProvider
import com.ofekpintok.bitecoach.core.common.IdGenerator
import com.ofekpintok.bitecoach.core.common.SystemClockProvider
import com.ofekpintok.bitecoach.core.common.SystemTimeZoneProvider
import com.ofekpintok.bitecoach.core.common.TimeZoneProvider
import com.ofekpintok.bitecoach.core.common.UuidIdGenerator
import org.koin.core.module.Module
import org.koin.dsl.module

public val commonModule: Module = module {
    single<ClockProvider> { SystemClockProvider }
    single<TimeZoneProvider> { SystemTimeZoneProvider }
    single<CurrentDateProvider> { DefaultCurrentDateProvider(get(), get()) }
    single<IdGenerator> { UuidIdGenerator }
    single<DispatcherProvider> { DefaultDispatcherProvider }
}
