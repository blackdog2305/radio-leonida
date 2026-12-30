package com.radioleonida.app.ui

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radioleonida.app.data.RadioError
import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.data.StationRepository
import com.radioleonida.app.ui.components.AnalogFrequencyDial
import com.radioleonida.app.ui.components.ChassisTextureBackground
import com.radioleonida.app.ui.components.DeckPushKey
import com.radioleonida.app.ui.components.RotaryVolumeKnob
import com.radioleonida.app.ui.components.VfdGlassWindow
import com.radioleonida.app.ui.components.VfdProgressSegments
import com.radioleonida.app.ui.sheets.SettingsSheet
import com.radioleonida.app.ui.sheets.TracklistSheet
import com.radioleonida.app.ui.theme.DeckColors
import com.radioleonida.app.ui.theme.FontBody
import com.radioleonida.app.ui.theme.FontChakra
import com.radioleonida.app.ui.theme.FontCondensed
import com.radioleonida.app.ui.theme.FontMono
import kotlinx.coroutines.launch

@Composable
fun RadioDeckScreen(viewModel: RadioDeckViewModel) {
    val state by viewModel.state.collectAsState()
    val ctx = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var showSettings by remember { mutableStateOf(false) }
    var showTracks by remember { mutableStateOf(false) }

    val stations = state.stations
    if (stations.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = state.currentStationIndex.coerceIn(0, stations.lastIndex),
        pageCount = { stations.size }
    )

    // Atualiza estação + vibração leve ao parar em uma nova estação
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != state.currentStationIndex) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            viewModel.onStationSettled(pagerState.settledPage)
        }
    }

    // Interpolação contínua do ponteiro de frequência ao deslizar
    val continuousFreqMhz = run {
        val baseIdx = pagerState.currentPage.coerceIn(0, stations.lastIndex)
        val frac = pagerState.currentPageOffsetFraction
        val neighborIdx = if (frac >= 0f) {
            (baseIdx + 1).coerceAtMost(stations.lastIndex)
        } else {
            (baseIdx - 1).coerceAtLeast(0)
        }
        val f1 = stations[baseIdx].frequencyMhz
        val f2 = stations[neighborIdx].frequencyMhz
        f1 + (f2 - f1) * kotlin.math.abs(frac)
    }

    val currentStation = stations.getOrNull(pagerState.currentPage) ?: stations.first()
    val stationAccent = parseHexColor(currentStation.accentPrimary, DeckColors.VfdAmber)

    fun openExternal(url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
        }
    }

    fun startSpotifyAuth(clientId: String) {
        val authUri = viewModel.spotify.buildAuthUri(clientId)
        try {
            CustomTabsIntent.Builder().build().launchUrl(ctx, authUri)
        } catch (_: Throwable) {
            openExternal(authUri.toString())
        }
    }

    ChassisTextureBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val metrics = computeLayoutMetrics(maxWidth.value.toInt(), maxHeight.value.toInt())

            val topBezel: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        state.activeError != null -> DeckColors.NeedleCoral
                                        state.isPoweredOn -> DeckColors.VfdMint
                                        else -> DeckColors.Screw
                                    }
                                )
                        )
                        Column {
                            Text(
                                text = "RÁDIO LEONIDA",
                                fontFamily = FontChakra,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (metrics.isCompact) 14.sp else 16.sp,
                                letterSpacing = 1.6.sp,
                                color = DeckColors.Ivory
                            )
                            Text(
                                text = "FM ESTÉREO · ${stations.size} ESTAÇÕES",
                                fontFamily = FontMono,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                color = DeckColors.LabelMuted
                            )
                        }
                    }
                    DeckPushKey(
                        label = "AJUSTES",
                        onClick = { showSettings = true },
                        height = 36.dp,
                        ledColor = if (state.spotify.isConnected && !state.spotify.sessionExpired) {
                            DeckColors.VfdMint
                        } else {
                            DeckColors.VfdAmber
                        }
                    )
                }
            }

            val visorBlock: @Composable () -> Unit = {
                VfdGlassWindow(
                    isPoweredOn = state.isPoweredOn,
                    accentColor = stationAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.visorHeightDp.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val st = stations[page]
                        val isCurrent = page == pagerState.currentPage
                        val pageAccent = parseHexColor(st.accentPrimary, DeckColors.VfdAmber)
                        StationVisorPage(
                            station = st,
                            accentColor = pageAccent,
                            isPoweredOn = state.isPoweredOn,
                            statusLine = if (isCurrent) state.statusLine else "PRONTA",
                            trackTitle = if (isCurrent) state.currentTrack?.title ?: st.name else st.genre,
                            trackArtist = if (isCurrent) state.currentTrack?.artist ?: st.genre else "${st.tracks.size} músicas",
                            positionSec = if (isCurrent) state.positionSec else 0,
                            durationSec = if (isCurrent) state.durationSec else 210,
                            logoSizeDp = metrics.logoSizeDp,
                            freqSp = metrics.freqSp,
                            onLogoTap = {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                viewModel.togglePower()
                            }
                        )
                    }
                }
            }

            val errorBanner: @Composable () -> Unit = {
                AnimatedVisibility(
                    visible = state.activeError != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val err = state.activeError ?: return@AnimatedVisibility
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeckColors.ErrorBg, RoundedCornerShape(3.dp))
                            .border(1.dp, DeckColors.NeedleCoral.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = err.code,
                                fontFamily = FontMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = DeckColors.NeedleCoral
                            )
                            Text(
                                text = err.message,
                                fontFamily = FontBody,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = DeckColors.Ivory
                            )
                        }
                        if (err.actionLabel != null) {
                            DeckPushKey(
                                label = err.actionLabel,
                                height = 36.dp,
                                isAccent = true,
                                onClick = {
                                    when (err) {
                                        is RadioError.SpotifyNotInstalled ->
                                            openExternal("https://play.google.com/store/apps/details?id=com.spotify.music")
                                        is RadioError.NoActiveDevice -> {
                                            val i = ctx.packageManager.getLaunchIntentForPackage("com.spotify.music")
                                            if (i != null) ctx.startActivity(i)
                                            else openExternal("https://open.spotify.com")
                                        }
                                        is RadioError.PremiumRequired ->
                                            openExternal(viewModel.youtubeMusicSearchUrl(state.currentTrack))
                                        is RadioError.MissingClientId,
                                        is RadioError.SessionExpired -> showSettings = true
                                        is RadioError.NoInternet,
                                        is RadioError.Generic -> viewModel.retryPlayback()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            val dialBlock: @Composable () -> Unit = {
                AnalogFrequencyDial(
                    stations = stations,
                    continuousFrequencyMhz = continuousFreqMhz,
                    isPoweredOn = state.isPoweredOn,
                    height = metrics.dialHeightDp.dp
                )
            }

            val consoleBlock: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeckColors.ChassisPanel, RoundedCornerShape(4.dp))
                        .border(1.dp, DeckColors.ChassisHighlight, RoundedCornerShape(4.dp))
                        .padding(horizontal = if (metrics.isCompact) 10.dp else 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompact) 10.dp else 14.dp)
                ) {
                    RotaryVolumeKnob(
                        volumePercent = state.volumePercent,
                        onVolumeChange = { viewModel.setVolumePercent(it) },
                        size = metrics.knobSizeDp.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeckPushKey(
                                label = "ANT",
                                height = metrics.keyHeightDp.dp,
                                onClick = {
                                    val prev = (pagerState.currentPage - 1 + stations.size) % stations.size
                                    scope.launch { pagerState.animateScrollToPage(prev) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DeckPushKey(
                                label = "PROX",
                                height = metrics.keyHeightDp.dp,
                                onClick = {
                                    val next = (pagerState.currentPage + 1) % stations.size
                                    scope.launch { pagerState.animateScrollToPage(next) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DeckPushKey(
                                label = "PULAR",
                                height = metrics.keyHeightDp.dp,
                                onClick = { viewModel.skipTrack() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeckPushKey(
                                label = "FAIXAS",
                                height = metrics.keyHeightDp.dp,
                                onClick = { showTracks = true },
                                modifier = Modifier.weight(1f)
                            )
                            DeckPushKey(
                                label = "YT MUSIC",
                                height = metrics.keyHeightDp.dp,
                                onClick = { openExternal(viewModel.youtubeMusicSearchUrl(state.currentTrack)) },
                                modifier = Modifier.weight(1f)
                            )
                            DeckPushKey(
                                label = if (state.isPoweredOn) "DESL." else "LIGAR",
                                height = metrics.keyHeightDp.dp,
                                isAccent = true,
                                ledColor = if (state.isPoweredOn) DeckColors.VfdMint else DeckColors.NeedleCoral,
                                onClick = { viewModel.togglePower() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (metrics.isWideConsole) {
                // Layout de console automotivo largo (tablet / paisagem)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(metrics.outerPaddingDp.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    topBezel()
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1.25f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            visorBlock()
                            dialBlock()
                            errorBanner()
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Deslize o visor para mudar de frequência. Toque no logo para ligar ou desligar.",
                                fontFamily = FontBody,
                                fontSize = 12.sp,
                                color = DeckColors.LabelMuted
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            consoleBlock()
                            if (currentStation.playlistUrl.isNotBlank()) {
                                DeckPushKey(
                                    label = "ABRIR PLAYLIST NO SPOTIFY",
                                    height = 44.dp,
                                    onClick = { openExternal(currentStation.playlistUrl) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = "FAIXAS DE ${currentStation.name.uppercase()}",
                                fontFamily = FontMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                color = DeckColors.VfdAmber
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                currentStation.tracks.take(12).forEachIndexed { idx, t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(DeckColors.GlassBg, RoundedCornerShape(2.dp))
                                            .border(1.dp, DeckColors.GlassBezel, RoundedCornerShape(2.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${(idx + 1).toString().padStart(2, '0')}  ${t.title}",
                                            fontFamily = FontBody,
                                            fontSize = 12.5.sp,
                                            color = DeckColors.Ivory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = t.artist,
                                            fontFamily = FontBody,
                                            fontSize = 11.sp,
                                            color = DeckColors.LabelMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Layout vertical assimétrico (celular pequeno e médio)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.outerPaddingDp.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (metrics.isCompact) 10.dp else 14.dp)
                ) {
                    topBezel()
                    visorBlock()
                    dialBlock()
                    errorBanner()
                    consoleBlock()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deslize o visor · toque no logo",
                            fontFamily = FontMono,
                            fontSize = 10.sp,
                            color = DeckColors.LabelMuted
                        )
                        if (currentStation.playlistUrl.isNotBlank()) {
                            Text(
                                text = "PLAYLIST SPOTIFY",
                                fontFamily = FontMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = DeckColors.VfdMint,
                                modifier = Modifier
                                    .clickable { openExternal(currentStation.playlistUrl) }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            spotify = state.spotify,
            staticEnabled = state.staticEnabled,
            clockMode = state.clockMode,
            onSaveClientId = { viewModel.spotify.saveClientId(it) },
            onConnectSpotify = { startSpotifyAuth(it) },
            onDisconnectSpotify = { viewModel.spotify.disconnect() },
            onToggleStatic = { viewModel.setStaticEnabled(it) },
            onClockMode = { viewModel.setClockMode(it) },
            onDismiss = { showSettings = false }
        )
    }

    if (showTracks) {
        TracklistSheet(
            stations = stations,
            currentStationIndex = pagerState.currentPage,
            currentTrack = state.currentTrack,
            onSelectStation = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
            onSearchYouTubeMusic = { tr -> openExternal(viewModel.youtubeMusicSearchUrl(tr)) },
            onDismiss = { showTracks = false }
        )
    }
}

@Composable
private fun StationVisorPage(
    station: RadioStation,
    accentColor: Color,
    isPoweredOn: Boolean,
    statusLine: String,
    trackTitle: String,
    trackArtist: String,
    positionSec: Int,
    durationSec: Int,
    logoSizeDp: Int,
    freqSp: Int,
    onLogoTap: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val logoScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "logoPress"
    )
    val progress = if (durationSec > 0) positionSec.toFloat() / durationSec.toFloat() else 0f

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Esquerda: logo original clicável (liga/desliga com peso físico)
        Box(
            modifier = Modifier
                .size(logoSizeDp.dp)
                .scale(logoScale)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0E1116))
                .border(
                    width = if (isPoweredOn) 1.5.dp else 1.dp,
                    color = if (isPoweredOn) accentColor else DeckColors.ChassisHighlight,
                    shape = RoundedCornerShape(4.dp)
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onLogoTap
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = StationRepository.logoResId(station.id)),
                contentDescription = "${station.name} — tocar para ligar ou desligar",
                modifier = Modifier.fillMaxSize(),
                alpha = if (isPoweredOn) 1f else 0.72f
            )
        }

        // Direita: leitura VFD assimétrica
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLine,
                    fontFamily = FontMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    color = if (isPoweredOn) DeckColors.VfdMint else DeckColors.LabelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isPoweredOn) "ESTÉREO" else "MHz",
                    fontFamily = FontMono,
                    fontSize = 9.sp,
                    color = DeckColors.VfdAmber.copy(alpha = if (isPoweredOn) 0.95f else 0.5f)
                )
            }

            Column {
                Text(
                    text = station.frequency.removeSuffix(" FM"),
                    fontFamily = FontCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = freqSp.sp,
                    lineHeight = (freqSp + 2).sp,
                    color = if (isPoweredOn) DeckColors.VfdAmber else DeckColors.VfdAmber.copy(alpha = 0.55f)
                )
                Text(
                    text = station.name.uppercase(),
                    fontFamily = FontChakra,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = DeckColors.Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = trackTitle,
                    fontFamily = FontBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = if (isPoweredOn) DeckColors.Ivory else DeckColors.LabelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = trackArtist,
                    fontFamily = FontBody,
                    fontSize = 11.sp,
                    color = DeckColors.LabelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                VfdProgressSegments(
                    progressFraction = progress,
                    accentColor = accentColor,
                    isPoweredOn = isPoweredOn
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = formatSec(positionSec),
                        fontFamily = FontMono,
                        fontSize = 9.5.sp,
                        color = DeckColors.LabelMuted
                    )
                    Text(
                        text = formatSec(durationSec),
                        fontFamily = FontMono,
                        fontSize = 9.5.sp,
                        color = DeckColors.LabelMuted
                    )
                }
            }
        }
    }
}

private fun formatSec(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

private fun parseHexColor(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Throwable) {
    fallback
}
