package com.ventario.lir.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.R
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles

/**
 * Talma's italic "T" inside a clean white tile, used as the Foxtro brand mark.
 */
@Composable
fun FoxtroMark(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.brand_talma_t),
            contentDescription = "Talma",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(1.dp),
        )
    }
}

/**
 * Compact global header: Talma T identity, station, and the PEA stand selector.
 * Connectivity lives in Ajustes, so the chat keeps the full width for operations.
 */
@Composable
fun FoxtroTopBar(
    stationLabel: String,
    peaStand: String,
    onEditPeaStand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF05090F), VentarioColors.OledBlack),
                ),
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(VentarioColors.CyanFullLockGlow)
                .border(
                    1.dp,
                    VentarioColors.CyanFullLock.copy(alpha = 0.45f),
                    RoundedCornerShape(10.dp),
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            FoxtroMark(modifier = Modifier.fillMaxWidth())
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "FOXTRO",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = 2.8.sp,
                    ),
                    color = VentarioColors.TextPrimary,
                    maxLines = 1,
                )
            }
            Text(
                text = stationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(VentarioColors.SurfaceDark)
                .border(1.dp, VentarioColors.Hairline, RoundedCornerShape(10.dp))
                .clickable(onClick = onEditPeaStand)
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EditLocationAlt,
                contentDescription = "Posición PEA",
                tint = VentarioColors.CyanFullLock,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (peaStand.isBlank()) "PEA —" else "PEA $peaStand",
                style = MaterialTheme.typography.labelLarge,
                color = if (peaStand.isBlank()) VentarioColors.TextMuted else VentarioColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

enum class FoxtroTab(
    val label: String,
    val icon: ImageVector,
) {
    ANALYZER("Inicio", Icons.Rounded.FlightTakeoff),
    PJ("PJ", Icons.Rounded.Groups),
    HISTORY("Historial", Icons.Rounded.History),
    EQUIPMENT("Equipos", Icons.Rounded.BuildCircle),
    SETTINGS("Ajustes", Icons.Rounded.Tune),
}

/**
 * Five-destination bottom navigation with a single cyan selection language.
 */
@Composable
fun FoxtroBottomBar(
    selectedTab: FoxtroTab,
    historyCount: Int,
    onSelectTab: (FoxtroTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(VentarioColors.OledBlack)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = VentarioColors.Hairline, thickness = 1.dp)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            FoxtroTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) {
                                VentarioColors.CyanFullLock.copy(alpha = 0.10f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) {
                                VentarioColors.CyanFullLock
                            } else {
                                VentarioColors.TextMuted
                            },
                            modifier = Modifier.size(21.dp),
                        )
                        if (tab == FoxtroTab.HISTORY && historyCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(start = 12.dp)
                                    .clip(CircleShape)
                                    .background(VentarioColors.CyanFullLock)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = if (historyCount > 99) "99+" else historyCount.toString(),
                                    style = VentarioTextStyles.TelemetryTag.copy(
                                        fontSize = 8.sp,
                                        lineHeight = 9.sp,
                                    ),
                                    color = VentarioColors.OledBlack,
                                )
                            }
                        }
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (selected) VentarioColors.CyanFullLock else VentarioColors.TextMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
}

/**
 * Section label with optional trailing slot, used across every Foxtro screen.
 */
@Composable
fun FoxtroSectionHeader(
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
            modifier = Modifier.weight(1f, fill = false),
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Rounded square icon tile used by import actions and settings rows.
 */
@Composable
fun FoxtroIconTile(
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(size * 0.30f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize),
        )
    }
}
