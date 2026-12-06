package com.ventario.lir.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.VentarioUiState
import com.ventario.lir.data.ai.AiLirAssessment
import com.ventario.lir.data.prefs.AiProvider
import com.ventario.lir.data.update.UpdateCheckResult
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.AlertSeverity
import com.ventario.lir.domain.GseAlert
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.ParsedLirResult
import com.ventario.lir.domain.UldItem
import com.ventario.lir.ui.components.AirlineLogoBadge
import com.ventario.lir.ui.components.BulkCartIcon
import com.ventario.lir.ui.components.ContainerDollyIcon
import com.ventario.lir.ui.components.FoxtroAnimatedCount
import com.ventario.lir.ui.components.FoxtroPlaneBot
import com.ventario.lir.ui.components.FoxtroReveal
import com.ventario.lir.ui.components.FoxtroTypingDots
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.PalletDollyFullLocksIcon
import com.ventario.lir.ui.components.PalletDollyStandardIcon
import com.ventario.lir.ui.components.TelemetryBadge
import com.ventario.lir.ui.components.visualStyle
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Chat-first Foxtro home. The assistant carries the detected airline mark, and the
 * only thing it answers with is the exact GSE order for the loaded LIR.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatHomeScreen(
    state: VentarioUiState,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPickDocument: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onSelectSample: (String) -> Unit,
    onClearResult: () -> Unit,
    onUldItemClick: (UldItem) -> Unit,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
    onSendText: (String) -> Unit,
    onEditPeaStand: () -> Unit,
    onConsultAi: () -> Unit,
    onGoToUpdateSettings: () -> Unit = {},
    onUpdateNow: () -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val result = state.result
    val aiProvider = AiProvider.entries.firstOrNull { state.aiKeys[it] != null }
    val aiModelId = aiProvider?.let {
        state.aiSelectedModels[it] ?: state.aiModels[it]?.recommendedId
    }
    val aiModelLabel = aiProvider?.let { provider ->
        state.aiModels[provider]?.models?.firstOrNull { it.id == aiModelId }?.displayName
            ?: aiModelId
    }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSources by remember { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }

    fun submitDraft() {
        val text = draft.trim()
        if (text.isEmpty()) return
        draft = ""
        focusManager.clearFocus()
        onSendText(text)
    }

    LaunchedEffect(result?.flightNumber, result?.rawText, state.isProcessing) {
        if (state.isProcessing) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
        } else if (result != null) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 1 }
            listState.animateScrollToItem(1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            val availableUpdate = state.updateCheckResult as? UpdateCheckResult.UpdateAvailable
            AnimatedVisibility(
                visible = availableUpdate != null && !state.updateBannerDismissed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                availableUpdate?.let { update ->
                    UpdateAvailableBanner(
                        tagName = update.release.tagName,
                        downloading = state.downloadingUpdate,
                        downloadProgress = state.downloadProgress,
                        onGoToSettings = onGoToUpdateSettings,
                        onUpdateNow = onUpdateNow,
                        onDismiss = onDismissUpdateBanner,
                        modifier = Modifier.padding(
                            start = 14.dp,
                            top = 8.dp,
                            end = 14.dp,
                            bottom = 2.dp,
                        ),
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (result == null && !state.isProcessing) {
                    item(key = "greeting") {
                        GreetingMessage(
                            showSamples = state.settings.showSamplesOnHome,
                            onAttach = { showSources = true },
                            onSelectSample = onSelectSample,
                        )
                    }
                }

                if (result != null) {
                    item(key = "user-${result.flightNumber}-${result.rawText.hashCode()}") {
                        UserDocumentBubble(
                            label = "LIR recibido",
                            sourceLabel = sourceLabel(state.currentSourceType),
                        )
                    }
                    item(key = "result-${result.flightNumber}-${result.rawText.hashCode()}") {
                        FoxtroReveal(visible = true) {
                            ResultMessage(
                                result = result,
                                dedicateMailDolly = state.inventory.dedicateMailDolly,
                                isSavedToHistory = state.isSavedToHistory,
                                aiProvider = aiProvider,
                                aiModelLabel = aiModelLabel,
                                aiAssessment = state.aiAssessment,
                                aiAssessmentLoading = state.aiAssessmentLoading,
                                aiAssessmentError = state.aiAssessmentError,
                                onConsultAi = onConsultAi,
                                onClearResult = onClearResult,
                                onEditPeaStand = onEditPeaStand,
                                onUldItemClick = onUldItemClick,
                                onSaveReport = onSaveReport,
                                onCopyWhatsApp = onCopyWhatsApp,
                                onExportPdf = onExportPdf,
                            )
                        }
                    }
                }

                if (state.isProcessing) {
                    item(key = "processing-user") {
                        UserDocumentBubble(
                            label = "Analizando documento",
                            sourceLabel = state.processingLabel ?: "Procesando",
                        )
                    }
                    item(key = "processing-bot") {
                        ThinkingMessage(label = state.processingLabel)
                    }
                }

                item(key = "bottom-space") {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }

            ChatComposer(
                draft = draft,
                onDraftChange = { draft = it },
                onAttach = { showSources = true },
                onSend = ::submitDraft,
            )
        }
    }

    if (showSources) {
        ModalBottomSheet(
            onDismissRequest = { showSources = false },
            sheetState = sheetState,
            containerColor = VentarioColors.SurfaceDark,
            contentColor = VentarioColors.TextPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(34.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(VentarioColors.HairlineBright),
                )
            },
        ) {
            SourceSheetContent(
                onPickDocument = {
                    showSources = false
                    onPickDocument()
                },
                onPickGallery = {
                    showSources = false
                    onPickGallery()
                },
                onCaptureCamera = {
                    showSources = false
                    onCaptureCamera()
                },
                onOpenPasteDialog = {
                    showSources = false
                    onOpenPasteDialog()
                },
            )
        }
    }
}

