package com.ventario.lir.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.theme.VentarioColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Foxtro's ramp copilot: a layered 2.5D airliner with perspective, cabin light and a dynamic
 * carrier livery. The geometry is drawn in Compose so it stays sharp at every density and
 * works fully offline without adding a 3D runtime to the chat.
 */
@Composable
fun FoxtroPlaneBot(
    airline: Airline?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    isThinking: Boolean = false,
) {
    val phaseState = if (isThinking) {
        val transition = rememberInfiniteTransition(label = "jetRig")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
            ),
            label = "jetPhase",
        )
    } else {
        null
    }

    val accent = airline?.visualStyle()?.primaryColor ?: VentarioColors.CyanFullLock
    val accentDark = accent.copy(alpha = 0.62f).compositeOver(Color(0xFF081018))
    val livery = Brush.linearGradient(
        colors = listOf(accent, accentDark, accent.copy(alpha = 0.9f)),
        start = Offset(0f, 0f),
        end = Offset(1f, 1f),
    )

    Box(modifier = modifier.size(size)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val pivot = Offset(w * 0.52f, h * 0.53f)
                    val discRadius = w * 0.465f

                    val fuselage = Path().apply {
                        moveTo(w * 0.10f, h * 0.50f)
                        cubicTo(w * 0.27f, h * 0.395f, w * 0.68f, h * 0.395f, w * 0.90f, h * 0.485f)
                        cubicTo(w * 0.965f, h * 0.505f, w * 0.95f, h * 0.55f, w * 0.875f, h * 0.56f)
                        lineTo(w * 0.235f, h * 0.615f)
                        cubicTo(w * 0.135f, h * 0.625f, w * 0.065f, h * 0.56f, w * 0.10f, h * 0.50f)
                        close()
                    }
                    val belly = Path().apply {
                        moveTo(w * 0.22f, h * 0.585f)
                        cubicTo(w * 0.38f, h * 0.625f, w * 0.68f, h * 0.61f, w * 0.875f, h * 0.555f)
                        lineTo(w * 0.235f, h * 0.615f)
                        cubicTo(w * 0.18f, h * 0.62f, w * 0.15f, h * 0.605f, w * 0.22f, h * 0.585f)
                        close()
                    }
                    val farWing = Path().apply {
                        moveTo(w * 0.44f, h * 0.515f)
                        lineTo(w * 0.245f, h * 0.315f)
                        cubicTo(w * 0.27f, h * 0.30f, w * 0.31f, h * 0.31f, w * 0.34f, h * 0.33f)
                        lineTo(w * 0.66f, h * 0.49f)
                        close()
                    }
                    val nearWing = Path().apply {
                        moveTo(w * 0.43f, h * 0.565f)
                        lineTo(w * 0.285f, h * 0.855f)
                        cubicTo(w * 0.32f, h * 0.875f, w * 0.40f, h * 0.86f, w * 0.47f, h * 0.80f)
                        lineTo(w * 0.735f, h * 0.60f)
                        close()
                    }
                    val nearWingEdge = Path().apply {
                        moveTo(w * 0.285f, h * 0.855f)
                        cubicTo(w * 0.32f, h * 0.875f, w * 0.40f, h * 0.86f, w * 0.47f, h * 0.80f)
                        lineTo(w * 0.45f, h * 0.755f)
                        cubicTo(w * 0.37f, h * 0.81f, w * 0.32f, h * 0.82f, w * 0.31f, h * 0.80f)
                        close()
                    }
                    val farFin = Path().apply {
                        moveTo(w * 0.19f, h * 0.485f)
                        lineTo(w * 0.115f, h * 0.315f)
                        cubicTo(w * 0.12f, h * 0.295f, w * 0.15f, h * 0.30f, w * 0.17f, h * 0.325f)
                        lineTo(w * 0.30f, h * 0.47f)
                        close()
                    }
                    val nearFin = Path().apply {
                        moveTo(w * 0.17f, h * 0.49f)
                        lineTo(w * 0.075f, h * 0.265f)
                        cubicTo(w * 0.085f, h * 0.245f, w * 0.12f, h * 0.25f, w * 0.145f, h * 0.285f)
                        lineTo(w * 0.295f, h * 0.475f)
                        close()
                    }
                    val cheatline = Path().apply {
                        moveTo(w * 0.13f, h * 0.548f)
                        cubicTo(w * 0.34f, h * 0.505f, w * 0.66f, h * 0.498f, w * 0.895f, h * 0.525f)
                        lineTo(w * 0.89f, h * 0.552f)
                        cubicTo(w * 0.66f, h * 0.528f, w * 0.34f, h * 0.535f, w * 0.14f, h * 0.575f)
                        close()
                    }
                    val specular = Path().apply {
                        moveTo(w * 0.18f, h * 0.43f)
                        lineTo(w * 0.36f, h * 0.40f)
                        lineTo(w * 0.24f, h * 0.60f)
                        lineTo(w * 0.14f, h * 0.56f)
                        close()
                    }
                    val topRim = Path().apply {
                        moveTo(w * 0.10f, h * 0.50f)
                        cubicTo(w * 0.27f, h * 0.395f, w * 0.68f, h * 0.395f, w * 0.90f, h * 0.485f)
                    }

                    val bodyBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF7FDFF),
                            Color(0xFFDDF1FB),
                            Color(0xFFAAC9DA),
                            Color(0xFF6F8FA2),
                        ),
                        startY = h * 0.39f,
                        endY = h * 0.63f,
                    )
                    val wingBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFF8FB2C7), Color(0xFF4A6A7D), Color(0xFF223642)),
                        start = Offset(w * 0.28f, h * 0.35f),
                        end = Offset(w * 0.72f, h * 0.82f),
                    )
                    val nearWingBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE7F6FF), Color(0xFF9FC3D7), Color(0xFF47687C)),
                        start = Offset(w * 0.30f, h * 0.56f),
                        end = Offset(w * 0.72f, h * 0.84f),
                    )
                    val finBrush = Brush.linearGradient(
                        colors = listOf(accent, accentDark),
                        start = Offset(w * 0.07f, h * 0.26f),
                        end = Offset(w * 0.30f, h * 0.49f),
                    )

                    onDrawBehind {
                        val p = phaseState?.value ?: 0f
                        val wave = if (phaseState == null) 0f else sin(p * 2f * PI.toFloat())
                        val bob = wave * h * 0.016f
                        val tilt = sin(p * 2f * PI.toFloat() + 1.1f) * 0.85f
                        val pulse = if (isThinking) {
                            0.34f + 0.18f * (0.5f + 0.5f * sin(p * 4f * PI.toFloat()))
                        } else {
                            0.15f + 0.045f * wave
                        }

                        withTransform({
                            translate(0f, bob)
                            rotate(tilt, pivot)
                        }) {
                            // Contact shadow + atmospheric glow.
                            drawOval(
                                color = Color.Black.copy(alpha = 0.42f),
                                topLeft = Offset(w * 0.18f, h * 0.785f),
                                size = Size(w * 0.66f, h * 0.085f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = pulse),
                                        accent.copy(alpha = pulse * 0.35f),
                                        Color.Transparent,
                                    ),
                                    center = pivot,
                                    radius = w * 0.58f,
                                ),
                                radius = w * 0.58f,
                                center = pivot,
                            )

                            // Dark glass dial, not a flat white sticker.
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF1A2A36), Color(0xFF0A1118), Color(0xFF05080B)),
                                    center = Offset(w * 0.42f, h * 0.40f),
                                    radius = discRadius * 1.2f,
                                ),
                                radius = discRadius,
                                center = pivot,
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.32f),
                                radius = discRadius,
                                center = pivot,
                                style = Stroke(width = w * 0.012f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.05f),
                                radius = discRadius * 0.86f,
                                center = Offset(w * 0.44f, h * 0.43f),
                                style = Stroke(width = w * 0.006f),
                            )

                            // Far wing, far fin and tail plane.
                            drawPath(farWing, brush = wingBrush)
                            drawPath(farFin, color = accentDark.copy(alpha = 0.86f))
                            drawPath(
                                farWing,
                                color = Color.White.copy(alpha = 0.16f),
                                style = Stroke(width = w * 0.006f, cap = StrokeCap.Round),
                            )

                            // Fuselage with a tapered, light-from-above volume.
                            drawPath(fuselage, brush = bodyBrush)
                            drawPath(belly, color = Color(0xFF426071).copy(alpha = 0.55f))
                            clipPath(fuselage) {
                                drawPath(cheatline, brush = livery)
                                drawPath(
                                    specular,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.34f),
                                            Color.White.copy(alpha = 0.02f),
                                            Color.Transparent,
                                        ),
                                        start = Offset(w * 0.16f, h * 0.40f),
                                        end = Offset(w * 0.34f, h * 0.60f),
                                    ),
                                )
                            }
                            drawPath(
                                fuselage,
                                color = Color(0xFFD7ECF7).copy(alpha = 0.35f),
                                style = Stroke(width = w * 0.007f, join = StrokeJoin.Round),
                            )
                            drawPath(
                                topRim,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.05f),
                                        Color.White.copy(alpha = 0.88f),
                                        Color.White.copy(alpha = 0.18f),
                                    ),
                                ),
                                style = Stroke(width = w * 0.012f, cap = StrokeCap.Round),
                            )

                            // Near wing sits in front of the fuselage and catches the key light.
                            drawPath(nearWing, brush = nearWingBrush)
                            drawPath(nearWingEdge, color = Color(0xFF20333E).copy(alpha = 0.85f))
                            drawPath(
                                nearWing,
                                color = Color.White.copy(alpha = 0.36f),
                                style = Stroke(width = w * 0.007f, cap = StrokeCap.Round),
                            )

                            // Engine nacelles with dark intakes and rim light.
                            drawOval(
                                color = Color(0xFF1B2C36),
                                topLeft = Offset(w * 0.345f, h * 0.655f),
                                size = Size(w * 0.20f, h * 0.105f),
                            )
                            drawOval(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFD8ECF6), Color(0xFF7797A9), Color(0xFF2B424F)),
                                ),
                                topLeft = Offset(w * 0.355f, h * 0.662f),
                                size = Size(w * 0.18f, h * 0.085f),
                            )
                            drawOval(
                                color = Color(0xFF0B1116),
                                topLeft = Offset(w * 0.372f, h * 0.676f),
                                size = Size(w * 0.07f, h * 0.052f),
                            )
                            drawOval(
                                color = Color.White.copy(alpha = 0.42f),
                                topLeft = Offset(w * 0.365f, h * 0.665f),
                                size = Size(w * 0.10f, h * 0.012f),
                            )
                            drawOval(
                                color = Color(0xFF1B2C36),
                                topLeft = Offset(w * 0.56f, h * 0.615f),
                                size = Size(w * 0.17f, h * 0.09f),
                            )
                            drawOval(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFD8ECF6), Color(0xFF7797A9), Color(0xFF2B424F)),
                                ),
                                topLeft = Offset(w * 0.568f, h * 0.622f),
                                size = Size(w * 0.15f, h * 0.073f),
                            )
                            drawOval(
                                color = Color(0xFF0B1116),
                                topLeft = Offset(w * 0.582f, h * 0.634f),
                                size = Size(w * 0.058f, h * 0.044f),
                            )

                            // Near tail fin over the fuselage.
                            drawPath(nearFin, brush = finBrush)
                            drawPath(
                                nearFin,
                                color = Color.White.copy(alpha = 0.22f),
                                style = Stroke(width = w * 0.006f, join = StrokeJoin.Round),
                            )

                            // Cockpit glass + cabin windows.
                            drawRoundRect(
                                color = Color(0xFF09131A),
                                topLeft = Offset(w * 0.775f, h * 0.465f),
                                size = Size(w * 0.10f, h * 0.047f),
                                cornerRadius = CornerRadius(w * 0.022f, h * 0.022f),
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.44f),
                                start = Offset(w * 0.79f, h * 0.477f),
                                end = Offset(w * 0.83f, h * 0.468f),
                                strokeWidth = w * 0.008f,
                                cap = StrokeCap.Round,
                            )
                            if (w > 40.dp.toPx()) {
                                listOf(0.43f, 0.49f, 0.55f, 0.61f, 0.67f, 0.73f).forEach { x ->
                                    drawCircle(
                                        color = Color(0xFF17313E),
                                        radius = w * 0.0125f,
                                        center = Offset(w * x, h * 0.505f),
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.48f),
                                        radius = w * 0.0055f,
                                        center = Offset(w * (x - 0.002f), h * 0.502f),
                                    )
                                }
                            }
                        }
                    }
                },
            onDraw = {},
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(size * 0.40f)
                .clip(CircleShape)
                .background(Color(0xFF0B1218))
                .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (airline != null) {
                AirlineLogoBadge(
                    airline = airline,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FoxtroMark(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

/**
 * Three-dot "Foxtro is reading the LIR" indicator.
 */
@Composable
fun FoxtroTypingDots(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "typingDots")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.22f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 480,
                        delayMillis = index * 140,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(VentarioColors.CyanFullLock.copy(alpha = alpha)),
            )
        }
    }
}

/**
 * Fade + rise reveal used to stagger the operational result blocks.
 */
@Composable
fun FoxtroReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    content: @Composable () -> Unit,
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(delayMillis.toLong())
            started = true
        } else {
            started = false
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = 420,
            easing = FastOutSlowInEasing,
        ),
        label = "foxtroReveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 16.dp.toPx()
        },
    ) {
        content()
    }
}

/**
 * Count-up number for equipment requirements.
 */
@Composable
fun FoxtroAnimatedCount(
    value: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "foxtroCount",
    )
    Text(
        text = animated.toString(),
        style = style,
        color = color,
        modifier = modifier,
    )
}
