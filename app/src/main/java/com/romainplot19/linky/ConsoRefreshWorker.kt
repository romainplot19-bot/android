package com.romainplot19.linky

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ConsoRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val stateStore = WidgetStateStore(applicationContext)
        if (ConsoCredentialStore(applicationContext).load() == null) {
            stateStore.setConfigured(false)
            LinkyWidgetProvider.updateAll(applicationContext)
            return Result.success()
        }
        return try {
            val reading = ConsoRepository(applicationContext).fetchLatestReading()
            stateStore.saveReading(reading)
            LinkyWidgetProvider.updateAll(applicationContext)
            Result.success()
        } catch (error: Exception) {
            stateStore.saveError()
            LinkyWidgetProvider.updateAll(applicationContext)
            Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "linky_daily_refresh"
        private const val NOW_WORK_NAME = "linky_now_refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ConsoRefreshWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMillis(), TimeUnit.MILLISECONDS)
                .setConstraints(networkConstraints())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun refreshNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ConsoRefreshWorker>()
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

        private fun initialDelayMillis(): Long {
            val zone = ZoneId.of("Europe/Paris")
            val now = ZonedDateTime.now(zone)
            var next = now.withHour(9).withMinute(0).withSecond(0).withNano(0)
            if (!next.isAfter(now)) {
                next = next.plusDays(1)
            }
            return Duration.between(now, next).toMillis()
        }
    }
}
