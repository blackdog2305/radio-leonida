package com.radioleonida.app

import com.radioleonida.app.spotify.PkceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PkceUtilsTest {
    @Test
    fun verifierHasValidLengthAndCharset() {
        val v = PkceUtils.generateCodeVerifier(64)
        assertEquals(64, v.length)
        assertTrue(v.all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~" })
    }

    @Test
    fun challengeMatchesRfc7636Vector() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val expected = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
        assertEquals(expected, PkceUtils.generateCodeChallenge(verifier))
    }

    @Test
    fun statesAreUnique() {
        assertNotEquals(PkceUtils.generateState(), PkceUtils.generateState())
    }
}
