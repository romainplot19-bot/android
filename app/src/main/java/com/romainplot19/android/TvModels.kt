package com.romainplot19.android

data class TvChannel(
    val id: String,
    val name: String
)

data class TvProgram(
    val title: String,
    val subtitle: String?,
    val startTime: Long,
    val endTime: Long
)

data class TvChannelSchedule(
    val channelId: String,
    val channelName: String,
    val current: TvProgram?,
    val next: TvProgram?
)

object TvChannels {
    val defaults = listOf(
        TvChannel("TF1.fr", "TF1"),
        TvChannel("France2.fr", "France 2"),
        TvChannel("France3.fr", "France 3"),
        TvChannel("M6.fr", "M6")
    )
}
