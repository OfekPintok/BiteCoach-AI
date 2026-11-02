package com.bitecoach.sdk.internal.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sha256CacheKeyGeneratorTest {

    @Test
    fun generateKeyIsDeterministicForSamePrompt() {
        val generator = Sha256CacheKeyGenerator(version = 1)

        val key1 = generator.generateKey("i ate 200g rice")
        val key2 = generator.generateKey("i ate 200g rice")

        assertEquals(key1, key2)
    }

    @Test
    fun generateKeyProduces64CharHexSha256() {
        val generator = Sha256CacheKeyGenerator(version = 1)

        val key = generator.generateKey("i ate 200g rice")

        assertEquals(64, key.length)
        assertTrue(key.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun generateKeyProducesDifferentKeysForDifferentPrompts() {
        val generator = Sha256CacheKeyGenerator(version = 1)

        val key1 = generator.generateKey("i ate 200g rice")
        val key2 = generator.generateKey("i ate 300g rice")

        assertNotEquals(key1, key2)
    }

    @Test
    fun generateKeyProducesDifferentKeysWhenVersionChanges() {
        val generatorV1 = Sha256CacheKeyGenerator(version = 1)
        val generatorV2 = Sha256CacheKeyGenerator(version = 2)

        val keyV1 = generatorV1.generateKey("i ate 200g rice")
        val keyV2 = generatorV2.generateKey("i ate 200g rice")

        assertNotEquals(keyV1, keyV2)
    }
}
