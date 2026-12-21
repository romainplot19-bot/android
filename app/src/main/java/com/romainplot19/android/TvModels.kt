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
    val all = listOf(
        TvChannel("TF1.fr", "TF1"),
        TvChannel("France2.fr", "France 2"),
        TvChannel("France3.fr", "France 3"),
        TvChannel("France4.fr", "France 4"),
        TvChannel("France5.fr", "France 5"),
        TvChannel("M6.fr", "M6"),
        TvChannel("Arte.fr", "Arte"),
        TvChannel("LCP-AN-PS.fr", "LCP Public Sénat"),
        TvChannel("W9.fr", "W9"),
        TvChannel("TMC.fr", "TMC"),
        TvChannel("NT1.fr", "TFX"),
        TvChannel("Gulli.fr", "Gulli"),
        TvChannel("BFMTV.fr", "BFM TV"),
        TvChannel("CNews.fr", "CNews"),
        TvChannel("LCI.fr", "LCI"),
        TvChannel("FranceInfo.fr", "franceinfo"),
        TvChannel("CStar.fr", "CStar"),
        TvChannel("T18.fr", "T18"),
        TvChannel("NOVO19.fr", "Novo19"),
        TvChannel("TF1SeriesFilms.fr", "TF1 Séries Films"),
        TvChannel("L'Equipe.fr", "L'Équipe"),
        TvChannel("6ter.fr", "6ter"),
        TvChannel("Numero23.fr", "RMC Story"),
        TvChannel("RMCDecouverte.fr", "RMC Découverte"),
        TvChannel("Cherie25.fr", "RMC Life"),
        TvChannel("ParisPremiere.fr", "Paris Première")
    )
}
