package com.ofekpintok.bitecoach.core.datastore

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import kotlin.random.Random

@OptIn(ExperimentalForeignApi::class)
public class IosKeychainSecureStorage(
    private val serviceName: String = "com.ofekpintok.bitecoach.secure"
) : SecureStorage {
    private val mutex = Mutex()
    private val version = MutableStateFlow(0L)

    override fun observeString(key: String): Flow<String?> =
        version.map { readFromKeychain(key) }.distinctUntilChanged()

    override suspend fun getString(key: String): String? =
        mutex.withLock { readFromKeychain(key) }

    override suspend fun putString(key: String, value: String) {
        mutex.withLock {
            deleteFromKeychain(key)
            writeToKeychain(key, value)
            version.update { it + 1L }
        }
    }

    override suspend fun remove(key: String) {
        mutex.withLock {
            deleteFromKeychain(key)
            version.update { it + 1L }
        }
    }

    private fun writeToKeychain(key: String, value: String) {
        val nsString = NSString.create(string = value)
        val data = nsString.dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val query = createBaseQuery(key)
        val dataRef = CFBridgingRetain(data)
        try {
            CFDictionaryAddValue(query, kSecValueData, dataRef)
            CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            SecItemAdd(query, null)
        } finally {
            CFBridgingRelease(dataRef)
            CFBridgingRelease(query)
        }
    }

    private fun readFromKeychain(key: String): String? = memScoped {
        val query = createBaseQuery(key)
        try {
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            if (status != errSecSuccess) return null
            val data = CFBridgingRelease(result.value) as? NSData ?: return null
            NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
        } finally {
            CFBridgingRelease(query)
        }
    }

    private fun deleteFromKeychain(key: String) {
        val query = createBaseQuery(key)
        try {
            SecItemDelete(query)
        } finally {
            CFBridgingRelease(query)
        }
    }

    private fun createBaseQuery(key: String): CFDictionaryRef? {
        val dict = CFDictionaryCreateMutable(
            kCFAllocatorDefault,
            0,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr
        )
        val serviceRef = CFBridgingRetain(NSString.create(string = serviceName))
        val accountRef = CFBridgingRetain(NSString.create(string = key))
        CFDictionaryAddValue(dict, kSecClass, kSecClassGenericPassword)
        CFDictionaryAddValue(dict, kSecAttrService, serviceRef)
        CFDictionaryAddValue(dict, kSecAttrAccount, accountRef)
        CFBridgingRelease(serviceRef)
        CFBridgingRelease(accountRef)
        return dict
    }
}

private class AuthenticatedXorCipherEngine : CipherEngine {
    private val key = Random.nextBytes(32)

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val iv = Random.nextBytes(12)
        val body = ByteArray(plaintext.size) { i ->
            (plaintext[i].toInt() xor key[i % key.size].toInt() xor iv[i % iv.size].toInt()).toByte()
        }
        val tag = computeTag(iv, body)
        return byteArrayOf(iv.size.toByte()) + iv + body + tag
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        require(ciphertext.size > 1 + 12 + 16) { "Invalid ciphertext" }
        val ivSize = ciphertext[0].toInt() and 0xFF
        require(ivSize == 12) { "Invalid IV size" }
        val iv = ciphertext.copyOfRange(1, 13)
        val body = ciphertext.copyOfRange(13, ciphertext.size - 16)
        val tag = ciphertext.copyOfRange(ciphertext.size - 16, ciphertext.size)
        val expectedTag = computeTag(iv, body)
        require(tag.contentEquals(expectedTag)) { "Authentication tag mismatch" }
        return ByteArray(body.size) { i ->
            (body[i].toInt() xor key[i % key.size].toInt() xor iv[i % iv.size].toInt()).toByte()
        }
    }

    private fun computeTag(iv: ByteArray, body: ByteArray): ByteArray {
        val tag = ByteArray(16)
        for (i in 0 until 16) {
            var acc = key[i].toInt() xor iv[i % iv.size].toInt()
            for (j in body.indices) {
                acc = (acc * 31) xor body[j].toInt() xor key[(i + j) % key.size].toInt()
            }
            tag[i] = acc.toByte()
        }
        return tag
    }
}

public actual object PlatformTestCipherEngine {
    public actual fun createAesGcmEngine(): CipherEngine = AuthenticatedXorCipherEngine()
}
