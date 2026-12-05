package com.ventario.lir.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioEaseOut
import com.ventario.lir.ui.theme.VentarioTextStyles

/**
 * Pure OLED surface container with a 1.dp hairline border and subtle press feedback when clickable.
 */
@Composable
fun OledCard(
    modifier: Modifier = Modifier,
    containerColor: Color = VentarioColors.SurfaceDark,
    borderColor: Color = VentarioColors.Hairline,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.985f else 1f,
            animationSpec = tween(durationMillis = 140, easing = VentarioEaseOut),
            label = "oledCardScale",
        )
        Surface(
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            onClick = onClick,
            interactionSource = interactionSource,
            content = body,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            content = body,
        )
    }
}

/**
 * High-contrast telemetry pill used for ramp alerts, SHC codes, and ULD classification tags.
 */
@Composable
fun TelemetryBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    backgroundColor: Color = accentColor.copy(alpha = 0.14f),
    borderAlpha: Float = 0.45f,
    monospace: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .border(1.dp, accentColor.copy(alpha = borderAlpha), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = if (monospace) VentarioTextStyles.MonoSmall else VentarioTextStyles.TelemetryTag,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionEyebrowHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title.uppercase(),
            style = VentarioTextStyles.SectionEyebrow,
            color = VentarioColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/**
 * Live Offline / Online readiness badge shown in the top ramp telemetry bar.
 */
@Composable
fun ConnectivityStatusPill(
    isOnline: Boolean,
    transportLabel: String,
    modifier: Modifier = Modifier,
) {
    val dotColor = if (isOnline) VentarioColors.CyanFullLock else VentarioColors.EmeraldDolly
    val textColor = if (isOnline) VentarioColors.CyanFullLock else VentarioColors.EmeraldDolly
    val label = if (isOnline) {
        "En línea · $transportLabel"
    } else {
        "Sin conexión"
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(dotColor.copy(alpha = 0.12f))
            .border(1.dp, dotColor.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Touch-friendly GSE stock stepper for PEA inventory configuration.
 */
@Composable
fun InventoryStepperRow(
    title: String,
    subtitle: String,
    count: Int?,
    accentColor: Color,
    icon: @Composable () -> Unit,
    onCountChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    OledCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = if (count != null) accentColor.copy(alpha = 0.35f) else VentarioColors.Hairline,
        contentPadding = PaddingValues(13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (count == null) {
                    "Sin límite · toca S/L o +"
                } else {
                    "Stock en PEA: $count u."
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (count == null) VentarioColors.TextDim else accentColor.copy(alpha = 0.85f),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                StepperIconButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Disminuir $title",
                    enabled = count != null && count > 0,
                    onClick = {
                        val current = count ?: 0
                        if (current <= 0) {
                            onCountChange(null)
                        } else {
                            onCountChange(current - 1)
                        }
                    },
                    size = 30.dp,
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(VentarioColors.SurfaceElevated)
                        .border(1.dp, VentarioColors.HairlineBright, RoundedCornerShape(9.dp))
                        .clickable {
                            onCountChange(if (count == null) 0 else null)
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = count?.toString() ?: "S/L",
                        style = VentarioTextStyles.MonoCode.copy(fontWeight = FontWeight.Bold),
                        color = if (count != null) accentColor else VentarioColors.TextMuted,
                    )
                }
                StepperIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Aumentar $title",
                    enabled = true,
                    onClick = {
                        onCountChange((count ?: 0) + 1)
                    },
                    size = 30.dp,
                )
            }
        }
    }
}

@Composable
private fun StepperIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    size: Dp = 36.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (enabled) VentarioColors.SurfaceElevated else VentarioColors.SurfaceDark,
            )
            .border(
                1.dp,
                if (enabled) VentarioColors.HairlineBright else VentarioColors.HairlineSubtle,
                RoundedCornerShape(10.dp),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) VentarioColors.TextPrimary else VentarioColors.TextDim,
            modifier = Modifier.size(18.dp),
        )
    }
}
