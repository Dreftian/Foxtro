package com.ventario.lir.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ventario.lir.data.ai.AiKeyTester
import com.ventario.lir.data.ai.AiModelCatalog
import com.ventario.lir.data.network.ConnectivityState
import com.ventario.lir.data.prefs.AiProvider
import com.ventario.lir.data.prefs.FoxtroSettings
import com.ventario.lir.data.prefs.FoxtroPoster
import com.ventario.lir.data.prefs.FoxtroTextSize
import com.ventario.lir.data.update.GITHUB_OWNER
import com.ventario.lir.data.update.GITHUB_REPO
import com.ventario.lir.data.update.UpdateCheckResult
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.components.FoxtroIconTile
import com.ventario.lir.ui.components.FoxtroMark
import com.ventario.lir.ui.components.FoxtroSectionHeader
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.AirlineLogoBadge
import com.ventario.lir.ui.components.TelemetryBadge
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Tab 4: operation toggles, app information, supported airline formats and privacy.
 */
@Composable
fun SettingsScreen(
    settings: FoxtroSettings,
    connectivityLabel: String,
    connectivity: ConnectivityState,
    historyCount: Int,
    versionName: String,
    versionCode: Int = 1,
    checkingUpdate: Boolean = false,
    updateCheckResult: UpdateCheckResult? = null,
    downloadingUpdate: Boolean = false,
    downloadProgress: Float = 0f,
    hasGitHubToken: Boolean = false,
    onCheckUpdates: () -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    onSaveGitHubToken: (String) -> Unit = {},
    onClearGitHubToken: () -> Unit = {},
    onOpenGitHubReleases: () -> Unit = {},
    onAutoSaveChange: (Boolean) -> Unit,
    onConfirmDeleteChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onShowSamplesChange: (Boolean) -> Unit,
    onTextSizeChange: (FoxtroTextSize) -> Unit = {},
    onPosterChange: (FoxtroPoster) -> Unit = {},
    aiKeys: Map<AiProvider, String?> = emptyMap(),
    aiModels: Map<AiProvider, AiModelCatalog> = emptyMap(),
    aiSelectedModels: Map<AiProvider, String> = emptyMap(),
    aiModelLoading: Set<AiProvider> = emptySet(),
    aiModelErrors: Map<AiProvider, String> = emptyMap(),
    onSaveAiKey: (AiProvider, String) -> Unit = { _, _ -> },
    onDeleteAiKey: (AiProvider) -> Unit = {},
    onTestSavedAiKey: (AiProvider) -> Unit = {},
    onDetectAiModels: (AiProvider) -> Unit = {},
    onSelectAiModel: (AiProvider, String) -> Unit = { _, _ -> },
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAi by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxHeight()
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Ajustes",
                        style = MaterialTheme.typography.headlineSmall,
                        color = VentarioColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Preferencias de operación, información y compatibilidad de Foxtro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.TextMuted,
                    )
                }
            }

            item { FoxtroSectionHeader(title = "Conexión") }

            item {
                ConnectionCard(
                    connectivityLabel = connectivityLabel,
                    connectivity = connectivity,
                )
            }

            item { FoxtroSectionHeader(title = "Actualizaciones desde GitHub") }

            item {
                GitHubUpdatesCard(
                    versionName = versionName,
                    versionCode = versionCode,
                    checkingUpdate = checkingUpdate,
                    updateCheckResult = updateCheckResult,
                    downloadingUpdate = downloadingUpdate,
                    downloadProgress = downloadProgress,
                    hasGitHubToken = hasGitHubToken,
                    onCheckUpdates = onCheckUpdates,
                    onDownloadAndInstall = onDownloadAndInstallUpdate,
                    onSaveToken = onSaveGitHubToken,
                    onClearToken = onClearGitHubToken,
                    onOpenReleases = onOpenGitHubReleases,
                )
            }

            item { FoxtroSectionHeader(title = "Apariencia") }

            item {
                AppearanceCard(
                    textSize = settings.textSize,
                    poster = settings.poster,
                    onTextSizeChange = onTextSizeChange,
                    onPosterChange = onPosterChange,
                )
            }

            item { FoxtroSectionHeader(title = "Operación") }

            item {
                SettingToggleGrid(
                    settings = settings,
                    onAutoSaveChange = onAutoSaveChange,
                    onConfirmDeleteChange = onConfirmDeleteChange,
                    onKeepScreenOnChange = onKeepScreenOnChange,
                    onHapticsChange = onHapticsChange,
                )
            }

            item {
                OledCard(
                    containerColor = VentarioColors.SurfaceDark,
                    borderColor = VentarioColors.Hairline,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.MenuBook,
                        accent = VentarioColors.AmberAlert,
                        title = "Mostrar vuelos de prueba",
                        subtitle = "Muestra AC0088, KL743, AF500 y DL0151 en el chat.",
                        checked = settings.showSamplesOnHome,
                        onCheckedChange = onShowSamplesChange,
                    )
                }
            }

            item {
                CollapsibleSectionHeader(
                    title = "Asistente IA · opcional",
                    summary = aiKeysSummary(aiKeys),
                    icon = Icons.Rounded.AutoAwesome,
                    accent = VentarioColors.VioletSpecial,
                    expanded = showAi,
                    onClick = { showAi = !showAi },
                )
            }

            if (showAi) {
                item {
                    AiKeysCard(
                        aiKeys = aiKeys,
                        aiModels = aiModels,
                        aiSelectedModels = aiSelectedModels,
                        aiModelLoading = aiModelLoading,
                        aiModelErrors = aiModelErrors,
                        onSaveAiKey = onSaveAiKey,
                        onDeleteAiKey = onDeleteAiKey,
                        onTestSavedAiKey = onTestSavedAiKey,
                        onDetectAiModels = onDetectAiModels,
                        onSelectAiModel = onSelectAiModel,
                    )
                }
            }

            item {
                CollapsibleSectionHeader(
                    title = "Información y compatibilidad",
                    summary = "v$versionName · $historyCount informes · Talma / LAP LIM",
                    icon = Icons.Rounded.MenuBook,
                    accent = VentarioColors.CyanFullLock,
                    expanded = showInfo,
                    onClick = { showInfo = !showInfo },
                )
            }

            if (showInfo) {
                item {
                    AboutCard(
                        versionName = versionName,
                        historyCount = historyCount,
                    )
                }

                item { CompatibilityCard() }

                item {
                    OledCard(
                        containerColor = VentarioColors.SurfaceDark,
                        borderColor = VentarioColors.Hairline,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = "Todo se procesa en el teléfono",
                            style = MaterialTheme.typography.titleSmall,
                            color = VentarioColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Los LIR, CPM, LDM, descargas y fotos nunca se suben a un servidor. " +
                                "El historial y el inventario se guardan localmente en el dispositivo. " +
                                "Sin cuentas, sin anuncios y sin rastreo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.TextMuted,
                        )
                    }
                }
            }

            item {
                CreatorCreditCard()
            }

            item {
                OutlinedButton(
                    onClick = onResetSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                    contentPadding = PaddingValues(vertical = 11.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = VentarioColors.TextSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Restablecer preferencias",
                        style = MaterialTheme.typography.labelLarge,
                        color = VentarioColors.TextSecondary,
                    )
                }
            }

            item {
                Text(
                    text = "FOXTRO · v$versionName · Creado por: Dreftian · Talma / LAP · LIM",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    textSize: FoxtroTextSize,
    poster: FoxtroPoster,
    onTextSizeChange: (FoxtroTextSize) -> Unit,
    onPosterChange: (FoxtroPoster) -> Unit,
) {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = "Tamaño de texto",
            style = MaterialTheme.typography.titleSmall,
            color = VentarioColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(7.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            maxItemsInEachRow = 2,
        ) {
            FoxtroTextSize.entries.forEach { option ->
                AppearanceChoice(
                    label = option.label,
                    selected = option == textSize,
                    onClick = { onTextSizeChange(option) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Póster de fondo",
            style = MaterialTheme.typography.titleSmall,
            color = VentarioColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(7.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            FoxtroPoster.entries.forEach { option ->
                AppearanceChoice(
                    label = option.label,
                    selected = option == poster,
                    onClick = { onPosterChange(option) },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = poster.description,
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextDim,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "El tamaño de letra y el póster se aplican a toda la app; también a este panel.",
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextMuted,
        )
    }
}

@Composable
private fun AppearanceChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) {
            VentarioColors.CyanFullLock.copy(alpha = 0.16f)
        } else {
            VentarioColors.SurfaceElevated
        },
        border = BorderStroke(
            1.dp,
            if (selected) VentarioColors.CyanFullLock.copy(alpha = 0.55f) else VentarioColors.HairlineBright,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) VentarioColors.CyanFullLock else VentarioColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun SettingToggleGrid(
    settings: FoxtroSettings,
    onAutoSaveChange: (Boolean) -> Unit,
    onConfirmDeleteChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
) {
    BoxWithConstraints {
        val twoColumns = maxWidth >= 300.dp
        if (twoColumns) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SettingToggleTile(
                        icon = Icons.Rounded.Save,
                        accent = VentarioColors.CyanFullLock,
                        title = "Auto-guardar",
                        subtitle = "Al terminar",
                        checked = settings.autoSaveReports,
                        onCheckedChange = onAutoSaveChange,
                        modifier = Modifier.weight(1f),
                    )
                    SettingToggleTile(
                        icon = Icons.Rounded.DeleteOutline,
                        accent = VentarioColors.CriticalRed,
                        title = "Confirmar borrado",
                        subtitle = "Antes de eliminar",
                        checked = settings.confirmDelete,
                        onCheckedChange = onConfirmDeleteChange,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SettingToggleTile(
                        icon = Icons.Rounded.Brightness6,
                        accent = VentarioColors.EmeraldDolly,
                        title = "Pantalla activa",
                        subtitle = "Evita bloqueo",
                        checked = settings.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                        modifier = Modifier.weight(1f),
                    )
                    SettingToggleTile(
                        icon = Icons.Rounded.Vibration,
                        accent = VentarioColors.VioletSpecial,
                        title = "Háptica",
                        subtitle = "Vibra al listo",
                        checked = settings.hapticFeedback,
                        onCheckedChange = onHapticsChange,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingToggleTile(
                    icon = Icons.Rounded.Save,
                    accent = VentarioColors.CyanFullLock,
                    title = "Auto-guardar",
                    subtitle = "Al terminar",
                    checked = settings.autoSaveReports,
                    onCheckedChange = onAutoSaveChange,
                )
                SettingToggleTile(
                    icon = Icons.Rounded.DeleteOutline,
                    accent = VentarioColors.CriticalRed,
                    title = "Confirmar borrado",
                    subtitle = "Antes de eliminar",
                    checked = settings.confirmDelete,
                    onCheckedChange = onConfirmDeleteChange,
                )
                SettingToggleTile(
                    icon = Icons.Rounded.Brightness6,
                    accent = VentarioColors.EmeraldDolly,
                    title = "Pantalla activa",
                    subtitle = "Evita bloqueo",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                )
                SettingToggleTile(
                    icon = Icons.Rounded.Vibration,
                    accent = VentarioColors.VioletSpecial,
                    title = "Háptica",
                    subtitle = "Vibra al listo",
                    checked = settings.hapticFeedback,
                    onCheckedChange = onHapticsChange,
                )
            }
        }
    }
}

@Composable
private fun SettingToggleTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    OledCard(
        modifier = modifier.heightIn(min = 112.dp),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = if (checked) accent.copy(alpha = 0.40f) else VentarioColors.Hairline,
        contentPadding = PaddingValues(12.dp),
        onClick = { onCheckedChange(!checked) },
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FoxtroIconTile(
                    icon = icon,
                    accent = accent,
                    size = 30.dp,
                    iconSize = 15.dp,
                )
                Spacer(modifier = Modifier.weight(1f))
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    colors = foxtroSwitchColors(),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
                maxLines = 2,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    summary: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = if (expanded) accent.copy(alpha = 0.35f) else VentarioColors.Hairline,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            FoxtroIconTile(
                icon = icon,
                accent = accent,
                size = 32.dp,
                iconSize = 16.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Contraer" else "Expandir",
                tint = VentarioColors.TextMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun aiKeysSummary(aiKeys: Map<AiProvider, String?>): String {
    val configured = aiKeys.count { it.value != null }
    return if (configured == 0) {
        "Sin claves · solo investigación asistida"
    } else {
        "$configured de ${AiProvider.entries.size} claves configuradas"
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FoxtroIconTile(
            icon = icon,
            accent = accent,
            size = 32.dp,
            iconSize = 16.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = foxtroSwitchColors(),
        )
    }
}

@Composable
private fun foxtroSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = VentarioColors.OledBlack,
    checkedTrackColor = VentarioColors.CyanFullLock,
    checkedBorderColor = VentarioColors.CyanFullLock,
    uncheckedThumbColor = VentarioColors.TextSecondary,
    uncheckedTrackColor = VentarioColors.SurfaceElevated,
    uncheckedBorderColor = VentarioColors.HairlineBright,
)

@Composable
private fun SettingDivider() {
    HorizontalDivider(
        color = VentarioColors.HairlineSubtle,
        thickness = 1.dp,
        modifier = Modifier.padding(start = 58.dp, end = 14.dp),
    )
}

@Composable
private fun ConnectionCard(
    connectivityLabel: String,
    connectivity: ConnectivityState,
) {
    val isOnline = connectivity.isOnline
    val accent = if (isOnline) VentarioColors.CyanFullLock else VentarioColors.EmeraldDolly
    val icon = when (connectivity) {
        ConnectivityState.ONLINE_WIFI -> Icons.Rounded.Wifi
        ConnectivityState.ONLINE_CELLULAR -> Icons.Rounded.SignalCellularAlt
        ConnectivityState.OFFLINE -> Icons.Rounded.WifiOff
    }
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = accent.copy(alpha = 0.32f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            FoxtroIconTile(
                icon = icon,
                accent = accent,
                size = 36.dp,
                iconSize = 18.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOnline) "Conectado · $connectivityLabel" else "Sin conexión",
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = "Foxtro funciona igual sin internet: OCR y cálculo son locales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun AboutCard(
    versionName: String,
    historyCount: Int,
) {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.32f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VentarioColors.CyanFullLockGlow),
                contentAlignment = Alignment.Center,
            ) {
                FoxtroMark(modifier = Modifier.size(25.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FOXTRO",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                    ),
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = "PEA · LIM · Talma / LAP",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                )
                Text(
                    text = "Versión $versionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
                Text(
                    text = "Creado por: Dreftian",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.CyanFullLock,
                )
            }
            TelemetryBadge(
                text = "OFFLINE READY",
                accentColor = VentarioColors.EmeraldDolly,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Calculadora de armado de PEA para rampa: interpreta LIR, CPM/LDM y descargas " +
                "de llegada de cuatro aerolíneas y entrega porta-palets, dollys, carretas bulk y alertas operativas.",
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniStat(
                label = "Informes",
                value = historyCount.toString(),
                accent = VentarioColors.CyanFullLock,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                label = "Formato",
                value = "PDF + OCR",
                accent = VentarioColors.EmeraldDolly,
                modifier = Modifier.weight(1f),
            )
            MiniStat(
                label = "Motor",
                value = "Offline",
                accent = VentarioColors.VioletSpecial,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            style = VentarioTextStyles.MonoSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = VentarioColors.TextMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompatibilityCard() {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(14.dp),
    ) {
        CompatRow(
            airlines = listOf(Airline.DELTA),
            title = "Delta",
            detail = "CARGO BRD · posiciones, bulk y correo",
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompatRow(
            airlines = listOf(Airline.KLM, Airline.AIR_FRANCE),
            title = "KLM / Air France",
            detail = "CPM + LDM · carga, maletas y dollys",
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompatRow(
            airlines = listOf(Airline.AIR_CANADA),
            title = "Air Canada",
            detail = "Descarga de llegada · PDF de rampa",
        )

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = VentarioColors.HairlineSubtle)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "PDF nativo, fotos JPG/PNG o texto pegado. El OCR ML Kit viaja dentro del APK " +
                "y funciona sin conexión.",
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextMuted,
        )
    }
}

@Composable
private fun CompatRow(
    airlines: List<Airline>,
    title: String,
    detail: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            airlines.forEach { airline ->
                AirlineLogoBadge(airline = airline, size = 24.dp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
        }
    }
}

@Composable
private fun AiKeysCard(
    aiKeys: Map<AiProvider, String?>,
    aiModels: Map<AiProvider, AiModelCatalog>,
    aiSelectedModels: Map<AiProvider, String>,
    aiModelLoading: Set<AiProvider>,
    aiModelErrors: Map<AiProvider, String>,
    onSaveAiKey: (AiProvider, String) -> Unit,
    onDeleteAiKey: (AiProvider) -> Unit,
    onTestSavedAiKey: (AiProvider) -> Unit,
    onDetectAiModels: (AiProvider) -> Unit,
    onSelectAiModel: (AiProvider, String) -> Unit,
) {
    var editingProvider by remember { mutableStateOf<AiProvider?>(null) }

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FoxtroIconTile(
                    icon = Icons.Rounded.AutoAwesome,
                    accent = VentarioColors.VioletSpecial,
                    size = 32.dp,
                    iconSize = 16.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Investigación asistida",
                        style = MaterialTheme.typography.titleSmall,
                        color = VentarioColors.TextPrimary,
                    )
                    Text(
                        text = "Foxtro calcula solo. Una IA puede ayudarte a interpretar casos raros.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.TextMuted,
                    )
                }
            }
        }

        AiProvider.entries.forEach { provider ->
            HorizontalDivider(
                color = VentarioColors.HairlineSubtle,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 58.dp, end = 14.dp),
            )
            AiProviderRow(
                provider = provider,
                maskedKey = aiKeys[provider],
                catalog = aiModels[provider],
                selectedModelId = aiSelectedModels[provider],
                loading = provider in aiModelLoading,
                error = aiModelErrors[provider],
                onClick = { editingProvider = provider },
                onTest = { onTestSavedAiKey(provider) },
                onDetect = { onDetectAiModels(provider) },
                onSelect = { modelId -> onSelectAiModel(provider, modelId) },
            )
        }

        HorizontalDivider(color = VentarioColors.HairlineSubtle, thickness = 1.dp)
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = VentarioColors.TextDim,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(14.dp),
            )
            Text(
                text = "Las claves se cifran con Android Keystore y quedan solo en este teléfono. " +
                    "No se envían a Talma ni a Ventario, y Foxtro nunca manda un LIR por su cuenta.",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        }
    }

    editingProvider?.let { provider ->
        AiKeyDialog(
            provider = provider,
            existingMask = aiKeys[provider],
            onDismiss = { editingProvider = null },
            onSave = { key ->
                onSaveAiKey(provider, key)
                editingProvider = null
            },
            onDelete = {
                onDeleteAiKey(provider)
                editingProvider = null
            },
        )
    }
}

@Composable
private fun AiProviderRow(
    provider: AiProvider,
    maskedKey: String?,
    catalog: AiModelCatalog?,
    selectedModelId: String?,
    loading: Boolean,
    error: String?,
    onClick: () -> Unit,
    onTest: () -> Unit,
    onDetect: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val accent = aiProviderAccent(provider)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AiProviderTile(provider = provider, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = maskedKey?.let { "Guardada · $it" } ?: "Sin clave",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (maskedKey == null) VentarioColors.TextDim else VentarioColors.CyanFullLock,
                )
            }
            if (maskedKey != null) {
                TextButton(
                    onClick = onTest,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Probar",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextSecondary,
                    )
                }
            }
            Text(
                text = if (maskedKey == null) "Añadir" else "Cambiar",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
        }

        if (maskedKey != null) {
            AiModelSelector(
                catalog = catalog,
                selectedModelId = selectedModelId,
                loading = loading,
                error = error,
                accent = accent,
                onDetect = onDetect,
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun AiModelSelector(
    catalog: AiModelCatalog?,
    selectedModelId: String?,
    loading: Boolean,
    error: String?,
    accent: Color,
    onDetect: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = catalog?.models?.firstOrNull { it.id == selectedModelId }
        ?: catalog?.recommended
    val models = catalog?.models.orEmpty()

    Column(modifier = Modifier.padding(start = 58.dp, end = 14.dp, bottom = 11.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Modelo",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
            Text(
                text = when {
                    loading -> "Detectando..."
                    selected != null -> selected.displayName
                    else -> "Sin detectar"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (selected != null) accent else VentarioColors.TextMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = accent,
                )
            } else {
                Box {
                    TextButton(
                        onClick = {
                            if (models.isEmpty()) onDetect() else expanded = true
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = if (models.isEmpty()) "Detectar" else "Elegir",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        if (models.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = VentarioColors.SurfaceDark,
                    ) {
                        models.take(20).forEach { model ->
                            val recommended = model.id == catalog?.recommendedId
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VentarioColors.TextPrimary,
                                        )
                                        Text(
                                            text = if (recommended) {
                                                "${model.id} · Recomendado para LIR"
                                            } else {
                                                model.id
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (recommended) accent else VentarioColors.TextDim,
                                        )
                                    }
                                },
                                onClick = {
                                    onSelect(model.id)
                                    expanded = false
                                },
                                trailingIcon = if (model.id == selected?.id) {
                                    {
                                        Text(
                                            text = "✓",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                        HorizontalDivider(color = VentarioColors.HairlineSubtle)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Volver a detectar modelos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VentarioColors.TextSecondary,
                                )
                            },
                            onClick = {
                                expanded = false
                                onDetect()
                            },
                        )
                    }
                }
            }
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.CriticalRed,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun AiProviderTile(
    provider: AiProvider,
    size: androidx.compose.ui.unit.Dp,
) {
    val accent = aiProviderAccent(provider)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = provider.shortName,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.sp,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

private fun aiProviderAccent(provider: AiProvider): Color = when (provider) {
    AiProvider.GEMINI -> VentarioColors.CyanFullLock
    AiProvider.ANTHROPIC -> VentarioColors.AmberAlert
    AiProvider.OPENAI -> VentarioColors.EmeraldDolly
    AiProvider.OPENCODE -> VentarioColors.VioletSpecial
}

@Composable
private fun AiKeyDialog(
    provider: AiProvider,
    existingMask: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var keyText by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val accent = aiProviderAccent(provider)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(20.dp),
            color = VentarioColors.SurfaceDark,
            border = BorderStroke(1.dp, VentarioColors.HairlineBright),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AiProviderTile(provider = provider, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = provider.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = VentarioColors.TextPrimary,
                        )
                        Text(
                            text = "Clave API opcional",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextDim,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = VentarioColors.TextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (existingMask == null) {
                        "Pega tu clave para dejar lista la investigación asistida. Es opcional: sin " +
                            "clave, Foxtro sigue calculando todo offline."
                    } else {
                        "Ya hay una clave guardada ($existingMask). Escribe una nueva solo si " +
                            "quieres reemplazarla."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = keyText,
                    onValueChange = {
                        keyText = it.trim()
                        testResult = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Clave API") },
                    placeholder = {
                        Text(existingMask?.let { "Guardada: $it" } ?: provider.keyHint)
                    },
                    visualTransformation = if (reveal) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (reveal) "Ocultar clave" else "Mostrar clave",
                                tint = VentarioColors.TextMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = VentarioColors.HairlineBright,
                        focusedLabelColor = accent,
                        cursorColor = accent,
                        focusedTextColor = VentarioColors.TextPrimary,
                        unfocusedTextColor = VentarioColors.TextPrimary,
                    ),
                )

                testResult?.let { (success, message) ->
                    Spacer(modifier = Modifier.height(9.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (success) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (success) {
                                VentarioColors.EmeraldDolly
                            } else {
                                VentarioColors.CriticalRed
                            },
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (success) {
                                VentarioColors.EmeraldDolly
                            } else {
                                VentarioColors.CriticalRed
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            testing = true
                            testResult = null
                            scope.launch {
                                val result = AiKeyTester.test(provider, keyText)
                                testing = false
                                testResult = result.fold(
                                    onSuccess = { true to it },
                                    onFailure = { false to (it.message ?: "No se pudo validar la clave.") },
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = keyText.isNotBlank() && !testing,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        if (testing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = VentarioColors.TextSecondary,
                            )
                        } else {
                            Text(
                                text = "Probar",
                                style = MaterialTheme.typography.labelLarge,
                                color = VentarioColors.TextSecondary,
                            )
                        }
                    }
                    Button(
                        onClick = { onSave(keyText) },
                        modifier = Modifier.weight(1f),
                        enabled = keyText.isNotBlank() && !testing,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = VentarioColors.OledBlack,
                            disabledContainerColor = VentarioColors.SurfaceElevated,
                            disabledContentColor = VentarioColors.TextDim,
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Text(
                            text = "Guardar",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(provider.consoleUrl)),
                                )
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = VentarioColors.TextMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Obtener clave",
                            style = MaterialTheme.typography.labelMedium,
                            color = VentarioColors.TextMuted,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (existingMask != null) {
                        TextButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = VentarioColors.CriticalRed,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Eliminar",
                                style = MaterialTheme.typography.labelMedium,
                                color = VentarioColors.CriticalRed,
                            )
                        }
                    }
                }

                Text(
                    text = "La clave solo se envía al proveedor cuando pulsas Probar. Foxtro nunca " +
                        "manda un LIR por su cuenta ni comparte nada con Talma, LAP o Ventario.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
            }
        }
    }
}

@Composable
private fun GitHubUpdatesCard(
    versionName: String,
    versionCode: Int,
    checkingUpdate: Boolean,
    updateCheckResult: UpdateCheckResult?,
    downloadingUpdate: Boolean,
    downloadProgress: Float,
    hasGitHubToken: Boolean,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onSaveToken: (String) -> Unit,
    onClearToken: () -> Unit,
    onOpenReleases: () -> Unit,
) {
    var showTokenDialog by rememberSaveable { mutableStateOf(false) }

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = when (updateCheckResult) {
            is UpdateCheckResult.UpdateAvailable -> VentarioColors.CyanFullLock.copy(alpha = 0.5f)
            is UpdateCheckResult.UpToDate -> VentarioColors.EmeraldDolly.copy(alpha = 0.4f)
            else -> VentarioColors.Hairline
        },
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            FoxtroIconTile(
                icon = Icons.Rounded.SystemUpdate,
                accent = VentarioColors.CyanFullLock,
                size = 36.dp,
                iconSize = 18.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Actualizaciones desde GitHub",
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = "v$versionName · build $versionCode · $GITHUB_OWNER/$GITHUB_REPO",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (updateCheckResult) {
            is UpdateCheckResult.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VentarioColors.EmeraldDolly.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VentarioColors.EmeraldDolly.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = VentarioColors.EmeraldDolly,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = "Tu app está actualizada (${updateCheckResult.latestTag})",
                            style = MaterialTheme.typography.labelLarge,
                            color = VentarioColors.EmeraldDolly,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            is UpdateCheckResult.UpdateAvailable -> {
                val release = updateCheckResult.release
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VentarioColors.SurfaceElevated,
                    border = BorderStroke(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TelemetryBadge(
                                text = "DISPONIBLE",
                                accentColor = VentarioColors.EmeraldDolly,
                            )
                            Text(
                                text = release.tagName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VentarioColors.CyanFullLock,
                                modifier = Modifier.weight(1f),
                            )
                            if (release.apkSizeBytes > 0L) {
                                Text(
                                    text = formatApkSize(release.apkSizeBytes),
                                    style = VentarioTextStyles.MonoSmall,
                                    color = VentarioColors.TextMuted,
                                )
                            }
                        }

                        val notesSnippet = release.body.trim()
                        if (notesSnippet.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = notesSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = VentarioColors.TextSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        if (downloadingUpdate) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = VentarioColors.CyanFullLock,
                                trackColor = VentarioColors.SurfaceDark,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Descargando APK... ${(downloadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = VentarioColors.CyanFullLock,
                            )
                        } else {
                            Button(
                                onClick = onDownloadAndInstall,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VentarioColors.EmeraldDolly,
                                    contentColor = VentarioColors.OledBlack,
                                ),
                                contentPadding = PaddingValues(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Descargar e instalar",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            is UpdateCheckResult.Error -> {
                val accent = if (updateCheckResult.isAuthOrPrivateRepo) {
                    VentarioColors.AmberAlert
                } else {
                    VentarioColors.CriticalRed
                }
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (updateCheckResult.isAuthOrPrivateRepo) {
                                    Text(
                                        text = "$GITHUB_OWNER/$GITHUB_REPO es privado o no tiene release público",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                                Text(
                                    text = updateCheckResult.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VentarioColors.TextSecondary,
                                )
                            }
                        }
                        if (updateCheckResult.isAuthOrPrivateRepo) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { showTokenDialog = true },
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "Configurar token",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                    )
                                }
                                TextButton(
                                    onClick = onOpenReleases,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "Abrir Releases",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VentarioColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            null -> Unit
        }

        Button(
            onClick = onCheckUpdates,
            enabled = !checkingUpdate && !downloadingUpdate,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(11.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VentarioColors.CyanFullLock,
                contentColor = VentarioColors.OledBlack,
                disabledContainerColor = VentarioColors.SurfaceElevated,
                disabledContentColor = VentarioColors.TextMuted,
            ),
            contentPadding = PaddingValues(vertical = 10.dp),
        ) {
            if (checkingUpdate) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = VentarioColors.CyanFullLock,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Buscando actualizaciones...",
                    style = MaterialTheme.typography.labelLarge,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Buscar actualizaciones",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = VentarioColors.HairlineSubtle)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showTokenDialog = true }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FoxtroIconTile(
                icon = Icons.Rounded.Key,
                accent = if (hasGitHubToken) VentarioColors.EmeraldDolly else VentarioColors.TextMuted,
                size = 30.dp,
                iconSize = 15.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Token de GitHub (repo privado)",
                    style = MaterialTheme.typography.labelLarge,
                    color = VentarioColors.TextPrimary,
                )
                if (hasGitHubToken) {
                    Spacer(modifier = Modifier.height(3.dp))
                    TelemetryBadge(
                        text = "Token guardado (cifrado)",
                        accentColor = VentarioColors.EmeraldDolly,
                    )
                } else {
                    Text(
                        text = "Opcional · solo si $GITHUB_OWNER/$GITHUB_REPO es privado",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextDim,
                    )
                }
            }
            Text(
                text = if (hasGitHubToken) "Gestionar" else "Añadir",
                style = MaterialTheme.typography.labelMedium,
                color = VentarioColors.CyanFullLock,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = onOpenReleases,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = null,
                tint = VentarioColors.TextSecondary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Ver releases en GitHub",
                style = MaterialTheme.typography.labelMedium,
                color = VentarioColors.TextSecondary,
            )
        }
    }

    if (showTokenDialog) {
        GitHubTokenDialog(
            hasToken = hasGitHubToken,
            onDismiss = { showTokenDialog = false },
            onSave = { token ->
                onSaveToken(token)
                showTokenDialog = false
            },
            onClear = {
                onClearToken()
                showTokenDialog = false
            },
        )
    }
}

@Composable
private fun GitHubTokenDialog(
    hasToken: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
) {
    var tokenText by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(20.dp),
            color = VentarioColors.SurfaceDark,
            border = BorderStroke(1.dp, VentarioColors.HairlineBright),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FoxtroIconTile(
                        icon = Icons.Rounded.Key,
                        accent = VentarioColors.CyanFullLock,
                        size = 34.dp,
                        iconSize = 17.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Token de GitHub",
                            style = MaterialTheme.typography.titleMedium,
                            color = VentarioColors.TextPrimary,
                        )
                        Text(
                            text = "Repo privado · $GITHUB_OWNER/$GITHUB_REPO",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextDim,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = VentarioColors.TextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (hasToken) {
                    TelemetryBadge(
                        text = "Token guardado (cifrado)",
                        accentColor = VentarioColors.EmeraldDolly,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = "Opcional. Úsalo si $GITHUB_OWNER/$GITHUB_REPO es privado. Se cifra con Android Keystore y solo se envía a la API de GitHub al buscar o descargar releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Personal Access Token") },
                    placeholder = { Text("ghp_... o github_pat_...") },
                    visualTransformation = if (reveal) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (reveal) "Ocultar token" else "Mostrar token",
                                tint = VentarioColors.TextMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VentarioColors.CyanFullLock,
                        unfocusedBorderColor = VentarioColors.HairlineBright,
                        focusedLabelColor = VentarioColors.CyanFullLock,
                        cursorColor = VentarioColors.CyanFullLock,
                        focusedTextColor = VentarioColors.TextPrimary,
                        unfocusedTextColor = VentarioColors.TextPrimary,
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasToken) {
                        OutlinedButton(
                            onClick = onClear,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, VentarioColors.CriticalRed.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text(
                                text = "Eliminar",
                                style = MaterialTheme.typography.labelLarge,
                                color = VentarioColors.CriticalRed,
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.labelLarge,
                                color = VentarioColors.TextSecondary,
                            )
                        }
                    }
                    Button(
                        onClick = { onSave(tokenText) },
                        modifier = Modifier.weight(1f),
                        enabled = tokenText.isNotBlank(),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VentarioColors.CyanFullLock,
                            contentColor = VentarioColors.OledBlack,
                            disabledContainerColor = VentarioColors.SurfaceElevated,
                            disabledContentColor = VentarioColors.TextDim,
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Text(
                            text = "Guardar",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorCreditCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = VentarioColors.SurfaceDark,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    VentarioColors.CyanFullLock.copy(alpha = 0.55f),
                    VentarioColors.EmeraldDolly.copy(alpha = 0.55f),
                ),
            ),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(VentarioColors.CyanFullLockGlow),
                contentAlignment = Alignment.Center,
            ) {
                FoxtroMark(modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Creado por: Dreftian",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = VentarioColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Foxtro · Copiloto de rampa · Talma / LAP · LIM",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                )
            }
            TelemetryBadge(
                text = "DREFTIAN",
                accentColor = VentarioColors.EmeraldDolly,
            )
        }
    }
}

private fun formatApkSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
