package com.romainplot19.rerc.widget

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class RerCUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            val departure = RerCScheduleRepository(applicationContext).fetchNextDeparture()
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
                applicationContext.getString(R.string.error_data)
            )
            Result.success()
        }
    }
}
