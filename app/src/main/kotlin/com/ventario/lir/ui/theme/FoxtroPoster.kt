package com.ventario.lir.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ventario.lir.data.prefs.FoxtroPoster

/**
 * Full-screen station backdrop. It is intentionally quiet: the operational cards stay
 * readable while the app gains a little depth beyond pure OLED black.
 */
@Composable
fun FoxtroPoster(
    poster: FoxtroPoster,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        when (poster) {
            FoxtroPoster.OLED -> {
                drawRect(Color(0xFF000000))
            }

            FoxtroPoster.MIDNIGHT -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF04070B), Color(0xFF08131E), Color(0xFF050A10)),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VentarioColors.CyanFullLock.copy(alpha = 0.13f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.10f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.86f, size.height * 0.10f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VentarioColors.VioletSpecial.copy(alpha = 0.07f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.08f, size.height * 0.78f),
                        radius = size.minDimension * 0.55f,
                    ),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.08f, size.height * 0.78f),
                )
                val step = size.height / 18f
                for (index in 0..18) {
                    val y = index * step
                    drawLine(
                        color = Color.White.copy(alpha = 0.018f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                }
            }

            FoxtroPoster.TALMA -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF06090D), Color(0xFF0D141A), Color(0xFF080B10)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VentarioColors.AmberAlert.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.18f),
                        radius = size.minDimension * 0.50f,
                    ),
                    radius = size.minDimension * 0.50f,
                    center = Offset(size.width * 0.15f, size.height * 0.18f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VentarioColors.AirFranceBlue.copy(alpha = 0.09f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.72f),
                        radius = size.minDimension * 0.62f,
                    ),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.92f, size.height * 0.72f),
                )
                val gap = 34f
                var x = -size.height
                while (x < size.width) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.022f),
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1.2f,
                    )
                    x += gap
                }
            }
        }
    }
}
