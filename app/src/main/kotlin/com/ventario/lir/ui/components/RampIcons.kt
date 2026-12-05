package com.ventario.lir.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioOledTheme

/**
 * Technical schematic vector icon for a Full-Lock Pallet Dolly
 * ("Porta Palet con TODOS los seguros"):
 * Wide roller deck with end stops, towbar, dual axles, and illuminated
 * central + perimeter retractable locking latches required for paired AKE cargo.
 */
@Composable
fun PalletDollyFullLocksIcon(
    modifier: Modifier = Modifier,
    frameColor: Color = VentarioColors.CyanFullLock,
    latchHighlightColor: Color = VentarioColors.AmberAlert,
    rollerColor: Color = VentarioColors.TextSecondary,
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.058f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Chassis roller bed frame
        val deckLeft = w * 0.08f
        val deckTop = h * 0.34f
        val deckWidth = w * 0.68f
        val deckHeight = h * 0.30f
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(deckLeft, deckTop),
            size = Size(deckWidth, deckHeight),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = stroke,
        )

        // Roller cylinders along bed (left & right lanes)
        val rollerY1 = deckTop + deckHeight * 0.32f
        val rollerY2 = deckTop + deckHeight * 0.68f
        listOf(0.18f, 0.30f, 0.54f, 0.66f).forEach { rx ->
            val x = w * rx
            drawLine(
                color = rollerColor.copy(alpha = 0.72f),
                start = Offset(x, rollerY1),
                end = Offset(x, rollerY2),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round,
            )
        }

        // End vertical stops (left & right perimeter latches)
        drawLine(
            color = latchHighlightColor,
            start = Offset(deckLeft, deckTop - h * 0.09f),
            end = Offset(deckLeft, deckTop + h * 0.06f),
            strokeWidth = w * 0.068f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = latchHighlightColor,
            start = Offset(deckLeft + deckWidth, deckTop - h * 0.09f),
            end = Offset(deckLeft + deckWidth, deckTop + h * 0.06f),
            strokeWidth = w * 0.068f,
            cap = StrokeCap.Round,
        )

        // Highlighted CENTER foldable latches (2x AKE locking stops)
        val centerX = deckLeft + deckWidth * 0.50f
        val latchTop = deckTop - h * 0.13f
        val latchBottom = deckTop + deckHeight * 0.42f
        // Twin bright center latch teeth
        drawRoundRect(
            color = latchHighlightColor,
            topLeft = Offset(centerX - w * 0.075f, latchTop),
            size = Size(w * 0.062f, latchBottom - latchTop),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(centerX + w * 0.015f, latchTop),
            size = Size(w * 0.062f, latchBottom - latchTop),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )

        // Towbar (front hitch on right side)
        val hitchBaseX = deckLeft + deckWidth
        val hitchY = deckTop + deckHeight * 0.72f
        drawLine(
            color = frameColor,
            start = Offset(hitchBaseX, hitchY),
            end = Offset(w * 0.92f, hitchY + h * 0.05f),
            strokeWidth = w * 0.058f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = frameColor,
            radius = w * 0.045f,
            center = Offset(w * 0.93f, hitchY + h * 0.05f),
            style = thinStroke,
        )

        // Heavy-duty caster wheels
        val wheelY = deckTop + deckHeight + h * 0.11f
        val wheelRadius = w * 0.085f
        listOf(deckLeft + w * 0.13f, deckLeft + deckWidth - w * 0.13f).forEach { wx ->
            drawCircle(
                color = frameColor,
                radius = wheelRadius,
                center = Offset(wx, wheelY),
                style = stroke,
            )
            drawCircle(
                color = rollerColor,
                radius = wheelRadius * 0.35f,
                center = Offset(wx, wheelY),
            )
        }
    }
}

/**
 * Technical schematic vector icon for a Standard Pallet Dolly
 * ("Porta Palet estándar"):
 * Roller platform with end perimeter stops only — dashed empty center lock bays
 * indicating that paired AKE cargo is prohibited.
 */
