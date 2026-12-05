package com.ventario.lir.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.ui.components.BulkCartIcon
import com.ventario.lir.ui.components.ContainerDollyIcon
import com.ventario.lir.ui.components.ManualGuideSection
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.PalletDollyFullLocksIcon
import com.ventario.lir.ui.components.PalletDollyStandardIcon
import com.ventario.lir.ui.components.SectionEyebrowHeader
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioOledTheme
import com.ventario.lir.ui.theme.VentarioTextStyles

/**
 * Tab 3: platform stock and the Talma / LAP visual manual, split into two focused views.
 */
@Composable
fun EquipmentGuideScreen(
    fullLockAvailable: Int?,
    standardAvailable: Int?,
    containerDolliesAvailable: Int?,
    bulkCartsAvailable: Int?,
    dedicateMailDolly: Boolean,
    stationLabel: String,
    supervisorName: String,
    onSaveInventory: (
        fullLock: Int?,
        standard: Int?,
        containerDollies: Int?,
        bulkCarts: Int?,
        dedicateMail: Boolean,
        station: String,
        supervisor: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var localFullLock by remember(fullLockAvailable) { mutableStateOf(fullLockAvailable) }
    var localStandard by remember(standardAvailable) { mutableStateOf(standardAvailable) }
    var localContainerDollies by remember(containerDolliesAvailable) { mutableStateOf(containerDolliesAvailable) }
    var localBulkCarts by remember(bulkCartsAvailable) { mutableStateOf(bulkCartsAvailable) }
    var localDedicateMail by remember(dedicateMailDolly) { mutableStateOf(dedicateMailDolly) }
    var localStation by remember(stationLabel) { mutableStateOf(stationLabel) }
    var localSupervisor by remember(supervisorName) { mutableStateOf(supervisorName) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val hasChanges = localFullLock != fullLockAvailable ||
        localStandard != standardAvailable ||
        localContainerDollies != containerDolliesAvailable ||
        localBulkCarts != bulkCartsAvailable ||
        localDedicateMail != dedicateMailDolly ||
        localStation != stationLabel ||
        localSupervisor != supervisorName

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(
                text = "Equipos y guía",
                style = MaterialTheme.typography.headlineSmall,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Stock GSE, identidad de estación y manual operativo Talma / LAP LIM.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
        }

        EquipmentTabRow(
            selectedTab = selectedTab,
            onSelect = { selectedTab = it },
            hasStockChanges = hasChanges,
        )

        if (selectedTab == 0) {
            SectionEyebrowHeader(title = "Inventario de plataforma (PEA)")

            Text(
                text = "PMC/PAG completos → estándar. PLA y pares AKE/AKY de carga → full-lock. " +
                    "Nunca estándar para AKE/AKY ni PLA.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )

            BoxWithConstraints {
                val twoColumns = maxWidth >= 300.dp
                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StockTile(
                                title = "Full-lock",
                                subtitle = "PLA + AKE/AKY",
                                count = localFullLock,
                                accent = VentarioColors.CyanFullLock,
                                icon = { PalletDollyFullLocksIcon(modifier = Modifier.size(28.dp)) },
                                onCountChange = { localFullLock = it },
                                modifier = Modifier.weight(1f),
                            )
                            StockTile(
                                title = "Estándar",
                                subtitle = "PMC/PAG",
                                count = localStandard,
                                accent = VentarioColors.AmberAlert,
                                icon = { PalletDollyStandardIcon(modifier = Modifier.size(28.dp)) },
                                onCountChange = { localStandard = it },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StockTile(
                                title = "Dollys LD3",
                                subtitle = "Maletas / correo",
                                count = localContainerDollies,
                                accent = VentarioColors.EmeraldDolly,
                                icon = { ContainerDollyIcon(modifier = Modifier.size(28.dp)) },
                                onCountChange = { localContainerDollies = it },
                                modifier = Modifier.weight(1f),
                            )
                            StockTile(
                                title = "Carretas",
                                subtitle = "Bodega 5/50/51/52",
                                count = localBulkCarts,
                                accent = VentarioColors.RoseBulk,
                                icon = { BulkCartIcon(modifier = Modifier.size(28.dp)) },
                                onCountChange = { localBulkCarts = it },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StockTile(
                            title = "Full-lock",
                            subtitle = "PLA + pares AKE/AKY de carga",
                            count = localFullLock,
                            accent = VentarioColors.CyanFullLock,
                            icon = { PalletDollyFullLocksIcon(modifier = Modifier.size(28.dp)) },
                            onCountChange = { localFullLock = it },
                        )
                        StockTile(
                            title = "Estándar",
                            subtitle = "PMC/PAG completos",
                            count = localStandard,
                            accent = VentarioColors.AmberAlert,
                            icon = { PalletDollyStandardIcon(modifier = Modifier.size(28.dp)) },
                            onCountChange = { localStandard = it },
                        )
                        StockTile(
                            title = "Dollys LD3",
                            subtitle = "Maletas, correo y contenedores",
                            count = localContainerDollies,
                            accent = VentarioColors.EmeraldDolly,
                            icon = { ContainerDollyIcon(modifier = Modifier.size(28.dp)) },
                            onCountChange = { localContainerDollies = it },
                        )
                        StockTile(
                            title = "Carretas",
                            subtitle = "Bodega 5/50/51/52",
                            count = localBulkCarts,
                            accent = VentarioColors.RoseBulk,
                            icon = { BulkCartIcon(modifier = Modifier.size(28.dp)) },
                            onCountChange = { localBulkCarts = it },
                        )
                    }
                }
            }

            OledCard(
                containerColor = VentarioColors.SurfaceDark,
                borderColor = if (localDedicateMail) {
                    VentarioColors.AmberAlert.copy(alpha = 0.5f)
                } else {
                    VentarioColors.Hairline
                },
                contentPadding = PaddingValues(12.dp),
                onClick = { localDedicateMail = !localDedicateMail },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dolly dedicado para correo",
                            style = MaterialTheme.typography.titleSmall,
                            color = VentarioColors.TextPrimary,
                        )
                        Text(
                            text = "M / POSTALES · mantiene el total, separa el despacho postal",
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.TextMuted,
                            maxLines = 2,
                        )
                    }
                    Switch(
                        checked = localDedicateMail,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VentarioColors.OledBlack,
                            checkedTrackColor = VentarioColors.AmberAlert,
                            uncheckedThumbColor = VentarioColors.TextSecondary,
                            uncheckedTrackColor = VentarioColors.SurfaceElevated,
                            uncheckedBorderColor = VentarioColors.HairlineBright,
                        ),
                    )
                }
            }

            OledCard(
                containerColor = VentarioColors.SurfaceDark,
                borderColor = VentarioColors.Hairline,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = "Estación y responsable",
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = localStation,
                    onValueChange = { localStation = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Estación / Operador") },
                    colors = foxtroFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = localSupervisor,
                    onValueChange = { localSupervisor = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Supervisor / Líder de Rampa") },
                    placeholder = { Text("Ej. J. Pérez — Turno Noche") },
                    colors = foxtroFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        localFullLock = null
                        localStandard = null
                        localContainerDollies = null
                        localBulkCarts = null
                        localDedicateMail = false
                        onSaveInventory(
                            null,
                            null,
                            null,
                            null,
                            false,
                            localStation.ifBlank { "LIM · Talma / LAP" },
                            localSupervisor.trim(),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = VentarioColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Sin límites", color = VentarioColors.TextSecondary)
                }

                Button(
                    onClick = {
                        onSaveInventory(
                            localFullLock,
                            localStandard,
                            localContainerDollies,
                            localBulkCarts,
                            localDedicateMail,
                            localStation.ifBlank { "LIM · Talma / LAP" },
                            localSupervisor.trim(),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasChanges) {
                            VentarioColors.CyanFullLock
                        } else {
                            VentarioColors.SurfaceInteractive
                        },
                        contentColor = if (hasChanges) {
                            VentarioColors.OledBlack
                        } else {
                            VentarioColors.TextPrimary
                        },
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (hasChanges) "Guardar stock" else "Stock guardado")
                }
            }
        } else {
            ManualGuideSection()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EquipmentTabRow(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    hasStockChanges: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VentarioColors.SurfaceDark)
            .border(1.dp, VentarioColors.Hairline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        EquipmentTab(
            label = if (hasStockChanges) "Stock · sin guardar" else "Stock",
            selected = selectedTab == 0,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(0) },
        )
        EquipmentTab(
            label = "Manual",
            selected = selectedTab == 1,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(1) },
        )
    }
}

