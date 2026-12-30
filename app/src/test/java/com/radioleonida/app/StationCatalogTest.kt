package com.radioleonida.app

import com.radioleonida.app.data.StationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StationCatalogTest {
    @Test
    fun catalogHas22StationsExcludesExtrasAndValidFrequencies() {
        val file = File("src/main/assets/stations.json")
        assertTrue("stations.json ausente: ${file.absolutePath}", file.exists())
        val stations = StationRepository.parseStationsJson(file.readText(Charsets.UTF_8))

        assertEquals(22, stations.size)
        assertFalse(stations.any { it.name.equals("In-Game Extras", ignoreCase = true) })
        assertEquals(841, stations.sumOf { it.tracks.size })
        stations.forEach { st ->
            assertTrue("Frequência fora do FM: ${st.frequencyMhz}", st.frequencyMhz in 88.0f..108.0f)
            assertTrue("Playlist Spotify ausente em ${st.name}", st.playlistUrl.startsWith("https://open.spotify.com/playlist/"))
        }
    }
}
