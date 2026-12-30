package com.radioleonida.app

import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.data.RadioTrack
import com.radioleonida.app.radio.RadioBroadcastClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBroadcastClockTest {
    private val sampleStation = RadioStation(
        id = "flash_fm",
        name = "Flash FM",
        frequencyMhz = 101.5f,
        frequency = "101.5 FM",
        genre = "Pop",
        playlistUrl = "https://open.spotify.com/playlist/test",
        accentPrimary = "#FF4B3E",
        accentSecondary = "#FFD166",
        tracks = (1..10).map { i ->
            RadioTrack(i, "Musica $i", "Artista $i", "spotify:track:abc$i", 200)
        }
    )

    @Test
    fun tuneRandomMomentStartsAlreadyInsideTrack() {
        val clock = RadioBroadcastClock(clockSourceMs = { 10_000L }, initialSeed = 42L)
        val slot = clock.tuneRandomMoment(sampleStation)
        assertNotNull(slot)
        assertTrue(slot!!.startOffsetSec >= 10)
        assertTrue(slot.startOffsetSec < slot.track.durationSec)
    }

    @Test
    fun advanceToNextTrackChangesTrackOrWraps() {
        var now = 1_000L
        val clock = RadioBroadcastClock(clockSourceMs = { now }, initialSeed = 7L)
        val first = clock.getCurrentSlot(sampleStation)!!
        val next = clock.advanceToNextTrack(sampleStation)!!
        assertEquals((first.orderIndex + 1) % sampleStation.tracks.size, next.orderIndex)
    }
}
