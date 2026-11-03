package com.ofekpintok.bitecoach.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

public fun interface MealSyncExecutor {
    public suspend fun syncMeal(clientId: String): Result<Unit>
}

public class MealSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val clientId = inputData.getString(KEY_CLIENT_ID)?.takeIf { it.isNotBlank() }
            ?: return Result.failure()
        val executor = executorProvider?.invoke() ?: return Result.success()
        return executor.syncMeal(clientId).fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }

    public companion object {
        public const val KEY_CLIENT_ID: String = "client_id"
        public var executorProvider: (() -> MealSyncExecutor)? = null
    }
}

public class WorkManagerSyncScheduler(
    private val context: Context
) : SyncScheduler {

    override fun enqueueMealSync(clientId: String) {
        if (clientId.isBlank()) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<MealSyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(MealSyncWorker.KEY_CLIENT_ID to clientId))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10L, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            SyncScheduler.uniqueWorkName(clientId),
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
