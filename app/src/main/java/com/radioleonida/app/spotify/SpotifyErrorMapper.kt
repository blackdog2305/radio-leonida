package com.radioleonida.app.spotify

import com.radioleonida.app.data.RadioError

/**
 * Converte códigos HTTP e estados locais em erros claros em português.
 * Mantida pura (sem dependências Android) para facilitar testes unitários.
 */
object SpotifyErrorMapper {

    fun mapPrecheck(
        hasInternet: Boolean,
        spotifyInstalled: Boolean,
        clientId: String,
        isConnected: Boolean,
        product: String?
    ): RadioError? {
        if (!hasInternet) return RadioError.NoInternet
        if (clientId.isBlank()) return RadioError.MissingClientId
        if (!isConnected) return RadioError.SessionExpired
        if (!spotifyInstalled) return RadioError.SpotifyNotInstalled
        if (product != null && !product.equals("premium", ignoreCase = true)) {
            return RadioError.PremiumRequired
        }
        return null
    }

    fun mapPlaybackHttp(code: Int): RadioError = when (code) {
        401 -> RadioError.SessionExpired
        403 -> RadioError.PremiumRequired
        404 -> RadioError.NoActiveDevice
        else -> RadioError.Generic("Spotify respondeu com erro $code. Tente novamente.")
    }

    fun mapTokenRefreshHttp(code: Int): RadioError = when (code) {
        400, 401 -> RadioError.SessionExpired
        else -> RadioError.Generic("Não foi possível renovar a sessão ($code).")
    }
}
