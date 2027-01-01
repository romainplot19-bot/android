package com.romainplot19.water

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WaterConsumptionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WaterContract.ACTION_CONSUMPTION_UPDATED) return
        val doubleValue = intent.getDoubleExtra(
            WaterContract.EXTRA_CONSUMPTION,
            Double.NaN
        )
        val floatValue = intent.getFloatExtra(
            WaterContract.EXTRA_CONSUMPTION,
            Float.NaN
        ).toDouble()
        val value = when {
            doubleValue.isFinite() -> doubleValue
            floatValue.isFinite() -> floatValue
            else -> intent.getStringExtra(WaterContract.EXTRA_CONSUMPTION)?.toDoubleOrNull()
        } ?: return
        val timestamp = intent.getLongExtra(WaterContract.EXTRA_TIMESTAMP, -1L)
            .takeIf { it >= 0 }
            ?: intent.getIntExtra(WaterContract.EXTRA_TIMESTAMP, -1)
                .takeIf { it >= 0 }?.toLong()
            ?: intent.getStringExtra(WaterContract.EXTRA_TIMESTAMP)?.toLongOrNull()
            ?: System.currentTimeMillis()
        val unit = intent.getStringExtra(WaterContract.EXTRA_UNIT)
        val consumption = WaterConsumption.from(value, unit, timestamp) ?: return
        WaterConsumptionStore(context).save(consumption)
        WaterWidgetProvider.updateWidgets(context)
    }
}
