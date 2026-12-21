package com.romainplot19.android

object WeatherCode {
    fun label(code: Int): String = when (code) {
        0 -> "Ciel dégagé"
        1 -> "Plutôt dégagé"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglaçante"
        61 -> "Pluie légère"
        63 -> "Pluie modérée"
        65 -> "Pluie forte"
        66, 67 -> "Pluie verglaçante"
        71 -> "Neige légère"
        73 -> "Neige modérée"
        75 -> "Neige forte"
        77 -> "Grains de neige"
        80, 81, 82 -> "Averses"
        85, 86 -> "Averses de neige"
        95 -> "Orage"
        96, 99 -> "Orage avec grêle"
        else -> "Conditions inconnues"
    }
}
