package com.romainplot19.rerc.widget

import android.content.Context

class RerCScheduleRepository(
    private val context: Context
) {
    fun fetchSelections(nowEpochMillis: Long = System.currentTimeMillis()): WidgetSelections {
        val json = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        return RerCScheduleParser.parse(json, nowEpochMillis)
    }

    companion object {
        private const val ASSET_NAME = "rer_c_departures.json"
    }
}
