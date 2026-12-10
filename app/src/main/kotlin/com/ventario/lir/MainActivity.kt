package com.ventario.lir

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ventario.lir.data.network.ConnectivityState
import com.ventario.lir.data.update.GitHubUpdateService
import com.ventario.lir.domain.UldItem
import com.ventario.lir.ui.components.FoxtroBottomBar
import com.ventario.lir.ui.components.FoxtroTab
import com.ventario.lir.ui.components.FoxtroTopBar
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.PasteLirDialog
import com.ventario.lir.ui.components.PeaStandDialog
import com.ventario.lir.ui.components.UldCategoryOverrideSheet
import com.ventario.lir.ui.screens.ChatHomeScreen
import com.ventario.lir.ui.screens.EquipmentGuideScreen
import com.ventario.lir.ui.screens.HistoryScreen
import com.ventario.lir.ui.screens.PjDutyScreen
import com.ventario.lir.ui.screens.SettingsScreen
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.FoxtroPoster
import com.ventario.lir.ui.theme.VentarioOledTheme
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: VentarioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            VentarioOledTheme {
                FoxtroApp(viewModel = viewModel)
            }
        }
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshConnectivity()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (stream != null) {
                    viewModel.analyzeDocument(stream)
                } else {
                    intent.getStringExtra(Intent.EXTRA_TEXT)
                        ?.takeIf { it.isNotBlank() }
                        ?.let { viewModel.analyzeText(it, sourceType = "COMPARTIDO") }
                }
            }

            Intent.ACTION_VIEW -> {
                intent.data?.let { viewModel.analyzeDocument(it) }
            }
        }
    }
}

