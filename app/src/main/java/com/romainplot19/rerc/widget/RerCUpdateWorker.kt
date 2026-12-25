package com.romainplot19.rerc.widget

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class RerCUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        val apiKey = ApiKeyStore.get(applicationContext)
        if (apiKey.isBlank()) {
            WidgetUpdater.showMessage(
                applicationContext,
                applicationContext.getString(R.string.error_api_key)
            )
            return Result.success()
        }

        return try {
            val departure = RerCRepository(apiKey).fetchNextDeparture()
            if (departure == null) {
                WidgetUpdater.showMessage(
                    applicationContext,
                    applicationContext.getString(R.string.no_departure)
                )
            } else {
                WidgetUpdater.showDeparture(applicationContext, departure)
            }
            Result.success()
        } catch (exception: Exception) {
            WidgetUpdater.showMessage(
                applicationContext,
                applicationContext.getString(R.string.error_network)
            )
            Result.retry()
        }
    }
}
