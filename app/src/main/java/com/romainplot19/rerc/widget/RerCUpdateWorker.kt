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
            val selection = RerCScheduleRepository(applicationContext).fetchSelection()
            val departure = selection.departure
            if (departure == null) {
                WidgetUpdater.showMessage(
                    applicationContext,
                    applicationContext.getString(R.string.no_departure),
                    selection.station
                )
            } else {
                WidgetUpdater.showDeparture(
                    applicationContext,
                    selection.station,
                    departure
                )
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
