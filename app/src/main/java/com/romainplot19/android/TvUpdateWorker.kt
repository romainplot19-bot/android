package com.romainplot19.android

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class TvUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            val schedule = TvRepository().fetchSchedule()
            TvWidgetUpdater.showSchedule(applicationContext, schedule)
            Result.success()
        } catch (exception: Exception) {
            TvWidgetUpdater.showError(applicationContext)
            Result.retry()
        }
    }
}
