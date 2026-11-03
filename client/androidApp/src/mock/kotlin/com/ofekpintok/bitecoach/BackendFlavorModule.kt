package com.ofekpintok.bitecoach

import android.content.Context
import com.ofekpintok.bitecoach.mockbackend.di.mockBackendModule
import org.koin.core.module.Module

public fun createBackendFlavorModule(appContext: Context): Module = mockBackendModule
