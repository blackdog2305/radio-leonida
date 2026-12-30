package com.radioleonida.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radioleonida.app.data.RadioStation
import com.radioleonida.app.ui.theme.DeckColors
import com.radioleonida.app.ui.theme.FontMono
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fundo com textura sutil de plástico fosco e alumínio escovado,
 * parafusos sextavados nos cantos e frisos rebaixados de rádio automotivo.
 */
@Composable
fun ChassisTextureBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.background(DeckColors.ChassisDark)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle warm top sheen from dashboard lighting
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF20242C),
                        DeckColors.ChassisDark,
                        Color(0xFF0E1014)
                    )
                )
            )
            // Brushed aluminum horizontal hairlines
            val step = 5f
            var y = 0f
            var idx = 0
            while (y < size.height) {
                val alpha = if (idx % 3 == 0) 0.032f else 0.015f
                drawLine(
                    color = if (idx % 2 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 1.4f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
                idx++
            }
            // Subtle recessed horizontal trim seams
            drawLine(
                color = Color.Black.copy(alpha = 0.5f),
                start = Offset(0f, 56.dp.toPx()),
                end = Offset(size.width, 56.dp.toPx()),
                strokeWidth = 2f
            )
            drawLine(
                color = DeckColors.ChassisHighlight.copy(alpha = 0.4f),
                start = Offset(0f, 56.dp.toPx() + 2f),
                end = Offset(size.width, 56.dp.toPx() + 2f),
                strokeWidth = 1f
            )
            // Tiny machined screws in outer corners
            val inset = 14.dp.toPx()
            val corners = listOf(
                Offset(inset, inset),
                Offset(size.width - inset, inset),
                Offset(inset, size.height - inset),
                Offset(size.width - inset, size.height - inset)
            )
            corners.forEach { c ->
                drawCircle(color = Color(0xFF0B0D10), radius = 4.dp.toPx(), center = c)
                drawCircle(color = DeckColors.Screw, radius = 2.9.dp.toPx(), center = c)
                drawLine(
                    color = Color(0xFF1A1D24),
                    start = Offset(c.x - 2.dp.toPx(), c.y - 1.dp.toPx()),
                    end = Offset(c.x + 2.dp.toPx(), c.y + 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
        content()
    }
}

/**
 * Visor em vidro acrílico fumê com scanlines discretas e brilho diagonal sutil.
 */
@Composable
fun VfdGlassWindow(
    isPoweredOn: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glow by animateFloatAsState(
        targetValue = if (isPoweredOn) 1f else 0.16f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "vfdGlow"
    )
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(DeckColors.GlassBg)
            .border(2.dp, DeckColors.GlassBezel, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Backlight gradient
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.16f * glow),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.45f),
                    radius = size.width * 0.72f
                )
            )
            // Micro scanlines
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.022f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += 4f
            }
            // Diagonal acrylic reflection
            val sheen = Path().apply {
                moveTo(size.width * 0.56f, 0f)
                lineTo(size.width * 0.76f, 0f)
                lineTo(size.width * 0.44f, size.height)
                lineTo(size.width * 0.24f, size.height)
                close()
            }
            drawPath(path = sheen, color = Color.White.copy(alpha = 0.032f))
            // Inner bevel shadow
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, 4.dp.toPx())
            )
        }
        content()
    }
}

/**
 * Escala FM analógica (88–108 MHz) com ponteiro coral que desliza em tempo real ao arrastar.
 */
