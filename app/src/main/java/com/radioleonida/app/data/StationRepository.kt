package com.radioleonida.app.data

import android.content.Context
import com.radioleonida.app.R
import org.json.JSONObject

object StationRepository {

    fun loadStations(context: Context): List<RadioStation> {
        val raw = context.assets.open("stations.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseStationsJson(raw)
    }

    fun parseStationsJson(rawJson: String): List<RadioStation> {
        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("stations")
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val tracksArr = obj.getJSONArray("tracks")
                val tracks = buildList(tracksArr.length()) {
                    for (j in 0 until tracksArr.length()) {
                        val t = tracksArr.getJSONObject(j)
                        add(
                            RadioTrack(
                                number = t.optInt("n", j + 1),
                                title = t.getString("title"),
                                artist = t.getString("artist"),
                                spotifyUri = t.optString("spotifyUri", ""),
                                durationSec = t.optInt("durationSec", 210).coerceAtLeast(30)
                            )
                        )
                    }
                }
                add(
                    RadioStation(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        frequencyMhz = obj.getDouble("frequencyMhz").toFloat(),
                        frequency = obj.getString("frequency"),
                        genre = obj.getString("genre"),
                        playlistUrl = obj.optString("playlistUrl", ""),
                        accentPrimary = obj.optString("accentPrimary", "#FF4B3E"),
                        accentSecondary = obj.optString("accentSecondary", "#F2B84B"),
                        tracks = tracks
                    )
                )
            }
        }
    }

    fun logoResId(stationId: String): Int = when (stationId) {
        "symphony_fm" -> R.drawable.logo_symphony_fm
        "leonida_jazz" -> R.drawable.logo_leonida_jazz
        "worldwide_fm" -> R.drawable.logo_worldwide_fm
        "gloriana_blues" -> R.drawable.logo_gloriana_blues
        "stockyard_fm" -> R.drawable.logo_stockyard_fm
        "back_country" -> R.drawable.logo_back_country
        "vcrr" -> R.drawable.logo_vcrr
        "dirty_south" -> R.drawable.logo_dirty_south
        "afrobank_fm" -> R.drawable.logo_afrobank_fm
        "v_rock" -> R.drawable.logo_v_rock
        "emotion_98_3" -> R.drawable.logo_emotion_98_3
        "vice_city_fm" -> R.drawable.logo_vice_city_fm
        "radio_on_u" -> R.drawable.logo_radio_on_u
        "radio_la_ola" -> R.drawable.logo_radio_la_ola
        "flash_fm" -> R.drawable.logo_flash_fm
        "kaleidoscope_fm" -> R.drawable.logo_kaleidoscope_fm
        "honey_fm" -> R.drawable.logo_honey_fm
        "the_vault" -> R.drawable.logo_the_vault
        "sniper_la_perle" -> R.drawable.logo_sniper_la_perle
        "cocoteo_fm" -> R.drawable.logo_cocoteo_fm
        "the_chamber" -> R.drawable.logo_the_chamber
        "circoloco" -> R.drawable.logo_circoloco
        else -> R.drawable.logo_flash_fm
    }
}
