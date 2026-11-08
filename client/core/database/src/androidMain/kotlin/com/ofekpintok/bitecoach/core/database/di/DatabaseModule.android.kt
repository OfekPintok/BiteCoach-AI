package com.ofekpintok.bitecoach.core.database.di

import android.content.Context
import org.koin.core.scope.Scope

internal actual fun Scope.resolveDatabasePath(): String {
    val context = getOrNull<Context>() ?: return ":memory:"
    val dbFile = context.getDatabasePath("bitecoach_meals.db")
    dbFile.parentFile?.mkdirs()
    return dbFile.absolutePath
}