@Composable
private fun FoxtroApp(viewModel: VentarioViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(state.settings.keepScreenOn) {
        if (state.settings.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let(viewModel::analyzeImage)
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let(viewModel::analyzeDocument)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.analyzeImage(uri)
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val uri = createCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permiso de cámara denegado. Puedes usar Galería o PDF.")
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.retryPendingApkInstallIfPermitted()
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is VentarioEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is VentarioEvent.CopyToClipboard -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Informe PEA", event.text))
                    snackbarHostState.showSnackbar("Informe copiado para WhatsApp")
                }
                is VentarioEvent.SharePdf -> sharePdf(context, event.file)
                is VentarioEvent.InstallApk -> {
                    runCatching {
                        context.startActivity(GitHubUpdateService.buildInstallIntent(context, event.file))
                    }.onFailure {
                        snackbarHostState.showSnackbar("No se pudo abrir el instalador de Android.")
                    }
                }
                VentarioEvent.RequestUnknownSourcesPermission -> {
                    runCatching {
                        unknownSourcesLauncher.launch(
                            GitHubUpdateService.buildUnknownSourcesSettingsIntent(context),
                        )
                    }.onFailure {
                        snackbarHostState.showSnackbar(
                            "Abre Ajustes del sistema y permite instalar apps desconocidas.",
                        )
                    }
                }
                is VentarioEvent.OpenUrl -> {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.url)))
                    }.onFailure {
                        snackbarHostState.showSnackbar("No se encontró un navegador para abrir el enlace.")
                    }
                }
                VentarioEvent.Haptic -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    val connectivityLabel = when (state.connectivity) {
        ConnectivityState.ONLINE_WIFI -> "Wi-Fi"
        ConnectivityState.ONLINE_CELLULAR -> "Datos"
        ConnectivityState.OFFLINE -> "Offline"
    }

    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * state.settings.textSize.scale,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            FoxtroPoster(
                poster = state.settings.poster,
                modifier = Modifier.fillMaxSize(),
            )
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = VentarioColors.OledBlack) {
                FoxtroTopBar(
                    stationLabel = state.inventory.stationLabel,
                    peaStand = state.result?.peaStand ?: state.standDraft.orEmpty(),
                    onEditPeaStand = viewModel::openPeaStandDialog,
                    modifier = Modifier.statusBarsPadding(),
                )
            }
        },
        bottomBar = {
            FoxtroBottomBar(
                selectedTab = state.selectedTab,
                historyCount = state.history.size,
                onSelectTab = viewModel::selectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Transparent),
        ) {
            when (state.selectedTab) {
                FoxtroTab.ANALYZER -> ChatHomeScreen(
                    state = state,
                    onCaptureCamera = ::launchCamera,
                    onPickGallery = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onPickDocument = {
                        documentLauncher.launch(arrayOf("application/pdf", "text/*", "image/*"))
                    },
                    onOpenPasteDialog = viewModel::openPasteDialog,
                    onSelectSample = viewModel::analyzeSample,
                    onClearResult = viewModel::clearResult,
                    onUldItemClick = viewModel::openCategorySheet,
                    onSaveReport = viewModel::saveCurrentReport,
                    onCopyWhatsApp = viewModel::copyWhatsAppText,
                    onExportPdf = viewModel::exportPdf,
                    onSendText = { text -> viewModel.analyzeText(text) },
                    onEditPeaStand = viewModel::openPeaStandDialog,
                    onConsultAi = viewModel::consultAiForCurrentResult,
                    onGoToUpdateSettings = { viewModel.selectTab(FoxtroTab.SETTINGS) },
                    onUpdateNow = viewModel::downloadAndInstallUpdate,
                    onDismissUpdateBanner = viewModel::dismissUpdateBanner,
                )

                FoxtroTab.PJ -> PjDutyScreen(
                    dateKey = state.pjDate,
                    isToday = state.pjDate == state.pjToday,
                    duties = state.pjDuties,
                    siataSyncing = state.pjSiataSyncing,
                    onPreviousDay = { viewModel.changePjDate(-1) },
                    onNextDay = { viewModel.changePjDate(1) },
                    onToday = viewModel::goToTodayPj,
                    onTogglePresence = viewModel::togglePjPresence,
                    onToggleDayOff = viewModel::togglePjDayOff,
                    onScheduleCodigo = viewModel::schedulePjCodigo,
                    onStartCodigoNow = viewModel::startPjCodigoNow,
                    onClearCodigo = viewModel::clearPjCodigo,
                    onSyncSiata = viewModel::syncPjSiata,
                    onLookupSiata = viewModel::lookupPjSiata,
                    onClearSiata = viewModel::clearPjSiata,
                    onAssignAirline = viewModel::setPjAirline,
                    onSetFlightNumber = viewModel::setPjFlightNumber,
                    onSetWorkArea = viewModel::setPjWorkArea,
                    onToggleErrand = viewModel::togglePjErrand,
                    onSetNotes = viewModel::setPjNotes,
                )

                FoxtroTab.HISTORY -> HistoryScreen(
                    reports = state.history,
                    confirmDelete = state.settings.confirmDelete,
                    onOpenReport = viewModel::openHistoryReport,
                    onExportPdf = viewModel::exportHistoryPdf,
                    onDeleteReport = viewModel::deleteHistoryReport,
                )

                FoxtroTab.EQUIPMENT -> EquipmentGuideScreen(
                    fullLockAvailable = state.inventory.fullLockAvailable,
                    standardAvailable = state.inventory.standardAvailable,
                    containerDolliesAvailable = state.inventory.containerDolliesAvailable,
                    bulkCartsAvailable = state.inventory.bulkCartsAvailable,
                    dedicateMailDolly = state.inventory.dedicateMailDolly,
                    stationLabel = state.inventory.stationLabel,
                    supervisorName = state.inventory.supervisorName,
                    onSaveInventory = viewModel::saveInventory,
                )

                FoxtroTab.SETTINGS -> SettingsScreen(
                    settings = state.settings,
                    connectivityLabel = connectivityLabel,
                    connectivity = state.connectivity,
                    historyCount = state.history.size,
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    checkingUpdate = state.checkingUpdate,
                    updateCheckResult = state.updateCheckResult,
                    downloadingUpdate = state.downloadingUpdate,
                    downloadProgress = state.downloadProgress,
                    hasGitHubToken = state.hasGitHubToken,
                    onCheckUpdates = { viewModel.checkForGitHubUpdates(manual = true) },
                    onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
                    onSaveGitHubToken = viewModel::saveGitHubToken,
                    onClearGitHubToken = viewModel::clearGitHubToken,
                    onOpenGitHubReleases = viewModel::openGitHubReleases,
                    onAutoSaveChange = viewModel::setAutoSaveReports,
                    onConfirmDeleteChange = viewModel::setConfirmDelete,
                    onKeepScreenOnChange = viewModel::setKeepScreenOn,
                    onHapticsChange = viewModel::setHapticFeedback,
                    onShowSamplesChange = viewModel::setShowSamplesOnHome,
                    onTextSizeChange = viewModel::setTextSize,
                    onPosterChange = viewModel::setPoster,
                    aiKeys = state.aiKeys,
                    aiModels = state.aiModels,
                    aiSelectedModels = state.aiSelectedModels,
                    aiModelLoading = state.aiModelLoading,
                    aiModelErrors = state.aiModelErrors,
                    onSaveAiKey = viewModel::saveAiKey,
                    onDeleteAiKey = viewModel::deleteAiKey,
                    onTestSavedAiKey = viewModel::testSavedAiKey,
                    onDetectAiModels = viewModel::detectAiModels,
                    onSelectAiModel = viewModel::selectAiModel,
                    onResetSettings = viewModel::resetSettings,
                )
            }
        }
    }
        }
    }

    if (state.showPasteDialog) {
        PasteLirDialog(
            onDismiss = viewModel::dismissPasteDialog,
            onAnalyzeText = { text -> viewModel.analyzeText(text) },
        )
    }

    if (state.showPeaStandDialog) {
        PeaStandDialog(
            currentStand = state.result?.peaStand ?: state.standDraft.orEmpty(),
            onDismiss = viewModel::dismissPeaStandDialog,
            onConfirmStand = viewModel::setPeaStand,
        )
    }

    state.editingItem?.let { item ->
        UldCategoryOverrideSheet(
            item = item,
            onSelectCategory = { category -> viewModel.overrideCategory(item, category) },
            onDismiss = viewModel::dismissCategorySheet,
        )
    }

    if (state.isProcessing && state.selectedTab != FoxtroTab.ANALYZER) {
        ProcessingDialog(label = state.processingLabel ?: "Procesando documento...")
    }

    state.errorMessage?.let { message ->
        ErrorDialog(
            message = message,
            onDismiss = viewModel::dismissError,
        )
    }
}

@Composable
private fun ProcessingDialog(label: String) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        OledCard(
            containerColor = VentarioColors.SurfaceDark,
            borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.5f),
            contentPadding = PaddingValues(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(
                    color = VentarioColors.CyanFullLock,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(42.dp),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Procesamiento 100% offline en el dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ErrorDialog(message: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        OledCard(
            containerColor = VentarioColors.SurfaceDark,
            borderColor = VentarioColors.CriticalRed.copy(alpha = 0.5f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = VentarioColors.CriticalRed,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No se pudo analizar el documento",
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VentarioColors.CyanFullLock,
                        contentColor = VentarioColors.OledBlack,
                    ),
                ) {
                    Text(text = "Entendido")
                }
            }
        }
    }
}

private fun createCameraUri(context: Context): Uri {
    val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File.createTempFile("lir_capture_", ".jpg", cameraDir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
}

private fun sharePdf(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Informe PEA ${file.nameWithoutExtension}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir informe PEA"))
    }
}
