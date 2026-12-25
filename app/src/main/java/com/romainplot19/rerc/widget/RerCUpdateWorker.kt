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
            val selections = RerCScheduleRepository(applicationContext).fetchSelections()
            WidgetUpdater.showSelections(applicationContext, selections)
            Result.success()
        } catch (exception: Exception) {
            WidgetUpdater.showError(applicationContext)
            Result.success()
        }
    }
}
