package com.ofekpintok.bitecoach.core.database.di

import com.ofekpintok.bitecoach.core.database.MealDao
import com.ofekpintok.bitecoach.core.database.SqliteMealDao
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module

internal expect fun Scope.resolveDatabasePath(): String

public val databaseModule: Module = module {
    single<MealDao> {
        SqliteMealDao(dbPath = resolveDatabasePath())
    }
}
