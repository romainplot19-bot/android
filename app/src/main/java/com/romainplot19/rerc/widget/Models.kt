package com.romainplot19.rerc.widget

data class Departure(
    val timeEpochMillis: Long,
    val destination: String
)

data class ScheduleSelection(
    val station: String,
    val departure: Departure?
)

data class WidgetSelections(
    val rerC: ScheduleSelection,
    val lineL: ScheduleSelection
)
