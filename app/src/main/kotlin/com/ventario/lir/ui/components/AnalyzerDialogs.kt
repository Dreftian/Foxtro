package com.ventario.lir.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.UldItem
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles

@Composable
fun PasteLirDialog(
    initialText: String = "",
    onDismiss: () -> Unit,
    onAnalyzeText: (String) -> Unit,
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OledCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            containerColor = VentarioColors.SurfaceDark,
            borderColor = VentarioColors.HairlineBright,
            contentPadding = PaddingValues(18.dp),
        ) {
            Text(
                text = "Pegar mensaje LIR / CPM / BRD",
                style = MaterialTheme.typography.titleLarge,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pega el contenido completo de Altéa CPM/LDM, Delta CARGO BRD o Air Canada Offload para calcular el equipo GSE.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                textStyle = VentarioTextStyles.MonoSmall.copy(color = VentarioColors.TextPrimary),
                placeholder = {
                    Text(
                        text = "Ejemplo:\nCPM\nKL743/02.PHBVP\n-11P/PMC22237KL/LIM/760/C...",
                        style = VentarioTextStyles.MonoSmall,
                        color = VentarioColors.TextDim,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VentarioColors.OledBlack,
                    unfocusedContainerColor = VentarioColors.OledBlack,
                    focusedBorderColor = VentarioColors.CyanFullLock,
                    unfocusedBorderColor = VentarioColors.HairlineBright,
                    cursorColor = VentarioColors.CyanFullLock,
                ),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { text = "" }, enabled = text.isNotEmpty()) {
                    Text(text = "Limpiar", color = VentarioColors.TextMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(text = "Cancelar", color = VentarioColors.TextSecondary)
                    }
                    Button(
                        onClick = { onAnalyzeText(text) },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VentarioColors.CyanFullLock,
                            contentColor = VentarioColors.OledBlack,
                        ),
                    ) {
                        Text(text = "Analizar PEA")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeaStandDialog(
    currentStand: String,
    onDismiss: () -> Unit,
    onConfirmStand: (String) -> Unit,
) {
    var stand by remember(currentStand) { mutableStateOf(currentStand) }
    val quickStands = listOf("PEA 101", "PEA 104", "PEA 208", "PEA 212", "PEA 302", "PEA 306", "REMOTO 41")

    Dialog(onDismissRequest = onDismiss) {
        OledCard(
            containerColor = VentarioColors.SurfaceDark,
            borderColor = VentarioColors.HairlineBright,
            contentPadding = PaddingValues(18.dp),
        ) {
            Text(
                text = "Posición PEA (LIM / LAP)",
                style = MaterialTheme.typography.titleMedium,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Asigna la posición de estacionamiento de aeronave para incluirla en los reportes.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = stand,
                onValueChange = { stand = it.uppercase() },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Código de PEA / Stand") },
                textStyle = VentarioTextStyles.MonoCode.copy(color = VentarioColors.TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VentarioColors.OledBlack,
                    unfocusedContainerColor = VentarioColors.OledBlack,
                    focusedBorderColor = VentarioColors.CyanFullLock,
                    unfocusedBorderColor = VentarioColors.HairlineBright,
                    focusedLabelColor = VentarioColors.CyanFullLock,
                    unfocusedLabelColor = VentarioColors.TextMuted,
                ),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickStands.forEach { preset ->
                    val selected = stand.trim().equals(preset, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) VentarioColors.CyanFullLockGlow else VentarioColors.SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) VentarioColors.CyanFullLock else VentarioColors.Hairline,
                        ),
                        onClick = { stand = preset },
                    ) {
                        Text(
                            text = preset,
                            style = VentarioTextStyles.MonoSmall,
                            color = if (selected) VentarioColors.CyanFullLock else VentarioColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancelar", color = VentarioColors.TextMuted)
                }
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Button(
                    onClick = { onConfirmStand(stand.trim()) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VentarioColors.CyanFullLock,
                        contentColor = VentarioColors.OledBlack,
                    ),
                ) {
                    Text(text = "Aplicar")
                }
            }
        }
    }
}

private data class CategoryOverrideOption(
    val category: LoadCategory,
    val title: String,
    val description: String,
    val accent: Color,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UldCategoryOverrideSheet(
    item: UldItem,
    onSelectCategory: (LoadCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = listOf(
        CategoryOverrideOption(
            category = LoadCategory.CARGO,
            title = "Carga (CARGO)",
            description = when {
                item.uldType.isNarrowPallet -> "Asigna 1 Porta Palet c/ seguros (PLA)"
                item.uldType.isLargePallet -> "Asigna 1 Porta Palet estándar (PMC/PAG)"
                else -> "Asigna Porta Palet c/ seguros (emparejado 2× AKE)"
            },
            accent = VentarioColors.CyanFullLock,
        ),
        CategoryOverrideOption(
            category = LoadCategory.BAGGAGE,
            title = "Maletas / Equipaje (BAGGAGE)",
            description = if (item.uldType.isBulk) {
                "Asigna Carreta Bulk"
            } else {
                "Asigna 1 Dolly portacontenedor"
            },
            accent = VentarioColors.EmeraldDolly,
        ),
        CategoryOverrideOption(
            category = LoadCategory.MAIL,
            title = "Correo / Postales (MAIL)",
            description = "Asigna 1 Dolly con etiqueta MAIL / POSTALES",
            accent = VentarioColors.AmberAlert,
        ),
        CategoryOverrideOption(
            category = LoadCategory.MIXED_BULK,
            title = "Bulk Mixto (STROLLER / DOC / GB)",
            description = "Asigna Carreta Bulk de bodega 5/50/51/52",
            accent = VentarioColors.RoseBulk,
        ),
        CategoryOverrideOption(
            category = LoadCategory.EMPTY_ULD,
            title = "ULD Vacío (Reposicionamiento / X)",
            description = "Contenedor o pallet vacío de retorno",
            accent = VentarioColors.TextSecondary,
        ),
        CategoryOverrideOption(
            category = LoadCategory.EMPTY_SLOT,
            title = "Posición Vacía / NIL (0 equipos)",
            description = "Ignorar esta posición en el cálculo GSE",
            accent = VentarioColors.TextMuted,
        ),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VentarioColors.SurfaceDark,
        contentColor = VentarioColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Ajustar categoría · ${item.position} (${item.uldSerial})",
                style = MaterialTheme.typography.titleMedium,
                color = VentarioColors.TextPrimary,
            )
            Text(
                text = "Si el OCR interpretó mal un código, corrige aquí la categoría y Ventario recalculará el equipo PEA al instante.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )

            options.forEach { option ->
                val isCurrent = item.category == option.category
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrent) option.accent.copy(alpha = 0.14f) else VentarioColors.SurfaceElevated,
                        )
                        .border(
                            1.dp,
                            if (isCurrent) option.accent else VentarioColors.Hairline,
                            RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectCategory(option.category) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) option.accent else VentarioColors.TextPrimary,
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = VentarioColors.TextMuted,
                            )
                        }
                        if (isCurrent) {
                            TelemetryBadge(text = "ACTUAL", accentColor = option.accent)
                        }
                    }
                }
            }
        }
    }
}
