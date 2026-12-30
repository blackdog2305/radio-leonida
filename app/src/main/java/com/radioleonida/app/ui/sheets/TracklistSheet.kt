package com.radioleonida.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.data.RadioTrack
import com.radioleonida.app.ui.components.DeckPushKey
import com.radioleonida.app.ui.theme.DeckColors
import com.radioleonida.app.ui.theme.FontBody
import com.radioleonida.app.ui.theme.FontChakra
import com.radioleonida.app.ui.theme.FontMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TracklistSheet(
    stations: List<RadioStation>,
    currentStationIndex: Int,
    currentTrack: RadioTrack?,
    onSelectStation: (Int) -> Unit,
    onSearchYouTubeMusic: (RadioTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val currentStation = stations.getOrNull(currentStationIndex)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) } // 0 = Faixas, 1 = Estações
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeckColors.ChassisPanel,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (tab == 0) currentStation?.name ?: "FAIXAS" else "DIAL · 22 ESTAÇÕES",
                        fontFamily = FontChakra,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = DeckColors.Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (tab == 0) {
                            "${currentStation?.frequency ?: ""} · ${currentStation?.tracks?.size ?: 0} músicas"
                        } else {
                            "Toque para sintonizar imediatamente"
                        },
                        fontFamily = FontMono,
                        fontSize = 11.sp,
                        color = DeckColors.VfdAmber
                    )
                }
                DeckPushKey(label = "FECHAR", onClick = onDismiss, height = 36.dp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckPushKey(
                    label = "FAIXAS",
                    onClick = { tab = 0 },
                    ledColor = if (tab == 0) DeckColors.VfdMint else DeckColors.Screw,
                    modifier = Modifier.weight(1f),
                    height = 40.dp
                )
                DeckPushKey(
                    label = "ESTAÇÕES",
                    onClick = { tab = 1 },
                    ledColor = if (tab == 1) DeckColors.VfdMint else DeckColors.Screw,
                    modifier = Modifier.weight(1f),
                    height = 40.dp
                )
            }

            if (tab == 0 && currentStation != null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar música ou artista", fontFamily = FontBody, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeckColors.VfdAmber,
                        unfocusedBorderColor = DeckColors.ChassisHighlight,
                        focusedTextColor = DeckColors.Ivory,
                        unfocusedTextColor = DeckColors.Ivory,
                        cursorColor = DeckColors.VfdAmber
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = remember(currentStation, query) {
                    val q = query.trim().lowercase()
                    if (q.isBlank()) currentStation.tracks
                    else currentStation.tracks.filter {
                        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(filtered) { idx, track ->
                        val isNow = currentTrack?.title == track.title && currentTrack.artist == track.artist
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isNow) DeckColors.ErrorBg else DeckColors.GlassBg,
                                    RoundedCornerShape(3.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isNow) DeckColors.NeedleCoral.copy(alpha = 0.65f) else DeckColors.GlassBezel,
                                    RoundedCornerShape(3.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = (idx + 1).toString().padStart(2, '0'),
                                fontFamily = FontMono,
                                fontSize = 11.sp,
                                color = if (isNow) DeckColors.NeedleCoral else DeckColors.LabelMuted,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontFamily = FontBody,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = DeckColors.Ivory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    fontFamily = FontBody,
                                    fontSize = 12.sp,
                                    color = DeckColors.LabelMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "YT",
                                fontFamily = FontMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = DeckColors.VfdAmber,
                                modifier = Modifier
                                    .clickable { onSearchYouTubeMusic(track) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    itemsIndexed(stations) { idx, st ->
                        val active = idx == currentStationIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (active) DeckColors.ErrorBg else DeckColors.GlassBg,
                                    RoundedCornerShape(3.dp)
                                )
                                .border(
                                    1.dp,
                                    if (active) DeckColors.NeedleCoral else DeckColors.GlassBezel,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable {
                                    onSelectStation(idx)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = st.frequency.removeSuffix(" FM"),
                                fontFamily = FontMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (active) DeckColors.NeedleCoral else DeckColors.VfdAmber,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.name,
                                    fontFamily = FontChakra,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = DeckColors.Ivory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = st.genre,
                                    fontFamily = FontBody,
                                    fontSize = 11.5.sp,
                                    color = DeckColors.LabelMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${st.tracks.size}",
                                fontFamily = FontMono,
                                fontSize = 11.sp,
                                color = DeckColors.VfdMint
                            )
                        }
                    }
                }
            }
        }
    }
}
