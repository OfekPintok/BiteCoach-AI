package com.ofekpintok.bitecoach.core.datastore.di

import com.ofekpintok.bitecoach.core.datastore.IosKeychainSecureStorage
import com.ofekpintok.bitecoach.core.datastore.SecureStorage
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.scope.Scope
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal actual fun Scope.resolveDataStoreFilePath(): String? {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    val basePath = documentDirectory?.path ?: return null
    return "$basePath/bitecoach_prefs.preferences_pb"
}

internal actual fun Scope.resolveSecureStorage(): SecureStorage =
    IosKeychainSecureStorage()
