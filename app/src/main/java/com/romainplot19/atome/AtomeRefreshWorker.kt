package com.romainplot19.atome

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class AtomeRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val stateStore = WidgetStateStore(applicationContext)
        if (CredentialStore(applicationContext).load() == null) {
            stateStore.setConfigured(false)
            PowerWidgetProvider.updateAll(applicationContext)
            return Result.success()
        }
        return try {
            val reading = AtomeRepository(applicationContext).fetchLiveReading()
            stateStore.saveReading(reading)
            PowerWidgetProvider.updateAll(applicationContext)
            Result.success()
        } catch (error: Exception) {
            stateStore.saveError()
            PowerWidgetProvider.updateAll(applicationContext)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "atome_periodic_refresh"
        private const val NOW_WORK_NAME = "atome_now_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AtomeRefreshWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<AtomeRefreshWorker>()
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        private fun networkConstraints(): Constraints {
            return Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        }
    }
}