@Composable
fun PalletDollyStandardIcon(
    modifier: Modifier = Modifier,
    frameColor: Color = VentarioColors.AmberAlert,
    mutedColor: Color = VentarioColors.TextDim,
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dashStroke = Stroke(
            width = w * 0.045f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.06f, w * 0.05f), 0f),
        )

        val deckLeft = w * 0.08f
        val deckTop = h * 0.34f
        val deckWidth = w * 0.68f
        val deckHeight = h * 0.30f

        drawRoundRect(
            color = frameColor,
            topLeft = Offset(deckLeft, deckTop),
            size = Size(deckWidth, deckHeight),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = stroke,
        )

        // Rollers
        val rollerY1 = deckTop + deckHeight * 0.32f
        val rollerY2 = deckTop + deckHeight * 0.68f
        listOf(0.20f, 0.33f, 0.51f, 0.64f).forEach { rx ->
            drawLine(
                color = mutedColor,
                start = Offset(w * rx, rollerY1),
                end = Offset(w * rx, rollerY2),
                strokeWidth = w * 0.042f,
                cap = StrokeCap.Round,
            )
        }

        // Only perimeter end stops (no central latches)
        drawLine(
            color = frameColor,
            start = Offset(deckLeft, deckTop - h * 0.08f),
            end = Offset(deckLeft, deckTop + h * 0.04f),
            strokeWidth = w * 0.062f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = frameColor,
            start = Offset(deckLeft + deckWidth, deckTop - h * 0.08f),
            end = Offset(deckLeft + deckWidth, deckTop + h * 0.04f),
            strokeWidth = w * 0.062f,
            cap = StrokeCap.Round,
        )

        // Dashed outline showing missing central locks
        val centerX = deckLeft + deckWidth * 0.50f
        drawRect(
            color = mutedColor,
            topLeft = Offset(centerX - w * 0.06f, deckTop - h * 0.11f),
            size = Size(w * 0.12f, h * 0.12f),
            style = dashStroke,
        )

        // Towbar
        val hitchY = deckTop + deckHeight * 0.72f
        drawLine(
            color = frameColor,
            start = Offset(deckLeft + deckWidth, hitchY),
            end = Offset(w * 0.92f, hitchY + h * 0.05f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
        )

        // Wheels
        val wheelY = deckTop + deckHeight + h * 0.11f
        val wheelRadius = w * 0.085f
        listOf(deckLeft + w * 0.13f, deckLeft + deckWidth - w * 0.13f).forEach { wx ->
            drawCircle(
                color = frameColor,
                radius = wheelRadius,
                center = Offset(wx, wheelY),
                style = stroke,
            )
        }
    }
}

/**
 * Technical schematic vector icon for an LD3/AKE Container Turntable Dolly
 * ("Dolly Portacontenedor"):
 * Compact turntable base with chamfered LD3 container profile and towbar.
 */
@Composable
fun ContainerDollyIcon(
    modifier: Modifier = Modifier,
    accentColor: Color = VentarioColors.EmeraldDolly,
    containerTint: Color = VentarioColors.TextSecondary,
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.058f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // LD3 (AKE) chamfered container silhouette sitting on turntable
        val uldPath = Path().apply {
            moveTo(w * 0.22f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.58f)
            lineTo(w * 0.22f, h * 0.58f)
            close()
        }
        drawPath(
            path = uldPath,
            color = containerTint.copy(alpha = 0.18f),
        )
        drawPath(
            path = uldPath,
            color = containerTint,
            style = Stroke(width = w * 0.048f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Turntable base deck
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w * 0.14f, h * 0.58f),
            size = Size(w * 0.58f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            style = stroke,
        )

        // Turntable swivel ring indicator
        drawLine(
            color = accentColor.copy(alpha = 0.7f),
            start = Offset(w * 0.30f, h * 0.645f),
            end = Offset(w * 0.56f, h * 0.645f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round,
        )

        // Towbar on right
        drawLine(
            color = accentColor,
            start = Offset(w * 0.72f, h * 0.66f),
            end = Offset(w * 0.92f, h * 0.74f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = accentColor,
            radius = w * 0.042f,
            center = Offset(w * 0.93f, h * 0.74f),
            style = Stroke(width = w * 0.042f),
        )

        // Dual casters
        val wheelY = h * 0.81f
        val wheelR = w * 0.082f
        listOf(w * 0.25f, w * 0.60f).forEach { wx ->
            drawCircle(
                color = accentColor,
                radius = wheelR,
                center = Offset(wx, wheelY),
                style = stroke,
            )
            drawCircle(
                color = containerTint,
                radius = wheelR * 0.34f,
                center = Offset(wx, wheelY),
            )
        }
    }
}

/**
 * Technical schematic vector icon for a Bulk Baggage Cart
 * ("Carreta para el Bulk"):
 * Enclosed-rail baggage cart with safety side slats, canopy frame, and towbar.
 */
@Composable
fun BulkCartIcon(
    modifier: Modifier = Modifier,
    accentColor: Color = VentarioColors.RoseBulk,
    railColor: Color = VentarioColors.TextSecondary,
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.056f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = w * 0.040f, cap = StrokeCap.Round)

        // Upper canopy / cage outline
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.60f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = stroke,
        )

        // Safety cage vertical & horizontal rails
        listOf(0.28f, 0.42f, 0.56f).forEach { rx ->
            drawLine(
                color = railColor.copy(alpha = 0.75f),
                start = Offset(w * rx, h * 0.24f),
                end = Offset(w * rx, h * 0.64f),
                strokeWidth = w * 0.036f,
            )
        }
        drawLine(
            color = accentColor.copy(alpha = 0.85f),
            start = Offset(w * 0.12f, h * 0.48f),
            end = Offset(w * 0.72f, h * 0.48f),
            strokeWidth = w * 0.042f,
        )

        // Heavy lower sill
        drawLine(
            color = accentColor,
            start = Offset(w * 0.10f, h * 0.68f),
            end = Offset(w * 0.74f, h * 0.68f),
            strokeWidth = w * 0.062f,
            cap = StrokeCap.Round,
        )

        // Towbar
        drawLine(
            color = accentColor,
            start = Offset(w * 0.74f, h * 0.68f),
            end = Offset(w * 0.92f, h * 0.75f),
            strokeWidth = w * 0.054f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = accentColor,
            radius = w * 0.04f,
            center = Offset(w * 0.93f, h * 0.75f),
            style = thinStroke,
        )

        // Wheels
        val wheelY = h * 0.81f
        val wheelR = w * 0.08f
        listOf(w * 0.24f, w * 0.60f).forEach { wx ->
            drawCircle(
                color = accentColor,
                radius = wheelR,
                center = Offset(wx, wheelY),
                style = stroke,
            )
        }
    }
}

