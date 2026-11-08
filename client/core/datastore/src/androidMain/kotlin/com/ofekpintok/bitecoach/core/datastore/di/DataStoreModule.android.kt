package com.ofekpintok.bitecoach.core.datastore.di

import android.content.Context
import com.ofekpintok.bitecoach.core.datastore.AndroidKeystoreCipherEngine
import com.ofekpintok.bitecoach.core.datastore.DataStorePreferencesStore
import com.ofekpintok.bitecoach.core.datastore.EncryptedPreferencesSecureStorage
import com.ofekpintok.bitecoach.core.datastore.InMemoryPreferencesStore
import com.ofekpintok.bitecoach.core.datastore.PlatformTestCipherEngine
import com.ofekpintok.bitecoach.core.datastore.SecureStorage
import org.koin.core.scope.Scope

internal actual fun Scope.resolveDataStoreFilePath(): String? {
    val context = getOrNull<Context>() ?: return null
    val file = context.filesDir.resolve("datastore/bitecoach_prefs.preferences_pb")
    file.parentFile?.mkdirs()
    return file.absolutePath
}

internal actual fun Scope.resolveSecureStorage(): SecureStorage {
    val context = getOrNull<Context>()
    return if (context != null) {
        val secureFile = context.filesDir.resolve("datastore/bitecoach_secure_prefs.preferences_pb")
        secureFile.parentFile?.mkdirs()
        EncryptedPreferencesSecureStorage(
            backingStore = DataStorePreferencesStore.create(filePath = secureFile.absolutePath),
            cipherEngine = AndroidKeystoreCipherEngine()
        )
    } else {
        EncryptedPreferencesSecureStorage(
            backingStore = InMemoryPreferencesStore(),
            cipherEngine = PlatformTestCipherEngine.createAesGcmEngine()
        )
    }
}
