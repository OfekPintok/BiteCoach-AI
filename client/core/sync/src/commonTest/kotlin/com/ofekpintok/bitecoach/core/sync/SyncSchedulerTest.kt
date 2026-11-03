package com.ofekpintok.bitecoach.core.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncSchedulerTest {

    @Test
    fun `scheduler enqueues unique work per clientId and deduplicates repeated requests`() {
        val scheduler = RecordingSyncScheduler()

        scheduler.enqueueMealSync("client-uuid-1")
        scheduler.enqueueMealSync("client-uuid-1")
        scheduler.enqueueMealSync("client-uuid-2")

        assertEquals(setOf("client-uuid-1", "client-uuid-2"), scheduler.enqueuedClientIds)
        assertTrue(scheduler.enqueuedWorkNames.contains("meal_sync_client-uuid-1"))
        assertTrue(scheduler.enqueuedWorkNames.contains("meal_sync_client-uuid-2"))
    }
}