/**
 * Technical schematic top-down widebody aircraft & PEA stand nose-arc icon.
 */
@Composable
fun PeaAircraftIcon(
    modifier: Modifier = Modifier,
    aircraftColor: Color = VentarioColors.CyanFullLock,
    standGuideColor: Color = VentarioColors.HairlineBright,
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height

        // PEA stand bay arc & center T-stop line
        drawArc(
            color = standGuideColor,
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.06f),
            size = Size(w * 0.84f, h * 0.42f),
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round),
        )
        drawLine(
            color = standGuideColor,
            start = Offset(w * 0.50f, h * 0.06f),
            end = Offset(w * 0.50f, h * 0.16f),
            strokeWidth = w * 0.042f,
            cap = StrokeCap.Round,
        )

        // Aircraft top-down fuselage + swept wings + tailplane
        val jetPath = Path().apply {
            // Nose
            moveTo(w * 0.50f, h * 0.17f)
            // Right forward fuselage to wing root
            lineTo(w * 0.56f, h * 0.34f)
            // Right swept wing
            lineTo(w * 0.90f, h * 0.56f)
            lineTo(w * 0.88f, h * 0.64f)
            lineTo(w * 0.56f, h * 0.52f)
            // Right aft fuselage to tailplane
            lineTo(w * 0.54f, h * 0.76f)
            lineTo(w * 0.70f, h * 0.87f)
            lineTo(w * 0.68f, h * 0.92f)
            lineTo(w * 0.50f, h * 0.86f)
            // Left tailplane
            lineTo(w * 0.32f, h * 0.92f)
            lineTo(w * 0.30f, h * 0.87f)
            lineTo(w * 0.46f, h * 0.76f)
            // Left swept wing
            lineTo(w * 0.44f, h * 0.52f)
            lineTo(w * 0.12f, h * 0.64f)
            lineTo(w * 0.10f, h * 0.56f)
            lineTo(w * 0.44f, h * 0.34f)
            close()
        }
        drawPath(path = jetPath, color = aircraftColor.copy(alpha = 0.22f))
        drawPath(
            path = jetPath,
            color = aircraftColor,
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun RampIconsPreview() {
    VentarioOledTheme {
        Row(
            modifier = Modifier
                .background(VentarioColors.OledBlack)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PalletDollyFullLocksIcon()
            PalletDollyStandardIcon()
            ContainerDollyIcon()
            BulkCartIcon()
            PeaAircraftIcon()
        }
    }
}
