package com.radioleonida.app.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.radioleonida.app.data.ClockMode
import com.radioleonida.app.data.DeckUiState
import com.radioleonida.app.data.RadioError
import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.data.RadioTrack
import com.radioleonida.app.data.StationRepository
import com.radioleonida.app.radio.RadioBroadcastClock
import com.radioleonida.app.radio.RadioStaticAudioEngine
import com.radioleonida.app.service.RadioPlaybackService
import com.radioleonida.app.spotify.SpotifyManager
import com.radioleonida.app.spotify.SpotifyPlayResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RadioDeckViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("radio_leonida_ui", Context.MODE_PRIVATE)
    private val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val clock = RadioBroadcastClock()
    private val staticEngine = RadioStaticAudioEngine()
    val spotify = SpotifyManager(app)

    private val _state = MutableStateFlow(DeckUiState())
    val state: StateFlow<DeckUiState> = _state.asStateFlow()

    private var tuneJob: Job? = null
    private var tickJob: Job? = null
    private var volumeJob: Job? = null

    init {
        val stations = StationRepository.loadStations(app)
        val savedIndex = prefs.getInt("station_idx", 14).coerceIn(0, (stations.size - 1).coerceAtLeast(0))
        val savedVol = prefs.getInt("volume_pct", 78).coerceIn(0, 100)
        val savedStatic = prefs.getBoolean("static_on", true)
        val savedMode = if (prefs.getString("clock_mode", "") == ClockMode.WORLD_CLOCK_24H.name) {
            ClockMode.WORLD_CLOCK_24H
        } else {
            ClockMode.RANDOM_SESSION
        }
        clock.mode = savedMode

        val initialSt = stations.getOrNull(savedIndex)
        val initialSlot = initialSt?.let { clock.getCurrentSlot(it) }

        _state.value = DeckUiState(
            stations = stations,
            currentStationIndex = savedIndex,
            isPoweredOn = false,
            currentTrack = initialSlot?.track,
            positionSec = initialSlot?.startOffsetSec ?: 0,
            durationSec = initialSlot?.track?.durationSec ?: 210,
            volumePercent = savedVol,
            staticEnabled = savedStatic,
            clockMode = savedMode,
            spotify = spotify.session.value,
            statusLine = "DESLIGADO"
        )

        viewModelScope.launch {
            spotify.session.collect { sess ->
                _state.update { it.copy(spotify = sess) }
            }
        }
    }

    fun currentStation(): RadioStation? = _state.value.stations.getOrNull(_state.value.currentStationIndex)

    fun onStationSettled(index: Int) {
        val s = _state.value
        if (index !in s.stations.indices || index == s.currentStationIndex) return
        prefs.edit().putInt("station_idx", index).apply()
        val st = s.stations[index]
        val slot = clock.tuneRandomMoment(st)
        _state.update {
            it.copy(
                currentStationIndex = index,
                currentTrack = slot?.track,
                positionSec = slot?.startOffsetSec ?: 0,
                durationSec = slot?.track?.durationSec ?: 210,
                activeError = null,
                statusLine = if (it.isPoweredOn) "SINTONIZANDO" else "PRONTA"
            )
        }
        if (s.isPoweredOn) {
            tuneCurrentStation(playStatic = true, randomize = false)
        }
    }

    fun togglePower() {
        val s = _state.value
        if (!s.isPoweredOn) {
            _state.update { it.copy(isPoweredOn = true, activeError = null, statusLine = "SINTONIZANDO") }
            tuneCurrentStation(playStatic = true, randomize = true)
        } else {
            tuneJob?.cancel()
            tickJob?.cancel()
            _state.update { it.copy(isPoweredOn = false, isTuning = false, statusLine = "DESLIGADO") }
            viewModelScope.launch { spotify.pause() }
            RadioPlaybackService.stop(getApplication())
        }
    }

    fun skipTrack() {
        val st = currentStation() ?: return
        val slot = clock.advanceToNextTrack(st) ?: return
        _state.update {
            it.copy(
                currentTrack = slot.track,
                positionSec = slot.startOffsetSec,
                durationSec = slot.track.durationSec,
                activeError = null
            )
        }
        if (_state.value.isPoweredOn) {
            tuneCurrentStation(playStatic = false, randomize = false)
        }
    }

    fun retryPlayback() {
        _state.update { it.copy(isPoweredOn = true, activeError = null, statusLine = "SINTONIZANDO") }
        tuneCurrentStation(playStatic = true, randomize = true)
    }

    private fun tuneCurrentStation(playStatic: Boolean, randomize: Boolean) {
        tuneJob?.cancel()
        tickJob?.cancel()
        val st = currentStation() ?: return

        tuneJob = viewModelScope.launch {
            _state.update { it.copy(isTuning = true, statusLine = "SINTONIZANDO", activeError = null) }
            if (playStatic && _state.value.staticEnabled) {
                val vol = (_state.value.volumePercent / 100f) * 0.28f
                staticEngine.playTuningBurst(durationMs = 280, volume = vol)
            } else {
                delay(180)
            }

            val slot = (if (randomize) clock.tuneRandomMoment(st) else clock.getCurrentSlot(st))
                ?: return@launch
            _state.update {
                it.copy(
                    currentTrack = slot.track,
                    positionSec = slot.startOffsetSec,
                    durationSec = slot.track.durationSec,
                    statusLine = "CONECTANDO"
                )
            }

            // Monta fila com URIs diretas do Gist (+ busca apenas para faixas sem URI)
            val candidates = listOf(slot.track) + slot.upcomingTracks
            val uris = candidates.mapNotNull { track ->
                track.spotifyUri.takeIf { it.startsWith("spotify:track:") }
                    ?: spotify.searchTrackUri(track.title, track.artist)
            }

            when (val res = spotify.playUris(uris, slot.startOffsetSec * 1000L)) {
                is SpotifyPlayResult.Success -> {
                    _state.update {
                        it.copy(
                            isTuning = false,
                            activeError = null,
                            statusLine = "NO AR · ${res.deviceName.uppercase()}"
                        )
                    }
                    RadioPlaybackService.update(
                        getApplication(),
                        "${st.frequency} · ${st.name}",
                        slot.track.title,
                        slot.track.artist
                    )
                    startProgressTicker()
                }
                is SpotifyPlayResult.Failure -> {
                    _state.update {
                        it.copy(
                            isTuning = false,
                            activeError = res.error,
                            statusLine = res.error.code
                        )
                    }
                }
            }
        }
    }

    private fun startProgressTicker() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (_state.value.isPoweredOn && _state.value.activeError == null) {
                delay(1000)
                val s = _state.value
                val nextPos = s.positionSec + 1
                if (nextPos >= s.durationSec) {
                    skipTrack()
                    break
                } else {
                    _state.update { it.copy(positionSec = nextPos) }
                }
            }
        }
    }

    fun setVolumePercent(percent: Int) {
        val safe = percent.coerceIn(0, 100)
        prefs.edit().putInt("volume_pct", safe).apply()
        _state.update { it.copy(volumePercent = safe) }

        // Ajusta volume local STREAM_MUSIC
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((safe / 100f) * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Throwable) {
        }

        // Atualiza Spotify Connect com pequeno debounce
        if (_state.value.isPoweredOn && _state.value.spotify.isConnected) {
            volumeJob?.cancel()
            volumeJob = viewModelScope.launch {
                delay(160)
                spotify.setVolumePercent(safe)
            }
        }
    }

    fun setStaticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("static_on", enabled).apply()
        _state.update { it.copy(staticEnabled = enabled) }
    }

    fun setClockMode(mode: ClockMode) {
        clock.mode = mode
        prefs.edit().putString("clock_mode", mode.name).apply()
        _state.update { it.copy(clockMode = mode) }
        if (_state.value.isPoweredOn) {
            tuneCurrentStation(playStatic = false, randomize = false)
        }
    }

    fun handleAuthCallback(uri: Uri) {
        viewModelScope.launch {
            val err = spotify.handleAuthCallback(uri)
            _state.update {
                it.copy(
                    activeError = err,
                    statusLine = err?.code ?: if (it.isPoweredOn) "SINTONIZANDO" else "PRONTA"
                )
            }
            if (err == null && _state.value.isPoweredOn) {
                tuneCurrentStation(playStatic = false, randomize = false)
            }
        }
    }

    fun youtubeMusicSearchUrl(track: RadioTrack?): String {
        val st = currentStation()
        val query = if (track != null) "${track.artist} ${track.title}" else st?.name ?: "Leonida Radio"
        return "https://music.youtube.com/search?q=${Uri.encode(query)}"
    }

    fun dismissError() {
        _state.update { it.copy(activeError = null) }
    }

    override fun onCleared() {
        tuneJob?.cancel()
        tickJob?.cancel()
        volumeJob?.cancel()
        super.onCleared()
    }
}