@Composable
private fun GreetingMessage(
    showSamples: Boolean,
    onAttach: () -> Unit,
    onSelectSample: (String) -> Unit,
) {
    AssistantMessage(
        airline = null,
        isThinking = false,
        content = {
            Text(
                text = "Hola, soy Foxtro",
                style = MaterialTheme.typography.titleMedium,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "LIR de llegada: te digo los porta-palets, dollys y carretas exactos " +
                    "para armar tu PEA en LIM.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAttach),
                shape = RoundedCornerShape(12.dp),
                color = VentarioColors.CyanFullLock.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.32f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(VentarioColors.CyanFullLock.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = VentarioColors.CyanFullLock,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adjuntar LIR",
                            style = MaterialTheme.typography.labelLarge,
                            color = VentarioColors.TextPrimary,
                        )
                        Text(
                            text = "PDF, foto, cámara o texto · 100% offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextMuted,
                        )
                    }
                }
            }
            if (showSamples) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "O prueba un vuelo verificado",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextDim,
                )
                Spacer(modifier = Modifier.height(7.dp))
                SampleFlightChips(onSelectSample = onSelectSample)
            }
        },
    )
}

@Composable
private fun SourceGrid(
    onPickDocument: () -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onOpenPasteDialog: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceAction(
                label = "PDF",
                icon = Icons.Rounded.PictureAsPdf,
                accent = VentarioColors.CyanFullLock,
                onClick = onPickDocument,
                modifier = Modifier.weight(1f),
            )
            SourceAction(
                label = "Foto",
                icon = Icons.Rounded.PhotoLibrary,
                accent = VentarioColors.EmeraldDolly,
                onClick = onPickGallery,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceAction(
                label = "Cámara",
                icon = Icons.Rounded.CameraAlt,
                accent = VentarioColors.AmberAlert,
                onClick = onCaptureCamera,
                modifier = Modifier.weight(1f),
            )
            SourceAction(
                label = "Pegar",
                icon = Icons.Rounded.ContentPaste,
                accent = VentarioColors.VioletSpecial,
                onClick = onOpenPasteDialog,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SourceAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SampleFlightChips(onSelectSample: (String) -> Unit) {
    val samples = listOf(
        Triple("AC0088", Airline.AIR_CANADA, "3P · 7D · 1–2C"),
        Triple("KL743", Airline.KLM, "11P · 14D · 1–2C"),
        Triple("AF500", Airline.AIR_FRANCE, "3P · 24D · 1–2C"),
        Triple("DL0151", Airline.DELTA, "6P · 9D · 1C"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        samples.chunked(2).forEach { rowSamples ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowSamples.forEach { (flight, airline, totals) ->
                    SampleFlightChip(
                        flight = flight,
                        airline = airline,
                        totals = totals,
                        onClick = { onSelectSample(flight) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowSamples.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SampleFlightChip(
    flight: String,
    airline: Airline,
    totals: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = VentarioColors.SurfaceElevated,
        border = BorderStroke(1.dp, VentarioColors.HairlineBright),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AirlineLogoBadge(airline = airline, size = 18.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = flight,
                    style = VentarioTextStyles.MonoSmall.copy(fontWeight = FontWeight.Bold),
                    color = VentarioColors.TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = totals,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = VentarioColors.TextDim,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AssistantMessage(
    airline: Airline?,
    isThinking: Boolean,
    borderColor: Color = VentarioColors.Hairline,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FoxtroPlaneBot(
                airline = airline,
                size = 56.dp,
                isThinking = isThinking,
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "FOXTRO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                color = VentarioColors.CyanFullLock,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isThinking) "leyendo" else "ahora",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 18.dp,
                bottomEnd = 18.dp,
                bottomStart = 18.dp,
            ),
            color = VentarioColors.SurfaceDark,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(13.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun ThinkingMessage(label: String?) {
    AssistantMessage(airline = null, isThinking = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FoxtroTypingDots()
            Text(
                text = label ?: "Leyendo el documento...",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Calculando el armado exacto en el dispositivo.",
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextDim,
        )
    }
}

@Composable
private fun UserDocumentBubble(
    label: String,
    sourceLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 4.dp,
                bottomEnd = 16.dp,
                bottomStart = 16.dp,
            ),
            color = VentarioColors.CyanFullLock.copy(alpha = 0.11f),
            border = BorderStroke(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.30f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = VentarioColors.CyanFullLock,
                    modifier = Modifier.size(15.dp),
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = VentarioColors.TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultMessage(
    result: ParsedLirResult,
    dedicateMailDolly: Boolean,
    isSavedToHistory: Boolean,
    aiProvider: AiProvider?,
    aiModelLabel: String?,
    aiAssessment: AiLirAssessment?,
    aiAssessmentLoading: Boolean,
    aiAssessmentError: String?,
    onConsultAi: () -> Unit,
    onClearResult: () -> Unit,
    onEditPeaStand: () -> Unit,
    onUldItemClick: (UldItem) -> Unit,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
) {
    AssistantMessage(
        airline = result.airline,
        isThinking = false,
        borderColor = result.airline.visualStyle().primaryColor.copy(alpha = 0.35f),
    ) {
        FlightResultContent(
            result = result,
            dedicateMailDolly = dedicateMailDolly,
            isSavedToHistory = isSavedToHistory,
            aiProvider = aiProvider,
            aiModelLabel = aiModelLabel,
            aiAssessment = aiAssessment,
            aiAssessmentLoading = aiAssessmentLoading,
            aiAssessmentError = aiAssessmentError,
            onConsultAi = onConsultAi,
            onClearResult = onClearResult,
            onEditPeaStand = onEditPeaStand,
            onUldItemClick = onUldItemClick,
            onSaveReport = onSaveReport,
            onCopyWhatsApp = onCopyWhatsApp,
            onExportPdf = onExportPdf,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlightResultContent(
    result: ParsedLirResult,
    dedicateMailDolly: Boolean,
    isSavedToHistory: Boolean,
    aiProvider: AiProvider?,
    aiModelLabel: String?,
    aiAssessment: AiLirAssessment?,
    aiAssessmentLoading: Boolean,
    aiAssessmentError: String?,
    onConsultAi: () -> Unit,
    onClearResult: () -> Unit,
    onEditPeaStand: () -> Unit,
    onUldItemClick: (UldItem) -> Unit,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val report = result.gseReport
    val style = result.airline.visualStyle()
    val fullLockCritical = report.alerts.any {
        it.severity == AlertSeverity.CRITICAL && it.title.contains("Porta Palets", ignoreCase = true)
    }
    val dollyCritical = report.alerts.any {
        it.severity == AlertSeverity.CRITICAL && it.title.contains("Dollys", ignoreCase = true)
    }
    val bulkCritical = report.alerts.any {
        it.severity == AlertSeverity.CRITICAL && it.title.contains("Carretas", ignoreCase = true)
    }
    val fullLockColor = if (fullLockCritical) VentarioColors.CriticalRed else VentarioColors.CyanFullLock
    val dollyColor = if (dollyCritical) VentarioColors.CriticalRed else VentarioColors.EmeraldDolly
    val bulkColor = if (bulkCritical) VentarioColors.CriticalRed else VentarioColors.RoseBulk
    val extraAlerts = report.alerts.filter { alert ->
        alert.severity == AlertSeverity.CRITICAL ||
            (alert.severity == AlertSeverity.WARNING &&
                !alert.title.contains("AKE de carga impar", ignoreCase = true))
    }

    FoxtroReveal(visible = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AirlineLogoBadge(airline = result.airline, size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.flightNumber.ifBlank { result.airline.displayName },
                    style = VentarioTextStyles.FlightIdentifier.copy(fontSize = 23.sp, lineHeight = 27.sp),
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = result.airline.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = VentarioColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onClearResult,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Nuevo análisis",
                    tint = VentarioColors.TextMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(9.dp))

    FoxtroReveal(visible = true, delayMillis = 40) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            TelemetryBadge(
                text = result.format.shortName,
                accentColor = style.primaryColor,
            )
            result.route?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.TextSecondary, monospace = true)
            }
            result.aircraftType?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.CyanFullLock, monospace = true)
            }
            result.aircraftReg?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.TextMuted, monospace = true)
            }
            result.etaLocal?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = "ETA $it", accentColor = VentarioColors.EmeraldDolly, monospace = true)
            }
            PeaStandBadge(
                peaStand = result.peaStand.orEmpty(),
                onClick = onEditPeaStand,
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    HorizontalDivider(color = VentarioColors.HairlineSubtle)
    Spacer(modifier = Modifier.height(12.dp))

    FoxtroReveal(visible = true, delayMillis = 80) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "EQUIPO EXACTO",
                style = VentarioTextStyles.SectionEyebrow,
                color = VentarioColors.TextMuted,
                modifier = Modifier.weight(1f),
            )
            TelemetryBadge(
                text = "${result.items.size} POS",
                accentColor = VentarioColors.TextMuted,
            )
        }
    }

    Spacer(modifier = Modifier.height(9.dp))

    if (report.palletDolliesFullLocksRequired > 0) {
        FoxtroReveal(visible = true, delayMillis = 110) {
            EquipmentOrderRow(
                title = "Porta-palets · c/ seguros",
                subtitle = "PLA + pares AKE/AKY de carga",
                count = report.palletDolliesFullLocksRequired,
                unitLabel = "unidades",
                accent = fullLockColor,
                icon = {
                    PalletDollyFullLocksIcon(
                        modifier = Modifier.size(26.dp),
                        frameColor = fullLockColor,
                    )
                },
                details = buildList {
                    add(
                        "${quantity(report.palletDolliesForNarrowPallets, "PLA", "PLA")} + " +
                            quantity(report.palletDolliesForAkeCargo, "par AKE", "pares AKE"),
                    )
                    if (report.hasOddAkeCargo) {
                        add("AKE impar: 1 contenedor suelto ocupa 1/2 porta-palet")
                    }
                },
                warning = if (report.hasOddAkeCargo) {
                    "Avisa al supervisor: el AKE impar viaja solo y necesita todos los seguros."
                } else {
                    null
                },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (report.palletDolliesStandardRequired > 0) {
        FoxtroReveal(visible = true, delayMillis = 130) {
            EquipmentOrderRow(
                title = "Porta-palets · estándar",
                subtitle = "PMC/PAG completos · sin seguros",
                count = report.palletDolliesStandardRequired,
                unitLabel = "unidades",
                accent = if (fullLockCritical) VentarioColors.CriticalRed else VentarioColors.AmberAlert,
                icon = {
                    PalletDollyStandardIcon(
                        modifier = Modifier.size(26.dp),
                        frameColor = if (fullLockCritical) VentarioColors.CriticalRed else VentarioColors.AmberAlert,
                    )
                },
                details = listOf(
                    quantity(report.palletDolliesForFullPallets, "pallet completo", "pallets completos"),
                ),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    FoxtroReveal(visible = true, delayMillis = 150) {
        EquipmentOrderRow(
            title = "Dollys",
            subtitle = "Maletas y correo",
            count = report.containerDolliesRequired,
            unitLabel = "dollys",
            accent = dollyColor,
            icon = {
                ContainerDollyIcon(
                    modifier = Modifier.size(26.dp),
                    accentColor = dollyColor,
                )
            },
            details = buildList {
                if (report.containerDolliesMail > 0) {
                    add("${report.containerDolliesBaggage} equipaje + ${report.containerDolliesMail} correo")
                } else {
                    add("${report.containerDolliesBaggage} equipaje")
                }
                if (report.containerDolliesPriority > 0 || report.containerDolliesTransfer > 0) {
                    add("PRIO ${report.containerDolliesPriority} · XFR ${report.containerDolliesTransfer}")
                }
            },
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    FoxtroReveal(visible = true, delayMillis = 190) {
        EquipmentOrderRow(
            title = "Carretas · bulk",
            subtitle = if (report.bulkCartsRequired > 0) {
                bulkPositionsLabel(result)
            } else {
                "Sin bulk en este vuelo"
            },
            count = report.bulkCartsRequired,
            unitLabel = if (report.bulkCartsRequired == 1) "carreta" else "carretas",
            displayCount = if (report.bulkCartsRecommended > report.bulkCartsRequired) {
                "${report.bulkCartsRequired}–${report.bulkCartsRecommended}"
            } else {
                null
            },
            accent = if (report.bulkCartsRequired == 0) VentarioColors.TextDim else bulkColor,
            icon = {
                BulkCartIcon(
                    modifier = Modifier.size(26.dp),
                    accentColor = if (report.bulkCartsRequired == 0) VentarioColors.TextDim else bulkColor,
                )
            },
            details = buildList {
                if (report.bulkCartsRequired == 0) {
                    add("No posicionar carreta bulk")
                } else {
                    val tags = result.items
                        .filter { it.uldType.isBulk || it.category == LoadCategory.MIXED_BULK }
                        .flatMap { it.specialCodes }
                        .distinct()
                        .take(4)
                    add(if (tags.isEmpty()) "Bodega activa" else tags.joinToString(" · "))
                }
            },
        )
    }

    if (aiProvider != null && !aiModelLabel.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(9.dp))
        FoxtroReveal(visible = true, delayMillis = 230) {
            AiSecondOpinionCard(
                provider = aiProvider,
                modelLabel = aiModelLabel,
                assessment = aiAssessment,
                loading = aiAssessmentLoading,
                error = aiAssessmentError,
                onConsult = onConsultAi,
            )
        }
    }

    if (report.containerDolliesMail > 0) {
        Spacer(modifier = Modifier.height(9.dp))
        FoxtroReveal(visible = true, delayMillis = 240) {
            MailCallout(
                mailDollies = report.containerDolliesMail,
                dedicated = dedicateMailDolly,
            )
        }
    }

    if (report.hasOddAkeCargo || extraAlerts.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        FoxtroReveal(visible = true, delayMillis = 260) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (report.hasOddAkeCargo) {
                    AlertInline(
                        alert = GseAlert(
                            severity = AlertSeverity.WARNING,
                            title = "AKE de carga impar",
                            message = "Queda 1 AKE de carga suelto que ocupa 1 porta-palet con todos los seguros (1/2 ocupado). No lo mezcles con equipaje.",
                        ),
                    )
                }
                extraAlerts.forEach { alert -> AlertInline(alert = alert) }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    FoxtroReveal(visible = true, delayMillis = 300) {
        ResultActions(
            isSavedToHistory = isSavedToHistory,
            onSaveReport = onSaveReport,
            onCopyWhatsApp = onCopyWhatsApp,
            onExportPdf = onExportPdf,
        )
    }

    Spacer(modifier = Modifier.height(9.dp))

    FoxtroReveal(visible = true, delayMillis = 330) {
        PositionDetails(
            result = result,
            onUldItemClick = onUldItemClick,
        )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Cálculo local · ${result.airline.displayName} · Talma / LAP LIM",
        style = MaterialTheme.typography.labelSmall,
        color = VentarioColors.TextDim,
    )
}

@Composable
private fun PeaStandBadge(
    peaStand: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = VentarioColors.CyanFullLock.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.35f)),
    ) {
        Text(
            text = if (peaStand.isBlank()) "PEA —" else "PEA $peaStand",
            style = VentarioTextStyles.MonoSmall,
            color = VentarioColors.CyanFullLock,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun EquipmentOrderRow(
    title: String,
    subtitle: String,
    count: Int,
    unitLabel: String,
    accent: Color,
    icon: @Composable () -> Unit,
    details: List<String>,
    warning: String? = null,
    displayCount: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = VentarioColors.SurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.10f))
                    .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(10.dp)),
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
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                details.forEach { detail ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.TextSecondary,
                    )
                }
                if (warning != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = VentarioColors.AmberAlert,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.AmberAlert,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (displayCount != null) {
                    Text(
                        text = displayCount,
                        style = VentarioTextStyles.KpiHeroNumber.copy(fontSize = 30.sp, lineHeight = 32.sp),
                        color = accent,
                    )
                } else {
                    FoxtroAnimatedCount(
                        value = count,
                        style = VentarioTextStyles.KpiHeroNumber.copy(fontSize = 30.sp, lineHeight = 32.sp),
                        color = if (count == 0) VentarioColors.TextDim else accent,
                    )
                }
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = VentarioColors.TextDim,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AiSecondOpinionCard(
    provider: AiProvider,
    modelLabel: String,
    assessment: AiLirAssessment?,
    loading: Boolean,
    error: String?,
    onConsult: () -> Unit,
) {
    val accent = VentarioColors.VioletSpecial
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = VentarioColors.SurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.13f))
                        .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Segunda opinión IA",
                        style = MaterialTheme.typography.titleSmall,
                        color = VentarioColors.TextPrimary,
                    )
                    Text(
                        text = "${provider.displayName} · $modelLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (assessment != null) {
                    TelemetryBadge(text = "IA", accentColor = accent)
                }
            }

            if (assessment == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Contrasta el LIR y el cálculo local para revisar pallets, dollys y carretas. " +
                        "Solo se envía cuando pulsas el botón.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FoxtroTypingDots()
                        Text(
                            text = "Consultando modelo...",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextMuted,
                        )
                    }
                } else {
                    AiConsultButton(
                        label = "Consultar IA",
                        accent = accent,
                        onClick = onConsult,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    AiMiniStat(
                        label = "Estándar",
                        value = assessment.standardPallets,
                        accent = VentarioColors.AmberAlert,
                        modifier = Modifier.weight(1f),
                    )
                    AiMiniStat(
                        label = "Full-lock",
                        value = assessment.fullLockPallets,
                        accent = VentarioColors.CyanFullLock,
                        modifier = Modifier.weight(1f),
                    )
                    AiMiniStat(
                        label = "Dollys",
                        value = assessment.dollys,
                        accent = VentarioColors.EmeraldDolly,
                        modifier = Modifier.weight(1f),
                    )
                    AiMiniStat(
                        label = "Bulk",
                        value = assessment.bulkCarts,
                        accent = VentarioColors.RoseBulk,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val agrees = assessment.agreesWithLocal
                    Icon(
                        imageVector = if (agrees) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (agrees) VentarioColors.EmeraldDolly else VentarioColors.AmberAlert,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (agrees) {
                            "Coincide con el cálculo local"
                        } else {
                            "Difiere del cálculo local · revisa la LIR"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (agrees) VentarioColors.EmeraldDolly else VentarioColors.AmberAlert,
                    )
                }
                assessment.notes.take(3).forEach { note ->
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "• ${note.take(180)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                if (loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FoxtroTypingDots()
                        Text(
                            text = "Actualizando...",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextMuted,
                        )
                    }
                } else {
                    Text(
                        text = "Volver a consultar",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onConsult)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Apoyo IA. El cálculo local sigue siendo la referencia operativa.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = VentarioColors.TextDim,
                )
            }

            if (error != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.CriticalRed,
                )
            }
        }
    }
}

@Composable
private fun AiConsultButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun AiMiniStat(
    label: String,
    value: Int?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Text(
            text = value?.toString() ?: "—",
            style = VentarioTextStyles.MonoSmall.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = VentarioColors.TextMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun MailCallout(
    mailDollies: Int,
    dedicated: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = VentarioColors.AmberAlert.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, VentarioColors.AmberAlert.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Mail,
                contentDescription = null,
                tint = VentarioColors.AmberAlert,
                modifier = Modifier.size(16.dp),
            )
            Column {
                Text(
                    text = "Correo / postales",
                    style = MaterialTheme.typography.labelLarge,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = if (dedicated) {
                        if (mailDollies == 1) {
                            "$mailDollies dolly exclusivo para correo, separado del equipaje."
                        } else {
                            "$mailDollies dollys exclusivos para correo, separados del equipaje."
                        }
                    } else {
                        if (mailDollies == 1) {
                            "$mailDollies contenedor de correo sumado al total de dollys."
                        } else {
                            "$mailDollies contenedores de correo sumados al total de dollys."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun AlertInline(alert: GseAlert) {
    val accent = if (alert.severity == AlertSeverity.CRITICAL) {
        VentarioColors.CriticalRed
    } else {
        VentarioColors.AmberAlert
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = accent.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = if (alert.severity == AlertSeverity.CRITICAL) {
                    Icons.Rounded.ErrorOutline
                } else {
                    Icons.Rounded.WarningAmber
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Column {
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ResultActions(
    isSavedToHistory: Boolean,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        ChatAction(
            label = if (isSavedToHistory) "Guardado" else "Guardar",
            icon = if (isSavedToHistory) Icons.Rounded.CheckCircle else Icons.Rounded.Save,
            accent = if (isSavedToHistory) VentarioColors.EmeraldDolly else VentarioColors.CyanFullLock,
            onClick = onSaveReport,
            modifier = Modifier.weight(1f),
        )
        ChatAction(
            label = "Copiar",
            icon = Icons.Rounded.ContentCopy,
            accent = VentarioColors.TextSecondary,
            onClick = onCopyWhatsApp,
            modifier = Modifier.weight(1f),
        )
        ChatAction(
            label = "PDF",
            icon = Icons.Rounded.PictureAsPdf,
            accent = VentarioColors.TextSecondary,
            onClick = onExportPdf,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChatAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = VentarioColors.SurfaceElevated,
        border = BorderStroke(1.dp, VentarioColors.HairlineBright),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VentarioColors.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionDetails(
    result: ParsedLirResult,
    onUldItemClick: (UldItem) -> Unit,
) {
    var expanded by remember(result.flightNumber, result.rawText) { mutableStateOf(false) }
    val pallets = result.items.filter { it.uldType.isLargePallet }
    val akeCargo = result.items.filter {
        it.uldType.isLd3Container && it.category == LoadCategory.CARGO
    }
    val dollyContainers = result.items.filter {
        it.uldType.isLd3Container && it.category != LoadCategory.CARGO
    }
    val bulk = result.items.filter { it.uldType.isBulk || it.category == LoadCategory.MIXED_BULK }
    val total = pallets.size + akeCargo.size + dollyContainers.size + bulk.size

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .background(VentarioColors.SurfaceElevated.copy(alpha = 0.7f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Posiciones y ULDs",
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$total",
                style = VentarioTextStyles.MonoSmall,
                color = VentarioColors.TextMuted,
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Ocultar posiciones" else "Ver posiciones",
                tint = VentarioColors.TextMuted,
                modifier = Modifier.size(17.dp),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(220)) + expandVertically(tween(260)),
            exit = fadeOut(tween(160)) + shrinkVertically(tween(200)),
        ) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pallets.isNotEmpty()) {
                    PositionGroup(
                        title = "Porta-palets",
                        items = pallets,
                        accent = VentarioColors.CyanFullLock,
                        onUldItemClick = onUldItemClick,
                    )
                }
                if (akeCargo.isNotEmpty()) {
                    AkePairGroup(
                        result = result,
                        onUldItemClick = onUldItemClick,
                    )
                }
                if (dollyContainers.isNotEmpty()) {
                    PositionGroup(
                        title = "Dollys",
                        items = dollyContainers,
                        accent = VentarioColors.EmeraldDolly,
                        onUldItemClick = onUldItemClick,
                    )
                }
                if (bulk.isNotEmpty()) {
                    PositionGroup(
                        title = "Bulk",
                        items = bulk,
                        accent = VentarioColors.RoseBulk,
                        onUldItemClick = onUldItemClick,
                    )
                }
                if (result.bulkItems.isNotEmpty()) {
                    Text(
                        text = "BULK · ${result.bulkItems.joinToString(" | ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextMuted,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionGroup(
    title: String,
    items: List<UldItem>,
    accent: Color,
    onUldItemClick: (UldItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = title.uppercase(),
            style = VentarioTextStyles.SectionEyebrow,
            color = accent.copy(alpha = 0.9f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items.forEach { item ->
                UldChip(
                    item = item,
                    accent = accent,
                    onClick = { onUldItemClick(item) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AkePairGroup(
    result: ParsedLirResult,
    onUldItemClick: (UldItem) -> Unit,
) {
    val pairs = result.gseReport.akeCargoPairs
    if (pairs.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "PARES AKE · CARGA",
            style = VentarioTextStyles.SectionEyebrow,
            color = VentarioColors.CyanFullLock.copy(alpha = 0.9f),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            pairs.forEach { pair ->
                val label = if (pair.second != null) {
                    "${pair.first.position} + ${pair.second.position}"
                } else {
                    "${pair.first.position} · 1/2"
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onUldItemClick(pair.first) },
                    shape = RoundedCornerShape(6.dp),
                    color = VentarioColors.CyanFullLock.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.28f)),
                ) {
                    Text(
                        text = "Par ${pair.pairIndex}: $label",
                        style = VentarioTextStyles.MonoSmall,
                        color = if (pair.isOddSingle) VentarioColors.AmberAlert else VentarioColors.CyanFullLock,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UldChip(
    item: UldItem,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
    ) {
        Text(
            text = "${item.position} · ${item.uldSerial}",
            style = VentarioTextStyles.MonoSmall.copy(fontSize = 9.sp),
            color = VentarioColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun ChatComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    onAttach: () -> Unit,
    onSend: () -> Unit,
) {
    val canSend = draft.isNotBlank()
    val sendScale by animateFloatAsState(
        targetValue = if (canSend) 1f else 0.92f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "sendScale",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VentarioColors.OledBlack),
    ) {
        HorizontalDivider(color = VentarioColors.HairlineSubtle, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(VentarioColors.SurfaceDark)
                    .border(1.dp, VentarioColors.HairlineBright, CircleShape)
                    .clickable(onClick = onAttach),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Cargar documento",
                    tint = VentarioColors.CyanFullLock,
                    modifier = Modifier.size(21.dp),
                )
            }

            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(VentarioColors.SurfaceDark)
                    .border(1.dp, VentarioColors.Hairline, RoundedCornerShape(20.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = VentarioColors.TextPrimary,
                ),
                cursorBrush = SolidColor(VentarioColors.CyanFullLock),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                maxLines = 4,
                decorationBox = { innerTextField ->
                    Box {
                        if (draft.isBlank()) {
                            Text(
                                text = "Pega el LIR o el texto del vuelo...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VentarioColors.TextDim,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (canSend) VentarioColors.CyanFullLock else VentarioColors.SurfaceElevated,
                    )
                    .clickable(enabled = canSend, onClick = onSend),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Analizar texto",
                    tint = if (canSend) VentarioColors.OledBlack else VentarioColors.TextDim,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayerScale(sendScale),
                )
            }
        }
    }
}

private fun Modifier.graphicsLayerScale(scale: Float): Modifier =
    this.then(
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )

@Composable
private fun SourceSheetContent(
    onPickDocument: () -> Unit,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onOpenPasteDialog: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
    ) {
        Text(
            text = "Cargar un LIR de llegada",
            style = MaterialTheme.typography.titleLarge,
            color = VentarioColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "PDF nativo, foto, cámara o texto. Todo se procesa en el teléfono.",
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextMuted,
        )
        Spacer(modifier = Modifier.height(14.dp))
        SourceGrid(
            onPickDocument = onPickDocument,
            onPickGallery = onPickGallery,
            onCaptureCamera = onCaptureCamera,
            onOpenPasteDialog = onOpenPasteDialog,
        )
    }
}

private fun sourceLabel(sourceType: String): String = when (sourceType.uppercase()) {
    "PDF" -> "Documento PDF"
    "IMAGEN" -> "Foto / OCR"
    "MUESTRA" -> "Vuelo de prueba"
    "COMPARTIDO" -> "Compartido desde otra app"
    "TEXTO" -> "Texto pegado"
    else -> sourceType
}

private fun quantity(count: Int, singular: String, plural: String): String =
    "$count ${if (count == 1) singular else plural}"

private fun bulkPositionsLabel(result: ParsedLirResult): String {
    if (result.gseReport.bulkCartsRequired == 0) return "Sin bulk en este vuelo"
    val positions = result.items
        .filter { it.uldType.isBulk || it.category == LoadCategory.MIXED_BULK }
        .joinToString("/") { it.position }
        .ifBlank { "5/50/51/52" }
    return "Bodega $positions"
}

@Composable
private fun UpdateAvailableBanner(
    tagName: String,
    downloading: Boolean,
    downloadProgress: Float,
    onGoToSettings: () -> Unit,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OledCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.48f),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VentarioColors.CyanFullLock.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = VentarioColors.CyanFullLock,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = "Nueva versión $tagName disponible",
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar aviso de actualización",
                    tint = VentarioColors.TextMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (downloading) {
            LinearProgressIndicator(
                progress = { downloadProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = VentarioColors.CyanFullLock,
                trackColor = VentarioColors.SurfaceElevated,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Descargando actualización (${(downloadProgress * 100).toInt()}%)...",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.CyanFullLock,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onUpdateNow),
                    shape = RoundedCornerShape(9.dp),
                    color = VentarioColors.CyanFullLock,
                ) {
                    Text(
                        text = "Actualizar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = VentarioColors.OledBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onGoToSettings),
                    shape = RoundedCornerShape(9.dp),
                    color = VentarioColors.SurfaceElevated,
                    border = BorderStroke(1.dp, VentarioColors.HairlineBright),
                ) {
                    Text(
                        text = "Ir a Configuración",
                        style = MaterialTheme.typography.labelMedium,
                        color = VentarioColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
