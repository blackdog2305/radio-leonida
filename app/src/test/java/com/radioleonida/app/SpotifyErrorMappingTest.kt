package com.radioleonida.app

import com.radioleonida.app.data.RadioError
import com.radioleonida.app.spotify.SpotifyErrorMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyErrorMappingTest {
    @Test
    fun mapsAllPrecheckErrorCases() {
        assertEquals(
            RadioError.NoInternet,
            SpotifyErrorMapper.mapPrecheck(false, true, "cid", true, "premium")
        )
        assertEquals(
            RadioError.MissingClientId,
            SpotifyErrorMapper.mapPrecheck(true, true, "", false, null)
        )
        assertEquals(
            RadioError.SessionExpired,
            SpotifyErrorMapper.mapPrecheck(true, true, "cid", false, null)
        )
        assertEquals(
            RadioError.SpotifyNotInstalled,
            SpotifyErrorMapper.mapPrecheck(true, false, "cid", true, "premium")
        )
        assertEquals(
            RadioError.PremiumRequired,
            SpotifyErrorMapper.mapPrecheck(true, true, "cid", true, "free")
        )
        assertNull(
            SpotifyErrorMapper.mapPrecheck(true, true, "cid", true, "premium")
        )
    }

    @Test
    fun mapsHttpErrorsProperly() {
        assertEquals(RadioError.SessionExpired, SpotifyErrorMapper.mapPlaybackHttp(401))
        assertEquals(RadioError.PremiumRequired, SpotifyErrorMapper.mapPlaybackHttp(403))
        assertEquals(RadioError.NoActiveDevice, SpotifyErrorMapper.mapPlaybackHttp(404))
        assertEquals(RadioError.SessionExpired, SpotifyErrorMapper.mapTokenRefreshHttp(400))
    }
}
