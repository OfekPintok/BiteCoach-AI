package com.ofekpintok.bitecoach.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ModuleBoundaryValidatorTest {

    @Test
    fun `allows same-feature internal layer dependencies and cross-feature api dependencies`() {
        val graph = mapOf(
            ":feature:feed:presentation" to listOf(":feature:feed:domain", ":feature:profile:api", ":core:common"),
            ":feature:feed:data" to listOf(":feature:feed:domain", ":core:network", ":core:database"),
            ":feature:suggestions:domain" to listOf(":feature:suggestions:api", ":feature:feed:api")
        )

        val violations = ModuleBoundaryValidator.validate(graph)
        assertTrue(violations.isEmpty())
    }

    @Test
    fun `rejects cross-feature dependency on non-api module`() {
        val graph = mapOf(
            ":feature:feed:data" to listOf(":feature:profile:data"),
            ":feature:suggestions:domain" to listOf(":feature:feed:domain")
        )

        val violations = ModuleBoundaryValidator.validate(graph)
        assertEquals(2, violations.size)
        assertTrue(violations[0].contains(":feature:feed:data -> :feature:profile:data"))
        assertTrue(violations[1].contains(":feature:suggestions:domain -> :feature:feed:domain"))
    }

    @Test
    fun `rejects domain depending on data presentation or ui`() {
        val graph = mapOf(
            ":feature:feed:domain" to listOf(":feature:feed:data"),
            ":feature:auth:domain" to listOf(":feature:auth:presentation"),
            ":feature:profile:domain" to listOf(":core:ui")
        )

        val violations = ModuleBoundaryValidator.validate(graph)
        assertEquals(3, violations.size)
        assertTrue(violations[0].contains("domain must not depend on data, presentation, or ui"))
        assertTrue(violations[1].contains("domain must not depend on data, presentation, or ui"))
        assertTrue(violations[2].contains("domain must not depend on data, presentation, or ui"))
    }

    @Test
    fun `rejects ui depending on data`() {
        val graph = mapOf(
            ":feature:feed:ui" to listOf(":feature:feed:data")
        )

        val violations = ModuleBoundaryValidator.validate(graph)
        assertEquals(1, violations.size)
        assertTrue(violations[0].contains("ui must not depend on data"))
    }
}
