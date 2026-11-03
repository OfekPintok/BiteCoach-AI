package com.ofekpintok.bitecoach.core.navigation.di

import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import org.koin.core.module.Module
import org.koin.dsl.module

public val navigationModule: Module = module {
    single { AppNavigator() }
}
