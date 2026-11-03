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
}
