package com.romainplot19.android

import org.json.JSONObject

object TvJsonParser {
    fun parseSchedule(
        json: String,
        channels: List<TvChannel>,
        now: Long
    ): List<TvChannelSchedule> {
        val channelsJson = JSONObject(json).getJSONObject("channels")
        return channels.map { channel ->
            val programsJson = channelsJson.optJSONArray(channel.id)
            val programs = mutableListOf<TvProgram>()
            if (programsJson != null) {
                for (index in 0 until programsJson.length()) {
                    val program = programsJson.getJSONObject(index)
                    programs += TvProgram(
                        title = program.getString("t"),
                        subtitle = program.optString("st").takeIf { it.isNotBlank() },
                        startTime = program.getLong("s"),
                        endTime = program.getLong("e")
                    )
                }
            }
            val sortedPrograms = programs.sortedBy { it.startTime }
            val current = sortedPrograms.firstOrNull {
                it.startTime <= now && it.endTime > now
            }
            val next = sortedPrograms.firstOrNull {
                it.startTime >= (current?.endTime ?: now)
            }
            TvChannelSchedule(
                channelId = channel.id,
                channelName = channel.name,
                current = current,
                next = next
            )
        }
    }
}
