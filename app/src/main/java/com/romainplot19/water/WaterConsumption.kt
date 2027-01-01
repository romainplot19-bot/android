package com.romainplot19.water

data class WaterConsumption(
    val value: Double,
    val unit: String,
    val timestamp: Long
) {
    companion object {
        private const val DEFAULT_UNIT = "m³"

        fun from(value: Double, unit: String?, timestamp: Long): WaterConsumption? {
            if (!value.isFinite() || value < 0) return null
            val normalizedUnit = unit?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_UNIT
            return WaterConsumption(value, normalizedUnit, timestamp)
        }
    }
}