@Composable
fun AnalogFrequencyDial(
    stations: List<RadioStation>,
    continuousFrequencyMhz: Float,
    isPoweredOn: Boolean,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val minMhz = 88.0f
    val maxMhz = 108.0f
    val lit by animateFloatAsState(
        targetValue = if (isPoweredOn) 1f else 0.35f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dialLit"
    )
    val shape = RoundedCornerShape(3.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Color(0xFF0B0E11))
            .border(1.5.dp, DeckColors.ChassisHighlight, shape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("88", "92", "96", "100", "104", "108").forEach { label ->
                    Text(
                        text = label,
                        fontFamily = FontMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = DeckColors.VfdAmber.copy(alpha = 0.45f + 0.5f * lit)
                    )
                }
            }
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val w = size.width
                val h = size.height
                // Base rail line
                drawLine(
                    color = DeckColors.Ivory.copy(alpha = 0.18f),
                    start = Offset(0f, h - 2.dp.toPx()),
                    end = Offset(w, h - 2.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                // Fine graduated ticks from 88.0 to 108.0
                for (i in 0..40) {
                    val frac = i / 40f
                    val x = frac * w
                    val major = i % 4 == 0
                    val tickH = if (major) h * 0.65f else h * 0.34f
                    drawLine(
                        color = if (major) {
                            DeckColors.Ivory.copy(alpha = 0.45f + 0.4f * lit)
                        } else {
                            DeckColors.Ivory.copy(alpha = 0.22f)
                        },
                        start = Offset(x, h - 2.dp.toPx()),
                        end = Offset(x, h - 2.dp.toPx() - tickH),
                        strokeWidth = if (major) 2f else 1f
                    )
                }
                // Station marker dots along the scale
                stations.forEach { st ->
                    val frac = ((st.frequencyMhz - minMhz) / (maxMhz - minMhz)).coerceIn(0f, 1f)
                    val sx = frac * w
                    drawCircle(
                        color = DeckColors.VfdMint.copy(alpha = 0.35f + 0.45f * lit),
                        radius = 2.dp.toPx(),
                        center = Offset(sx, 4.dp.toPx())
                    )
                }
                // Physical glowing coral needle
                val needleFrac = ((continuousFrequencyMhz - minMhz) / (maxMhz - minMhz)).coerceIn(0f, 1f)
                val nx = needleFrac * w
                // Drop shadow
                drawLine(
                    color = Color.Black.copy(alpha = 0.7f),
                    start = Offset(nx + 2.dp.toPx(), 0f),
                    end = Offset(nx + 2.dp.toPx(), h),
                    strokeWidth = 3.dp.toPx()
                )
                // Glow halo
                drawLine(
                    color = DeckColors.NeedleCoral.copy(alpha = 0.32f * lit),
                    start = Offset(nx, 0f),
                    end = Offset(nx, h),
                    strokeWidth = 8.dp.toPx()
                )
                // Crisp needle core
                drawLine(
                    color = DeckColors.NeedleCoral,
                    start = Offset(nx, 0f),
                    end = Offset(nx, h),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Botão giratório físico serrilhado de volume com clique tátil a cada 5%.
 */
@Composable
fun RotaryVolumeKnob(
    volumePercent: Int,
    onVolumeChange: (Int) -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var lastHapticStep by remember { mutableIntStateOf(volumePercent / 5) }
    val angleDeg = -135f + (volumePercent.coerceIn(0, 100) / 100f) * 270f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(volumePercent) {
                    detectDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum -= dragAmount.y * 0.55f
                            dragAccum += dragAmount.x * 0.25f
                            val delta = dragAccum.toInt()
                            if (delta != 0) {
                                dragAccum -= delta
                                val next = (volumePercent + delta).coerceIn(0, 100)
                                if (next != volumePercent) {
                                    onVolumeChange(next)
                                    val step = next / 5
                                    if (step != lastHapticStep) {
                                        lastHapticStep = step
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerR = this.size.minDimension / 2f

                // Outer graduated arc dots
                val steps = 19
                for (i in 0 until steps) {
                    val deg = -225.0 + (i.toDouble() / (steps - 1)) * 270.0
                    val rad = deg * PI / 180.0
                    val p1 = Offset(
                        c.x + (outerR * 0.88f * cos(rad)).toFloat(),
                        c.y + (outerR * 0.88f * sin(rad)).toFloat()
                    )
                    val p2 = Offset(
                        c.x + (outerR * 0.98f * cos(rad)).toFloat(),
                        c.y + (outerR * 0.98f * sin(rad)).toFloat()
                    )
                    val litTick = (i.toFloat() / (steps - 1)) * 100f <= volumePercent
                    drawLine(
                        color = if (litTick) DeckColors.VfdAmber else DeckColors.ChassisHighlight,
                        start = p1,
                        end = p2,
                        strokeWidth = if (litTick) 2.4.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Cast shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.65f),
                    radius = outerR * 0.78f,
                    center = Offset(c.x + 2.dp.toPx(), c.y + 4.dp.toPx())
                )

                // Knurled metallic rim
                val rimR = outerR * 0.76f
                drawCircle(color = Color(0xFF1A1D24), radius = rimR, center = c)
                for (k in 0 until 24) {
                    val rad = (k * 15.0) * PI / 180.0
                    val p1 = Offset(c.x + ((rimR - 3.dp.toPx()) * cos(rad)).toFloat(), c.y + ((rimR - 3.dp.toPx()) * sin(rad)).toFloat())
                    val p2 = Offset(c.x + (rimR * cos(rad)).toFloat(), c.y + (rimR * sin(rad)).toFloat())
                    drawLine(
                        color = Color(0xFF3E4553),
                        start = p1,
                        end = p2,
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Machined aluminum cap
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF343A46), Color(0xFF1E222A), Color(0xFF14161B)),
                        center = Offset(c.x - rimR * 0.22f, c.y - rimR * 0.22f),
                        radius = rimR * 1.15f
                    ),
                    radius = rimR * 0.84f,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = rimR * 0.84f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Luminous amber pointer notch
                val pointerRad = (angleDeg - 90.0) * PI / 180.0
                val pStart = Offset(
                    c.x + (rimR * 0.34f * cos(pointerRad)).toFloat(),
                    c.y + (rimR * 0.34f * sin(pointerRad)).toFloat()
                )
                val pEnd = Offset(
                    c.x + (rimR * 0.72f * cos(pointerRad)).toFloat(),
                    c.y + (rimR * 0.72f * sin(pointerRad)).toFloat()
                )
                drawLine(
                    color = DeckColors.VfdAmber,
                    start = pStart,
                    end = pEnd,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "VOL",
                fontFamily = FontMono,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = DeckColors.LabelMuted
            )
            Text(
                text = "${volumePercent.toString().padStart(2, '0')}%",
                fontFamily = FontMono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = DeckColors.VfdAmber
            )
        }
    }
}

/**
 * Tecla física chanfrada de som automotivo com deslocamento ao pressionar e fenda LED.
 */
@Composable
fun DeckPushKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    ledColor: Color? = null,
    isAccent: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed) 1.5.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "keyPress"
    )
    val view = LocalView.current
    val shape = RoundedCornerShape(3.dp)

    Box(
        modifier = modifier
            .height(height)
            .offset(y = offsetY)
            .clip(shape)
            .background(
                when {
                    pressed -> DeckColors.KeyFacePressed
                    isAccent -> Color(0xFF2B1B19)
                    else -> DeckColors.KeyFace
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    isAccent -> DeckColors.NeedleCoral.copy(alpha = 0.72f)
                    pressed -> Color(0xFF1B1E24)
                    else -> DeckColors.ChassisHighlight
                },
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (ledColor != null) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(ledColor)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = label,
                fontFamily = FontMono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.9.sp,
                color = if (isAccent) DeckColors.Ivory else Color(0xFFDCD6C9),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Medidor horizontal segmentado de progresso estilo VFD de painel.
 */
@Composable
fun VfdProgressSegments(
    progressFraction: Float,
    accentColor: Color,
    isPoweredOn: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(5.dp)) {
        val segments = 24
        val gap = 2.dp.toPx()
        val segW = (size.width - gap * (segments - 1)) / segments
        val litCount = (progressFraction.coerceIn(0f, 1f) * segments).roundToInt()
        for (i in 0 until segments) {
            val active = isPoweredOn && i < litCount
            val color = when {
                !active -> Color.White.copy(alpha = 0.1f)
                i >= segments - 4 -> DeckColors.NeedleCoral
                else -> accentColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}
