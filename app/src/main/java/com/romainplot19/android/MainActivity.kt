package com.romainplot19.android

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_CANCELED, result)
        }

        val cityInput = findViewById<EditText>(R.id.city_input)
        cityInput.setText(WeatherPreferences.getCity(this))
        val saveButton = findViewById<Button>(R.id.save_button)
        saveButton.setOnClickListener {
            val city = cityInput.text.toString().trim()
            if (city.isEmpty()) {
                cityInput.error = getString(R.string.city_required)
                return@setOnClickListener
            }
            WeatherPreferences.setCity(this, city)
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, result)
                WidgetUpdater.showLoading(this, intArrayOf(appWidgetId))
                WeatherAppWidgetProvider.enqueueUpdate(this)
                finish()
            }
        }
    }
}
