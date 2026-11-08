package com.ofekpintok.bitecoach.core.sync

public fun interface MealSyncExecutor {
    public suspend fun syncMeal(clientId: String): Result<Unit>
}

public interface SyncScheduler {
    public fun enqueueMealSync(clientId: String)

    public companion object {
        public fun uniqueWorkName(clientId: String): String = "meal_sync_$clientId"
    }
}

public class RecordingSyncScheduler : SyncScheduler {
    private val _enqueuedWorkNames = linkedSetOf<String>()
    public val enqueuedWorkNames: Set<String> get() = _enqueuedWorkNames

    private val _enqueuedClientIds = linkedSetOf<String>()
    public val enqueuedClientIds: Set<String> get() = _enqueuedClientIds

    override fun enqueueMealSync(clientId: String) {
        if (clientId.isBlank()) return
        _enqueuedClientIds.add(clientId)
        _enqueuedWorkNames.add(SyncScheduler.uniqueWorkName(clientId))
    }
}
