package com.romainplot19.linky

import java.util.Locale

object PowerFormatter {
    fun formatWatts(watts: Double): String {
        return if (watts >= 1000) {
            String.format(Locale.FRANCE, "%.2f kW", watts / 1000.0)
        } else {
            String.format(Locale.FRANCE, "%.0f W", watts)
        }
    }
}
