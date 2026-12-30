package com.radioleonida.app.data

enum class ClockMode {
    RANDOM_SESSION,
    WORLD_CLOCK_24H
}

sealed class RadioError(val code: String, val message: String, val actionLabel: String? = null) {
    data object SpotifyNotInstalled : RadioError(
        code = "SEM APP",
        message = "Spotify não está instalado neste celular. Instale o Spotify ou use o atalho do YouTube Music.",
        actionLabel = "INSTALAR"
    )
    data object PremiumRequired : RadioError(
        code = "PREMIUM",
        message = "A reprodução via API do Spotify exige conta Premium. Você pode abrir a música no YouTube Music.",
        actionLabel = "YT MUSIC"
    )
    data object NoInternet : RadioError(
        code = "SEM REDE",
        message = "Sem conexão com a internet. Confira o Wi-Fi ou dados móveis.",
        actionLabel = "TENTAR"
    )
    data object SessionExpired : RadioError(
        code = "SESSÃO",
        message = "Seu login do Spotify venceu. Entre novamente nos ajustes.",
        actionLabel = "ENTRAR"
    )
    data object NoActiveDevice : RadioError(
        code = "APARELHO",
        message = "Abra o Spotify uma vez para ativar este aparelho e toque em tentar.",
        actionLabel = "ABRIR SPOTIFY"
    )
    data object MissingClientId : RadioError(
        code = "AJUSTE",
        message = "Informe seu Client ID do Spotify nos ajustes para ligar o áudio.",
        actionLabel = "AJUSTES"
    )
    data class Generic(val detail: String) : RadioError(
        code = "ERRO",
        message = detail,
        actionLabel = "TENTAR"
    )
}

data class RadioTrack(
    val number: Int,
    val title: String,
    val artist: String,
    val spotifyUri: String,
    val durationSec: Int
)

data class RadioStation(
    val id: String,
    val name: String,
    val frequencyMhz: Float,
    val frequency: String,
    val genre: String,
    val playlistUrl: String,
    val accentPrimary: String,
    val accentSecondary: String,
    val tracks: List<RadioTrack>
)

data class BroadcastSlot(
    val stationId: String,
    val orderIndex: Int,
    val track: RadioTrack,
    val startOffsetSec: Int,
    val remainingSec: Int,
    val upcomingTracks: List<RadioTrack>
)

data class SpotifySessionState(
    val clientId: String = "",
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val displayName: String? = null,
    val product: String? = null,
    val activeDeviceName: String? = null,
    val sessionExpired: Boolean = false
)

data class DeckUiState(
    val stations: List<RadioStation> = emptyList(),
    val currentStationIndex: Int = 0,
    val isPoweredOn: Boolean = false,
    val isTuning: Boolean = false,
    val currentTrack: RadioTrack? = null,
    val positionSec: Int = 0,
    val durationSec: Int = 210,
    val volumePercent: Int = 78,
    val staticEnabled: Boolean = true,
    val clockMode: ClockMode = ClockMode.RANDOM_SESSION,
    val spotify: SpotifySessionState = SpotifySessionState(),
    val activeError: RadioError? = null,
    val statusLine: String = "DESLIGADO"
)
