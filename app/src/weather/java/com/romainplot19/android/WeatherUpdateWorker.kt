package com.romainplot19.android

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WeatherUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            val city = WeatherPreferences.getCity(applicationContext)
            val weather = WeatherRepository().fetchWeather(city)
            val nextEvent = CalendarEventRepository().findNextEvent(applicationContext)
            WidgetUpdater.showWeather(applicationContext, weather, nextEvent)
            Result.success()
        } catch (exception: Exception) {
            WidgetUpdater.showError(applicationContext)
            Result.retry()
        }
    }
}