@Composable
private fun EquipmentTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) VentarioColors.CyanFullLock.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) VentarioColors.CyanFullLock else VentarioColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StockTile(
    title: String,
    subtitle: String,
    count: Int?,
    accent: androidx.compose.ui.graphics.Color,
    icon: @Composable () -> Unit,
    onCountChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    OledCard(
        modifier = modifier.heightIn(min = 128.dp),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = if (count != null) accent.copy(alpha = 0.35f) else VentarioColors.Hairline,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    icon()
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = count?.toString() ?: "∞",
                    style = VentarioTextStyles.MonoSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StockStepButton(
                    label = "−",
                    enabled = count != null && count > 0,
                    onClick = {
                        val current = count ?: 0
                        onCountChange(if (current <= 1) null else current - 1)
                    },
                )
                StockStepButton(
                    label = "S/L",
                    enabled = count != null,
                    accent = accent,
                    onClick = { onCountChange(null) },
                )
                StockStepButton(
                    label = "+",
                    enabled = true,
                    onClick = { onCountChange((count ?: 0) + 1) },
                )
            }
        }
    }
}

@Composable
private fun StockStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    accent: androidx.compose.ui.graphics.Color = VentarioColors.TextPrimary,
) {
    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) VentarioColors.SurfaceElevated else VentarioColors.SurfaceDark)
            .border(
                1.dp,
                if (enabled) VentarioColors.HairlineBright else VentarioColors.HairlineSubtle,
                RoundedCornerShape(8.dp),
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) accent else VentarioColors.TextDim,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun foxtroFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = VentarioColors.OledBlack,
    unfocusedContainerColor = VentarioColors.OledBlack,
    focusedBorderColor = VentarioColors.CyanFullLock,
    unfocusedBorderColor = VentarioColors.HairlineBright,
    focusedTextColor = VentarioColors.TextPrimary,
    unfocusedTextColor = VentarioColors.TextPrimary,
    focusedLabelColor = VentarioColors.CyanFullLock,
    unfocusedLabelColor = VentarioColors.TextMuted,
)

@Preview(showBackground = true, backgroundColor = 0xFF000000, heightDp = 900)
@Composable
private fun EquipmentGuidePreview() {
    VentarioOledTheme {
        EquipmentGuideScreen(
            fullLockAvailable = 8,
            standardAvailable = 3,
            containerDolliesAvailable = 18,
            bulkCartsAvailable = 2,
            dedicateMailDolly = true,
            stationLabel = "LIM · Talma / LAP",
            supervisorName = "Supervisor PEA",
            onSaveInventory = { _, _, _, _, _, _, _ -> },
        )
    }
}
