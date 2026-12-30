package com.radioleonida.app.radio

import com.radioleonida.app.data.BroadcastSlot
import com.radioleonida.app.data.ClockMode
import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.data.RadioTrack
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.random.Random

/**
 * Mantém a programação contínua das 22 estações: ao sintonizar,
 * a música já entra aleatória e no meio da reprodução.
 */
class RadioBroadcastClock(
    private val clockSourceMs: () -> Long = { System.currentTimeMillis() },
    initialSeed: Long = Random.nextLong()
) {
    @Volatile
    var sessionSeed: Long = initialSeed
        private set

    @Volatile
    var sessionStartMs: Long = clockSourceMs()
        private set

    @Volatile
    var mode: ClockMode = ClockMode.RANDOM_SESSION

    private val shuffledCache = ConcurrentHashMap<String, List<RadioTrack>>()
    private val baseOffsetCache = ConcurrentHashMap<String, Int>()
    private val manualShiftCache = ConcurrentHashMap<String, Long>()

    fun getShuffledPlaylist(station: RadioStation): List<RadioTrack> {
        if (station.tracks.isEmpty()) return emptyList()
        return shuffledCache.getOrPut(station.id) {
            val rng = Random(station.id.hashCode().toLong() xor sessionSeed)
            val list = station.tracks.toMutableList()
            for (i in list.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                val tmp = list[i]
                list[i] = list[j]
                list[j] = tmp
            }
            list
        }
    }

    private fun getBaseOffsetSec(station: RadioStation, totalSec: Int): Int {
        if (totalSec <= 0) return 0
        return baseOffsetCache.getOrPut(station.id) {
            val rng = Random((station.id.hashCode().toLong() * 31L) xor sessionSeed.rotateLeft(11))
            abs(rng.nextInt(totalSec))
        }
    }

    fun getContinuousOffsetSec(station: RadioStation, nowMs: Long = clockSourceMs()): Int {
        val totalSec = station.tracks.sumOf { it.durationSec.coerceAtLeast(30) }.coerceAtLeast(1)
        val shift = manualShiftCache[station.id] ?: 0L
        val raw = when (mode) {
            ClockMode.RANDOM_SESSION -> {
                val base = getBaseOffsetSec(station, totalSec).toLong()
                val elapsed = ((nowMs - sessionStartMs).coerceAtLeast(0L)) / 1000L
                base + elapsed + shift
            }
            ClockMode.WORLD_CLOCK_24H -> {
                val wall = nowMs / 1000L
                val phase = abs(station.id.hashCode().toLong()) % totalSec
                wall + phase + shift
            }
        }
        return (((raw % totalSec) + totalSec) % totalSec).toInt()
    }

    fun getCurrentSlot(station: RadioStation, nowMs: Long = clockSourceMs()): BroadcastSlot? {
        val playlist = getShuffledPlaylist(station)
        if (playlist.isEmpty()) return null
        val offset = getContinuousOffsetSec(station, nowMs)
        var cursor = 0
        for (i in playlist.indices) {
            val track = playlist[i]
            val dur = track.durationSec.coerceAtLeast(30)
            if (offset < cursor + dur || i == playlist.lastIndex) {
                val inside = (offset - cursor).coerceIn(0, dur - 1)
                val remaining = dur - inside
                val chosenIndex = if (remaining < 12 && playlist.size > 1) (i + 1) % playlist.size else i
                val chosenTrack = playlist[chosenIndex]
                val chosenDur = chosenTrack.durationSec.coerceAtLeast(30)
                val chosenOffset = if (chosenIndex != i) 0 else inside
                val upcoming = buildList {
                    for (step in 1..minOf(8, playlist.size - 1)) {
                        add(playlist[(chosenIndex + step) % playlist.size])
                    }
                }
                return BroadcastSlot(
                    stationId = station.id,
                    orderIndex = chosenIndex,
                    track = chosenTrack,
                    startOffsetSec = chosenOffset,
                    remainingSec = (chosenDur - chosenOffset).coerceAtLeast(1),
                    upcomingTracks = upcoming
                )
            }
            cursor += dur
        }
        return null
    }

    /** Sorteia uma nova música já começada (entre 15% e 70% da faixa) para a sensação de ligar a rádio. */
    fun tuneRandomMoment(station: RadioStation, nowMs: Long = clockSourceMs()): BroadcastSlot? {
        val totalSec = station.tracks.sumOf { it.durationSec.coerceAtLeast(30) }.coerceAtLeast(1)
        val jump = Random.nextInt(maxOf(40, totalSec / 6), maxOf(80, (totalSec * 5) / 6))
        val prev = manualShiftCache[station.id] ?: 0L
        manualShiftCache[station.id] = prev + jump
        val slot = getCurrentSlot(station, nowMs) ?: return null
        // Se caiu muito perto do início, avança para dentro da faixa (15%..65%)
        val dur = slot.track.durationSec.coerceAtLeast(30)
        if (slot.startOffsetSec < (dur * 0.12).toInt()) {
            val bump = Random.nextInt((dur * 0.18).toInt(), (dur * 0.65).toInt())
            manualShiftCache[station.id] = (manualShiftCache[station.id] ?: 0L) + bump
            return getCurrentSlot(station, nowMs)
        }
        return slot
    }

    fun advanceToNextTrack(station: RadioStation, nowMs: Long = clockSourceMs()): BroadcastSlot? {
        val slot = getCurrentSlot(station, nowMs) ?: return null
        manualShiftCache[station.id] = (manualShiftCache[station.id] ?: 0L) + slot.remainingSec
        return getCurrentSlot(station, nowMs)
    }
}
