package com.radioleonida.app.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radioleonida.app.data.ClockMode
import com.radioleonida.app.data.SpotifySessionState
import com.radioleonida.app.spotify.SpotifyManager
import com.radioleonida.app.ui.components.DeckPushKey
import com.radioleonida.app.ui.theme.DeckColors
import com.radioleonida.app.ui.theme.FontBody
import com.radioleonida.app.ui.theme.FontChakra
import com.radioleonida.app.ui.theme.FontMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    spotify: SpotifySessionState,
    staticEnabled: Boolean,
    clockMode: ClockMode,
    onSaveClientId: (String) -> Unit,
    onConnectSpotify: (String) -> Unit,
    onDisconnectSpotify: () -> Unit,
    onToggleStatic: (Boolean) -> Unit,
    onClockMode: (ClockMode) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clientIdInput by remember(spotify.clientId) { mutableStateOf(spotify.clientId) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AJUSTES DO RÁDIO",
                    fontFamily = FontChakra,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.2.sp,
                    color = DeckColors.Ivory
                )
                DeckPushKey(label = "FECHAR", onClick = onDismiss, height = 36.dp)
            }

            // Bloco Spotify PKCE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeckColors.GlassBg, RoundedCornerShape(4.dp))
                    .border(1.dp, DeckColors.ChassisHighlight, RoundedCornerShape(4.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SPOTIFY WEB API (PKCE)",
                        fontFamily = FontMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = DeckColors.VfdAmber
                    )
                    Text(
                        text = when {
                            spotify.sessionExpired -> "SESSÃO VENCIDA"
                            spotify.isConnected -> if (spotify.product.equals("premium", true)) "PREMIUM OK" else "CONTA GRÁTIS"
                            else -> "DESCONECTADO"
                        },
                        fontFamily = FontMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = when {
                            spotify.sessionExpired -> DeckColors.NeedleCoral
                            spotify.isConnected && spotify.product.equals("premium", true) -> DeckColors.VfdMint
                            else -> DeckColors.LabelMuted
                        }
                    )
                }

                Text(
                    text = "Cadastre este endereço no painel do Spotify Developer e cole seu Client ID abaixo. O áudio exige conta Premium.",
                    fontFamily = FontBody,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = DeckColors.LabelMuted
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeckColors.ChassisDark, RoundedCornerShape(3.dp))
                        .border(1.dp, DeckColors.GlassBezel, RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = SpotifyManager.REDIRECT_URI,
                        fontFamily = FontMono,
                        fontSize = 12.sp,
                        color = DeckColors.VfdMint,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "COPIAR",
                        fontFamily = FontMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = DeckColors.Ivory,
                        modifier = Modifier
                            .clickable {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Redirect URI", SpotifyManager.REDIRECT_URI))
                                Toast.makeText(ctx, "Redirect copiado", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                OutlinedTextField(
                    value = clientIdInput,
                    onValueChange = { clientIdInput = it },
                    label = { Text("Client ID do Spotify", fontFamily = FontBody, fontSize = 12.sp) },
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

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeckPushKey(
                        label = if (spotify.isConnected) "RECONECTAR" else "ENTRAR NO SPOTIFY",
                        onClick = {
                            val clean = clientIdInput.trim()
                            onSaveClientId(clean)
                            if (clean.isBlank()) {
                                Toast.makeText(ctx, "Cole seu Client ID primeiro", Toast.LENGTH_SHORT).show()
                            } else {
                                onConnectSpotify(clean)
                            }
                        },
                        isAccent = true,
                        ledColor = if (spotify.isConnected) DeckColors.VfdMint else DeckColors.VfdAmber,
                        modifier = Modifier.weight(1f)
                    )
                    if (spotify.isConnected) {
                        DeckPushKey(
                            label = "SAIR",
                            onClick = onDisconnectSpotify
                        )
                    }
                }
            }

            // Chiado FM
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeckColors.GlassBg, RoundedCornerShape(4.dp))
                    .border(1.dp, DeckColors.ChassisHighlight, RoundedCornerShape(4.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chiado de sintonia FM",
                        fontFamily = FontBody,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = DeckColors.Ivory
                    )
                    Text(
                        text = "Ruído analógico curto ao trocar de estação",
                        fontFamily = FontBody,
                        fontSize = 12.sp,
                        color = DeckColors.LabelMuted
                    )
                }
                Switch(
                    checked = staticEnabled,
                    onCheckedChange = onToggleStatic,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DeckColors.GlassBg,
                        checkedTrackColor = DeckColors.VfdAmber
                    )
                )
            }

            // Modo do relógio da programação
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeckColors.GlassBg, RoundedCornerShape(4.dp))
                    .border(1.dp, DeckColors.ChassisHighlight, RoundedCornerShape(4.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "MODO DE SINTONIA",
                    fontFamily = FontMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = DeckColors.VfdAmber
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeckPushKey(
                        label = "ALEATÓRIO",
                        onClick = { onClockMode(ClockMode.RANDOM_SESSION) },
                        ledColor = if (clockMode == ClockMode.RANDOM_SESSION) DeckColors.VfdMint else DeckColors.Screw,
                        modifier = Modifier.weight(1f)
                    )
                    DeckPushKey(
                        label = "RELÓGIO 24H",
                        onClick = { onClockMode(ClockMode.WORLD_CLOCK_24H) },
                        ledColor = if (clockMode == ClockMode.WORLD_CLOCK_24H) DeckColors.VfdMint else DeckColors.Screw,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(
                    text = "YouTube Music funciona apenas como atalho de busca externa.",
                    fontFamily = FontBody,
                    fontSize = 12.sp,
                    color = DeckColors.LabelMuted
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
