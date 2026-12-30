package com.radioleonida.app.ui

/**
 * Medidas responsivas puras para adaptar o som automotivo a telas
 * pequenas (320x568dp), médias e grandes/tablets (>= 600dp).
 */
data class CarDeckLayoutMetrics(
    val isCompact: Boolean,
    val isWideConsole: Boolean,
    val outerPaddingDp: Int,
    val visorHeightDp: Int,
    val logoSizeDp: Int,
    val dialHeightDp: Int,
    val knobSizeDp: Int,
    val keyHeightDp: Int,
    val freqSp: Int
)

fun computeLayoutMetrics(widthDp: Int, heightDp: Int): CarDeckLayoutMetrics {
    val safeW = widthDp.coerceAtLeast(280)
    val safeH = heightDp.coerceAtLeast(480)
    val isWide = safeW >= 600
    val isCompact = !isWide && (safeW < 360 || safeH < 640)

    return when {
        isWide -> CarDeckLayoutMetrics(
            isCompact = false,
            isWideConsole = true,
            outerPaddingDp = 24,
            visorHeightDp = 250,
            logoSizeDp = 156,
            dialHeightDp = 76,
            knobSizeDp = 112,
            keyHeightDp = 50,
            freqSp = 36
        )
        isCompact -> CarDeckLayoutMetrics(
            isCompact = true,
            isWideConsole = false,
            outerPaddingDp = 12,
            visorHeightDp = 188,
            logoSizeDp = 114,
            dialHeightDp = 58,
            knobSizeDp = 82,
            keyHeightDp = 44,
            freqSp = 24
        )
        else -> CarDeckLayoutMetrics(
            isCompact = false,
            isWideConsole = false,
            outerPaddingDp = 16,
            visorHeightDp = 228,
            logoSizeDp = 136,
            dialHeightDp = 68,
            knobSizeDp = 98,
            keyHeightDp = 48,
            freqSp = 30
        )
    }
}
