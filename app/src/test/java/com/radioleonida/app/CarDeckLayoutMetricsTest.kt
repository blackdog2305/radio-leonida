package com.radioleonida.app

import com.radioleonida.app.ui.computeLayoutMetrics
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarDeckLayoutMetricsTest {
    @Test
    fun adaptsCleanlyFromSmallPhonesToLargeScreens() {
        val small = computeLayoutMetrics(320, 568)
        assertTrue(small.isCompact)
        assertFalse(small.isWideConsole)
        assertTrue(small.knobSizeDp >= 72)
        assertTrue(small.keyHeightDp >= 44)
        assertTrue(small.logoSizeDp < small.visorHeightDp)

        val phone = computeLayoutMetrics(390, 844)
        assertFalse(phone.isCompact)
        assertFalse(phone.isWideConsole)
        assertTrue(phone.logoSizeDp > small.logoSizeDp)

        val tablet = computeLayoutMetrics(840, 1200)
        assertTrue(tablet.isWideConsole)
        assertTrue(tablet.knobSizeDp >= 100)
    }
}
