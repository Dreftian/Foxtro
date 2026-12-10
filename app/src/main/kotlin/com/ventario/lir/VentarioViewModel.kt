package com.ventario.lir

import android.app.Application
import android.net.Uri
import android.util.Log
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ventario.lir.data.ai.AiKeyTester
import com.ventario.lir.data.ai.AiLirAssessment
import com.ventario.lir.data.ai.AiLirPromptBuilder
import com.ventario.lir.data.ai.AiLirService
import com.ventario.lir.data.ai.AiModelCatalog
import com.ventario.lir.data.ai.AiModelCatalogService
import com.ventario.lir.data.export.PeaReportExporter
import com.ventario.lir.data.local.EquipmentInventoryEntity
import com.ventario.lir.data.local.PeaReportEntity
import com.ventario.lir.data.local.PjDutyEntity
import com.ventario.lir.data.local.VentarioDatabase
import com.ventario.lir.data.network.ConnectivityObserver
import com.ventario.lir.data.network.ConnectivityState
import com.ventario.lir.data.ocr.OfflineOcrEngine
import com.ventario.lir.data.pdf.OfflinePdfExtractor
import com.ventario.lir.data.prefs.AiKeyStore
import com.ventario.lir.data.prefs.AiProvider
import com.ventario.lir.data.prefs.AppPreferences
import com.ventario.lir.data.prefs.FoxtroSettings
import com.ventario.lir.data.prefs.FoxtroPoster
import com.ventario.lir.data.prefs.FoxtroTextSize
import com.ventario.lir.data.prefs.GitHubTokenStore
import com.ventario.lir.data.siata.SiataService
import com.ventario.lir.data.update.GitHubUpdateService
import com.ventario.lir.data.update.RELEASES_PAGE_URL
import com.ventario.lir.data.update.UpdateCheckResult
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.InventoryConfig
import com.ventario.lir.domain.LirParser
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.ParsedLirResult
import com.ventario.lir.domain.PjCodigo
import com.ventario.lir.domain.PjErrands
import com.ventario.lir.domain.PjRoster
import com.ventario.lir.domain.PjSiata
import com.ventario.lir.domain.PjWorkArea
import com.ventario.lir.domain.SampleLirs
import com.ventario.lir.domain.UldItem
import com.ventario.lir.ui.components.FoxtroTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** One-shot UI effects that require an Activity (clipboard, share sheet, snackbar). */
sealed interface VentarioEvent {
    data class Message(val text: String) : VentarioEvent
    data class CopyToClipboard(val text: String) : VentarioEvent
    data class SharePdf(val file: File) : VentarioEvent
    data class InstallApk(val file: File) : VentarioEvent
    data object RequestUnknownSourcesPermission : VentarioEvent
    data class OpenUrl(val url: String) : VentarioEvent
    data object Haptic : VentarioEvent
}

/** Immutable screen state for the whole Foxtro PEA session. */
data class VentarioUiState(
    val selectedTab: FoxtroTab = FoxtroTab.ANALYZER,
    val result: ParsedLirResult? = null,
    val history: List<PeaReportEntity> = emptyList(),
    val pjDate: String = LocalDate.now().toString(),
    val pjToday: String = LocalDate.now().toString(),
    val pjDuties: Map<String, PjDutyEntity> = emptyMap(),
    val pjSiataSyncing: Boolean = false,
    val inventory: EquipmentInventoryEntity = EquipmentInventoryEntity(),
    val settings: FoxtroSettings = FoxtroSettings(),
    val aiKeys: Map<AiProvider, String?> = emptyMap(),
    val aiModels: Map<AiProvider, AiModelCatalog> = emptyMap(),
    val aiSelectedModels: Map<AiProvider, String> = emptyMap(),
    val aiModelLoading: Set<AiProvider> = emptySet(),
    val aiModelErrors: Map<AiProvider, String> = emptyMap(),
    val aiAssessment: AiLirAssessment? = null,
    val aiAssessmentLoading: Boolean = false,
    val aiAssessmentError: String? = null,
    val connectivity: ConnectivityState = ConnectivityState.OFFLINE,
    val standDraft: String? = null,
    val isProcessing: Boolean = false,
    val processingLabel: String? = null,
    val errorMessage: String? = null,
    val currentSourceType: String = "TEXTO",
    val currentReportId: Long? = null,
    val isSavedToHistory: Boolean = false,
    val showPasteDialog: Boolean = false,
    val showPeaStandDialog: Boolean = false,
    val editingItem: UldItem? = null,
    val checkingUpdate: Boolean = false,
    val updateCheckResult: UpdateCheckResult? = null,
    val updateBannerDismissed: Boolean = false,
    val downloadingUpdate: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkFile: File? = null,
    val hasGitHubToken: Boolean = false,
) {
    val inventoryConfig: InventoryConfig
        get() = InventoryConfig(
            fullLockPalletDolliesAvailable = inventory.fullLockAvailable,
            standardPalletDolliesAvailable = inventory.standardAvailable,
            containerDolliesAvailable = inventory.containerDolliesAvailable,
            bulkCartsAvailable = inventory.bulkCartsAvailable,
            dedicateMailDolly = inventory.dedicateMailDolly,
        )
}

/**
 * Owns the full offline workflow: file ingestion (PDF/image/text), OCR, parsing,
 * live inventory recalculation, Room history, and report exports.
 */
class VentarioViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val dao = VentarioDatabase.getInstance(context).peaReportDao()
    private val pjDao = VentarioDatabase.getInstance(context).pjDutyDao()
    private val connectivityObserver = ConnectivityObserver(context)
    private val ocrEngine = OfflineOcrEngine()
    private val pdfExtractor = OfflinePdfExtractor(ocrEngine)
    private val preferences = AppPreferences(context)
    private var analysisJob: Job? = null
    private val aiKeyStore = AiKeyStore(context)
    private val gitHubTokenStore = GitHubTokenStore(context)
    private var pendingInstallApk: File? = null
    private val pjSaveJobs = mutableMapOf<String, Job>()

    private val _state = MutableStateFlow(VentarioUiState())
    val state: StateFlow<VentarioUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<VentarioEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<VentarioEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            dao.observeAllReports().collect { reports ->
                _state.update { it.copy(history = reports) }
            }
        }
        viewModelScope.launch {
            dao.observeInventory().collect { entity ->
                val inventory = entity ?: EquipmentInventoryEntity()
                _state.update { current ->
                    val recalculated = current.result?.let { result ->
                        LirParser.recalculate(
                            result = result,
                            inventoryConfig = inventory.toConfig(),
                            peaStand = result.peaStand,
                        )
                    }
                    current.copy(
                        inventory = inventory,
                        result = recalculated,
                        isSavedToHistory = if (recalculated != current.result) {
                            false
                        } else {
                            current.isSavedToHistory
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            _state
                .map { it.pjDate }
                .distinctUntilChanged()
                .collectLatest { date ->
                    pjDao.observeDutiesForDate(date).collect { duties ->
                        _state.update { current ->
                            if (current.pjDate == date) {
                                current.copy(pjDuties = duties.associateBy { it.memberId })
                            } else {
                                current
                            }
                        }
                        // Catch up on an automatic código that expired while the app was closed.
                        if (date == _state.value.pjToday) completeExpiredPjCodigos()
                    }
                }
        }
        viewModelScope.launch {
            connectivityObserver.state.collect { connectivity ->
                _state.update { it.copy(connectivity = connectivity) }
                if (connectivity.isOnline) {
                    autoDetectMissingModels()
                    autoCheckUpdatesIfNeeded()
                }
            }
        }
        viewModelScope.launch {
            gitHubTokenStore.hasToken.collect { hasToken ->
                _state.update { it.copy(hasGitHubToken = hasToken) }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(PJ_CODIGO_TICK_MS)
                completeExpiredPjCodigos()
            }
        }
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _state.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            aiKeyStore.maskedKeys.collect { keys ->
                _state.update { it.copy(aiKeys = keys) }
                if (connectivityObserver.state.value.isOnline) {
                    autoDetectMissingModels()
                }
            }
        }
        viewModelScope.launch {
            aiKeyStore.selectedModels.collect { selected ->
                _state.update { it.copy(aiSelectedModels = selected) }
            }
        }
    }

    fun refreshConnectivity() {
        connectivityObserver.refresh()
    }

    private fun autoDetectMissingModels() {
        val snapshot = _state.value
        snapshot.aiKeys.forEach { (provider, maskedKey) ->
            if (maskedKey != null &&
                snapshot.aiModels[provider] == null &&
                provider !in snapshot.aiModelLoading
            ) {
                detectAiModels(provider)
            }
        }
    }

    fun selectTab(tab: FoxtroTab) {
        val today = LocalDate.now().toString()
        _state.update { current ->
            val nextDate = if (tab == FoxtroTab.PJ && current.pjDate == current.pjToday) {
                today
            } else {
                current.pjDate
            }
            current.copy(
                selectedTab = tab,
                pjDate = nextDate,
                pjToday = today,
                pjDuties = if (nextDate != current.pjDate) emptyMap() else current.pjDuties,
            )
        }
        if (tab == FoxtroTab.PJ) autoSyncPjSiataIfNeeded()
    }

    fun changePjDate(offsetDays: Long) {
        _state.update { current ->
            val nextDate = runCatching {
                LocalDate.parse(current.pjDate).plusDays(offsetDays).toString()
            }.getOrElse { LocalDate.now().toString() }
            current.copy(pjDate = nextDate, pjDuties = emptyMap())
        }
    }

    fun goToTodayPj() {
        val today = LocalDate.now().toString()
        _state.update { current ->
            current.copy(
                pjDate = today,
                pjToday = today,
                pjDuties = if (current.pjDate != today) emptyMap() else current.pjDuties,
            )
        }
    }

    fun togglePjPresence(memberId: String) {
        val willBePresent = _state.value.pjDuties[memberId]?.present != true
        updatePjDuty(memberId, immediate = true) { duty ->
            val present = !duty.present
            val now = System.currentTimeMillis()
            duty.copy(
                present = present,
                // Presence and rest are mutually exclusive.
                dayOff = if (present) false else duty.dayOff,
                checkInEpochMs = if (present) now else null,
                codigoStartEpochMs = if (present) duty.codigoStartEpochMs else null,
            )
        }
        if (willBePresent && _state.value.settings.hapticFeedback) {
            _events.tryEmit(VentarioEvent.Haptic)
        }
    }

    /** Marks the crew member as resting today; rest wins over presence and código. */
    fun togglePjDayOff(memberId: String) {
        val willBeOff = _state.value.pjDuties[memberId]?.dayOff != true
        updatePjDuty(memberId, immediate = true) { duty ->
            if (willBeOff) {
                duty.copy(
                    dayOff = true,
                    present = false,
                    checkInEpochMs = null,
                    codigoStartEpochMs = null,
                    workArea = "",
                )
            } else {
                duty.copy(dayOff = false)
            }
        }
    }

    /**
     * Programs the one-hour código at the exact time chosen by the operator.
     * Only today's live board is accepted; a time already in the past starts now.
     */
    fun schedulePjCodigo(memberId: String, hour: Int, minute: Int) {
        val state = _state.value
        if (state.pjDate != state.pjToday) {
            _events.tryEmit(VentarioEvent.Message("El código se programa solo para hoy."))
            return
        }
        val duty = state.pjDuties[memberId] ?: return
        if (!duty.present || duty.dayOff) return

        val today = runCatching { LocalDate.parse(state.pjDate) }.getOrElse { LocalDate.now() }
        val now = System.currentTimeMillis()
        val chosen = ZonedDateTime.of(
            today,
            LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)),
            ZoneId.systemDefault(),
        ).toInstant().toEpochMilli()
        val start = if (chosen <= now) now else chosen
        updatePjDuty(memberId, immediate = true) { current ->
            current.copy(codigoStartEpochMs = start)
        }
    }

    fun startPjCodigoNow(memberId: String) {
        val duty = _state.value.pjDuties[memberId] ?: return
        if (!duty.present || duty.dayOff) return
        if (_state.value.pjDate != _state.value.pjToday) {
            _events.tryEmit(VentarioEvent.Message("El código se programa solo para hoy."))
            return
        }
        updatePjDuty(memberId, immediate = true) { current ->
            current.copy(codigoStartEpochMs = System.currentTimeMillis())
        }
    }

    fun clearPjCodigo(memberId: String) {
        updatePjDuty(memberId, immediate = true) { duty ->
            duty.copy(codigoStartEpochMs = null)
        }
    }

    /**
     * When the chosen hour ends, send the crew member back to PEA if no other
     * area was assigned manually. Runs only for today's live record.
     */
    private fun completeExpiredPjCodigos() {
        val state = _state.value
        if (state.pjDate != state.pjToday) return
        val now = System.currentTimeMillis()
        state.pjDuties.values.forEach { duty ->
            if (!duty.present || duty.dayOff) return@forEach
            if (duty.workArea.isNotEmpty()) return@forEach
            if (!PjCodigo.isFinished(duty.codigoStartEpochMs, now)) return@forEach
            updatePjDuty(duty.memberId, immediate = true) { current ->
                current.copy(workArea = PjWorkArea.PEA.name)
            }
        }
    }

    /**
     * Keeps the PJ board fresh without hammering SIATA: on the first PJ open and
     * at most every 15 minutes, while the app is online and on today's record.
     */
    private fun autoSyncPjSiataIfNeeded() {
        val state = _state.value
        if (state.pjDate != state.pjToday) return
        if (!state.connectivity.isOnline) return
        if (state.pjSiataSyncing) return
        val lastSync = state.pjDuties.values
            .mapNotNull { it.siataCheckedAtEpochMs }
            .maxOrNull()
            ?: 0L
        val now = System.currentTimeMillis()
        if (lastSync > 0L && now - lastSync < PJ_SIATA_AUTO_SYNC_MS) return
        syncPjSiata()
    }

    /**
     * Pulls the public SIATA board and links the local roster by DNI first,
     * then by both surnames. Unmatched members stay untouched so nothing is invented.
     */
    fun syncPjSiata() {
        val state = _state.value
        if (state.pjSiataSyncing) return
        if (state.pjDate != state.pjToday) {
            _events.tryEmit(VentarioEvent.Message("Ve al día de hoy para sincronizar SIATA."))
            return
        }
        if (!state.connectivity.isOnline) {
            _events.tryEmit(VentarioEvent.Message("Sin conexión. SIATA necesita internet."))
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(pjSiataSyncing = true) }
            try {
                val people = SiataService.fetchRoster()
                var linked = 0
                var missing = 0
                PjRoster.members.forEach { member ->
                    val current = _state.value.pjDuties[member.id]
                    val match = current?.siataDni
                        ?.takeIf { it.isNotBlank() }
                        ?.let { PjSiata.findMatchByDni(it, people) }
                        ?: PjSiata.findMatch(member.name, people)
                    if (match == null) {
                        missing++
                        return@forEach
                    }
                    linked++
                    updatePjDuty(member.id, immediate = true) { duty ->
                        duty.copy(
                            dayOff = duty.dayOff || (match.isDayOff && !duty.present),
                            siataDni = match.dni,
                            siataName = match.name,
                            siataArea = PjSiata.AREA_LABEL,
                            siataCargo = match.category,
                            siataShift = match.shift,
                            siataSituation = match.situation,
                            siataAttendance = match.attendance,
                            siataCheckedAtEpochMs = System.currentTimeMillis(),
                        )
                    }
                }
                val message = buildString {
                    append("SIATA: $linked de ${PjRoster.members.size} vinculados")
                    if (missing > 0) append(" · $missing sin coincidencia")
                }
                _events.tryEmit(VentarioEvent.Message(message))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _events.tryEmit(
                    VentarioEvent.Message(error.message ?: "No se pudo consultar SIATA."),
                )
            } finally {
                _state.update { it.copy(pjSiataSyncing = false) }
            }
        }
    }

    /** Removes the SIATA link and its cached attendance from this device. */
    fun clearPjSiata(memberId: String) {
        if (PjRoster.memberById(memberId) == null) return
        updatePjDuty(memberId, immediate = true) { duty ->
            duty.copy(
                siataDni = "",
                siataName = "",
                siataArea = "",
                siataCargo = "",
                siataShift = "",
                siataSituation = "",
                siataAttendance = "",
                siataCheckedAtEpochMs = null,
            )
        }
    }

    /** Links one crew member to an exact SIATA DNI and refreshes today's marks. */
    fun lookupPjSiata(memberId: String, dni: String) {
        val state = _state.value
        if (PjRoster.memberById(memberId) == null) return
        if (state.pjDate != state.pjToday) {
            _events.tryEmit(VentarioEvent.Message("Ve al día de hoy para consultar SIATA."))
            return
        }
        if (!state.connectivity.isOnline) {
            _events.tryEmit(VentarioEvent.Message("Sin conexión. SIATA necesita internet."))
            return
        }
        val cleanDni = dni.filter { it.isDigit() }
        if (cleanDni.length !in 6..10) {
            _events.tryEmit(VentarioEvent.Message("Escribe un DNI válido de 6 a 10 dígitos."))
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(pjSiataSyncing = true) }
            try {
                val lookup = SiataService.lookupByDni(cleanDni)
                if (lookup == null) {
                    _events.tryEmit(VentarioEvent.Message("SIATA no reconoce el DNI $cleanDni."))
                    return@launch
                }
                val person = lookup.person
                updatePjDuty(memberId, immediate = true) { duty ->
                    duty.copy(
                        dayOff = duty.dayOff || (person.isDayOff && !duty.present),
                        siataDni = person.dni,
                        siataName = person.name,
                        siataArea = lookup.area,
                        siataCargo = lookup.cargo.ifBlank { person.category },
                        siataShift = person.shift,
                        siataSituation = person.situation,
                        siataAttendance = person.attendance,
                        siataCheckedAtEpochMs = System.currentTimeMillis(),
                    )
                }
                val suffix = when {
                    lookup.entryMark != null -> " · ingresó ${lookup.entryMark}"
                    else -> " · sin marca de ingreso hoy"
                }
                _events.tryEmit(
                    VentarioEvent.Message("SIATA: ${person.name}$suffix"),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _events.tryEmit(
                    VentarioEvent.Message(error.message ?: "No se pudo consultar el DNI."),
                )
            } finally {
                _state.update { it.copy(pjSiataSyncing = false) }
            }
        }
    }

    fun setPjAirline(memberId: String, airline: Airline?) {
        updatePjDuty(memberId, immediate = true) { duty ->
            duty.copy(
                airlineCode = airline
                    ?.takeIf { it != Airline.UNKNOWN }
                    ?.name
                    .orEmpty(),
            )
        }
    }

    fun setPjFlightNumber(memberId: String, flightNumber: String) {
        updatePjDuty(memberId) { duty ->
            duty.copy(flightNumber = flightNumber.trim().take(12))
        }
    }

    fun setPjWorkArea(memberId: String, area: PjWorkArea?) {
        updatePjDuty(memberId, immediate = true) { duty ->
            duty.copy(workArea = area?.name.orEmpty())
        }
    }

    fun togglePjErrand(memberId: String, errand: String) {
        updatePjDuty(memberId, immediate = true) { duty ->
            val selected = PjErrands.decode(duty.errandTags)
            val next = if (errand in selected) selected - errand else selected + errand
            duty.copy(errandTags = PjErrands.encode(next))
        }
    }

    fun setPjNotes(memberId: String, notes: String) {
        updatePjDuty(memberId) { duty ->
            duty.copy(notes = notes.take(PJ_MAX_NOTES_LENGTH))
        }
    }

    private fun updatePjDuty(
        memberId: String,
        immediate: Boolean = false,
        transform: (PjDutyEntity) -> PjDutyEntity,
    ) {
        if (PjRoster.memberById(memberId) == null) return
        val date = _state.value.pjDate
        val current = _state.value.pjDuties[memberId]
            ?: PjDutyEntity(memberId = memberId, dutyDate = date)
        val updated = transform(current).copy(
            memberId = memberId,
            dutyDate = date,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        _state.update { state ->
            if (state.pjDate == date) {
                state.copy(pjDuties = state.pjDuties + (memberId to updated))
            } else {
                state
            }
        }

        val jobKey = "$date|$memberId"
        pjSaveJobs.remove(jobKey)?.cancel()
        pjSaveJobs[jobKey] = viewModelScope.launch {
            try {
                if (!immediate) delay(PJ_SAVE_DEBOUNCE_MS)
                pjDao.upsertDuty(updated)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _events.emit(VentarioEvent.Message("No se pudo guardar el registro PJ."))
            } finally {
                pjSaveJobs.remove(jobKey)
            }
        }
    }

    fun openPasteDialog() {
        _state.update { it.copy(showPasteDialog = true) }
    }

    fun dismissPasteDialog() {
        _state.update { it.copy(showPasteDialog = false) }
    }

    fun openPeaStandDialog() {
        _state.update { it.copy(showPeaStandDialog = true) }
    }

    fun dismissPeaStandDialog() {
        _state.update { it.copy(showPeaStandDialog = false) }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    /** Returns to the welcome import deck without touching saved history. */
    fun clearResult() {
        _state.update {
            it.copy(
                result = null,
                currentReportId = null,
                isSavedToHistory = false,
                currentSourceType = "TEXTO",
                aiAssessment = null,
                aiAssessmentLoading = false,
                aiAssessmentError = null,
                errorMessage = null,
            )
        }
    }

    fun setAutoSaveReports(enabled: Boolean) {
        preferences.update { it.copy(autoSaveReports = enabled) }
    }

    fun setConfirmDelete(enabled: Boolean) {
        preferences.update { it.copy(confirmDelete = enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        preferences.update { it.copy(keepScreenOn = enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        preferences.update { it.copy(hapticFeedback = enabled) }
    }

    fun setShowSamplesOnHome(enabled: Boolean) {
        preferences.update { it.copy(showSamplesOnHome = enabled) }
    }

    fun setTextSize(size: FoxtroTextSize) {
        preferences.update { it.copy(textSize = size) }
    }

    fun setPoster(poster: FoxtroPoster) {
        preferences.update { it.copy(poster = poster) }
    }

    fun saveAiKey(provider: AiProvider, key: String) {
        aiKeyStore.save(provider, key)
        if (key.isNotBlank()) {
            detectAiModels(provider)
        }
    }

    fun deleteAiKey(provider: AiProvider) {
        aiKeyStore.delete(provider)
        _state.update {
            it.copy(
                aiModels = it.aiModels - provider,
                aiSelectedModels = it.aiSelectedModels - provider,
                aiModelErrors = it.aiModelErrors - provider,
            )
        }
    }

    fun detectAiModels(provider: AiProvider) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    aiModelLoading = it.aiModelLoading + provider,
                    aiModelErrors = it.aiModelErrors - provider,
                )
            }
            val key = withContext(Dispatchers.IO) { aiKeyStore.reveal(provider) }
            if (key.isNullOrBlank()) {
                _state.update {
                    it.copy(
                        aiModelLoading = it.aiModelLoading - provider,
                        aiModelErrors = it.aiModelErrors + (provider to "Guarda una clave primero."),
                    )
                }
                return@launch
            }

            val result = AiModelCatalogService.fetch(provider, key)
            result.fold(
                onSuccess = { catalog ->
                    val current = aiKeyStore.selectedModels.value[provider]
                    val selected = current?.takeIf { id -> catalog.models.any { it.id == id } }
                        ?: catalog.recommendedId
                    if (selected != null) {
                        aiKeyStore.saveSelectedModel(provider, selected)
                    }
                    _state.update { state ->
                        state.copy(
                            aiModelLoading = state.aiModelLoading - provider,
                            aiModels = state.aiModels + (provider to catalog),
                            aiModelErrors = state.aiModelErrors - provider,
                            aiSelectedModels = if (selected != null) {
                                state.aiSelectedModels + (provider to selected)
                            } else {
                                state.aiSelectedModels
                            },
                        )
                    }
                    _events.tryEmit(
                        VentarioEvent.Message(
                            "${provider.displayName}: ${catalog.models.size} modelos detectados · " +
                                (catalog.recommended?.displayName ?: "sin recomendación"),
                        ),
                    )
                },
                onFailure = { error ->
                    _state.update { state ->
                        state.copy(
                            aiModelLoading = state.aiModelLoading - provider,
                            aiModelErrors = state.aiModelErrors + (
                                provider to (error.message ?: "No se pudieron detectar modelos.")
                                ),
                        )
                    }
                },
            )
        }
    }

    fun selectAiModel(provider: AiProvider, modelId: String) {
        aiKeyStore.saveSelectedModel(provider, modelId)
    }

    fun testSavedAiKey(provider: AiProvider) {
        viewModelScope.launch {
            val key = withContext(Dispatchers.IO) { aiKeyStore.reveal(provider) }
            if (key.isNullOrBlank()) {
                _events.tryEmit(VentarioEvent.Message("No hay una clave guardada para ${provider.displayName}."))
                return@launch
            }
            val result = AiKeyTester.test(provider, key)
            val message = result.fold(
                onSuccess = { "${provider.displayName}: $it" },
                onFailure = { "${provider.displayName}: ${it.message ?: "No se pudo validar la clave."}" },
            )
            _events.tryEmit(VentarioEvent.Message(message))
            if (result.isSuccess) {
                detectAiModels(provider)
            }
        }
    }

    fun consultAiForCurrentResult() {
        val snapshot = _state.value
        val result = snapshot.result ?: return
        if (!snapshot.connectivity.isOnline) {
            _state.update { it.copy(aiAssessmentError = "Se necesita internet solo para la segunda opinión IA.") }
            return
        }
        val provider = AiProvider.entries.firstOrNull { snapshot.aiKeys[it] != null }
        if (provider == null) {
            _state.update { it.copy(aiAssessmentError = "Configura una clave de IA en Ajustes.") }
            return
        }
        val modelId = snapshot.aiSelectedModels[provider]
            ?: snapshot.aiModels[provider]?.recommendedId
        if (modelId.isNullOrBlank()) {
            _state.update { it.copy(aiAssessmentError = "Detecta y selecciona un modelo de IA.") }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    aiAssessmentLoading = true,
                    aiAssessmentError = null,
                )
            }
            val key = withContext(Dispatchers.IO) { aiKeyStore.reveal(provider) }
            if (key.isNullOrBlank()) {
                _state.update {
                    it.copy(
                        aiAssessmentLoading = false,
                        aiAssessmentError = "La clave de ${provider.displayName} no está disponible.",
                    )
                }
                return@launch
            }

            val prompt = AiLirPromptBuilder.build(result)
            AiLirService.analyze(provider, modelId, key, prompt)
                .onSuccess { assessment ->
                    val local = result.gseReport
                    val agrees = assessment.standardPallets == local.palletDolliesStandardRequired &&
                        assessment.fullLockPallets == local.palletDolliesFullLocksRequired &&
                        assessment.dollys == local.containerDolliesRequired &&
                        (
                            assessment.bulkCarts == local.bulkCartsRequired ||
                                assessment.bulkCarts == local.bulkCartsRecommended
                            )
                    _state.update {
                        it.copy(
                            aiAssessmentLoading = false,
                            aiAssessment = assessment.copy(agreesWithLocal = agrees),
                            aiAssessmentError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            aiAssessmentLoading = false,
                            aiAssessmentError = error.message ?: "La IA no pudo analizar el LIR.",
                        )
                    }
                }
        }
    }

    fun resetSettings() {
        preferences.reset()
        _events.tryEmit(VentarioEvent.Message("Preferencias restablecidas"))
    }

    private fun autoCheckUpdatesIfNeeded() {
        val snapshot = _state.value
        val elapsed = System.currentTimeMillis() - preferences.lastUpdateCheckEpochMs
        if (!snapshot.checkingUpdate &&
            snapshot.updateCheckResult == null &&
            elapsed >= AUTO_UPDATE_CHECK_INTERVAL_MS
        ) {
            checkForGitHubUpdates(manual = false)
        }
    }

    fun checkForGitHubUpdates(manual: Boolean = true) {
        if (_state.value.checkingUpdate) return
        if (manual && !_state.value.connectivity.isOnline) {
            val offlineMessage = "Sin conexión a internet para buscar actualizaciones."
            _state.update { current ->
                if (current.updateCheckResult !is UpdateCheckResult.UpdateAvailable) {
                    current.copy(updateCheckResult = UpdateCheckResult.Error(offlineMessage))
                } else {
                    current
                }
            }
            _events.tryEmit(VentarioEvent.Message(offlineMessage))
            return
        }

        _state.update { it.copy(checkingUpdate = true) }
        viewModelScope.launch {
            val token = withContext(Dispatchers.IO) { gitHubTokenStore.getToken() }
            val result = GitHubUpdateService.checkForUpdates(
                currentVersion = BuildConfig.VERSION_NAME,
                token = token,
            )
            preferences.markUpdateChecked()

            _state.update { current ->
                val nextResult = when {
                    manual -> result
                    result is UpdateCheckResult.UpdateAvailable -> result
                    else -> current.updateCheckResult
                }
                val resetDismissed = result is UpdateCheckResult.UpdateAvailable
                current.copy(
                    checkingUpdate = false,
                    updateCheckResult = nextResult,
                    updateBannerDismissed = if (resetDismissed) false else current.updateBannerDismissed,
                )
            }

            if (manual) {
                val message = when (result) {
                    is UpdateCheckResult.UpdateAvailable ->
                        "Nueva versión ${result.release.tagName} disponible"
                    is UpdateCheckResult.UpToDate ->
                        "Tu app está actualizada (${result.latestTag})"
                    is UpdateCheckResult.Error ->
                        result.message
                }
                _events.emit(VentarioEvent.Message(message))
            }
        }
    }

    fun downloadAndInstallUpdate() {
        if (_state.value.downloadingUpdate) return
        val release = (_state.value.updateCheckResult as? UpdateCheckResult.UpdateAvailable)?.release
            ?: return
        if (!_state.value.connectivity.isOnline) {
            _events.tryEmit(VentarioEvent.Message("Sin conexión a internet para descargar el APK."))
            return
        }

        _state.update {
            it.copy(
                downloadingUpdate = true,
                downloadProgress = 0f,
                downloadedApkFile = null,
            )
        }

        viewModelScope.launch {
            val token = withContext(Dispatchers.IO) { gitHubTokenStore.getToken() }
            val downloadResult = GitHubUpdateService.downloadApk(
                context = context,
                release = release,
                token = token,
            ) { progress ->
                _state.update { it.copy(downloadProgress = progress) }
            }

            downloadResult.fold(
                onSuccess = { file ->
                    _state.update {
                        it.copy(
                            downloadingUpdate = false,
                            downloadProgress = 1f,
                            downloadedApkFile = file,
                        )
                    }
                    if (GitHubUpdateService.canInstallUnknownApps(context)) {
                        pendingInstallApk = null
                        _events.emit(VentarioEvent.InstallApk(file))
                    } else {
                        pendingInstallApk = file
                        _events.emit(
                            VentarioEvent.Message(
                                "Permite \"Instalar apps desconocidas\" para Foxtro para continuar.",
                            ),
                        )
                        _events.emit(VentarioEvent.RequestUnknownSourcesPermission)
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            downloadingUpdate = false,
                            downloadProgress = 0f,
                        )
                    }
                    _events.emit(
                        VentarioEvent.Message(
                            error.message ?: "No se pudo descargar el APK de actualización.",
                        ),
                    )
                },
            )
        }
    }

    fun retryPendingApkInstallIfPermitted() {
        val file = pendingInstallApk ?: _state.value.downloadedApkFile ?: return
        if (!file.exists()) {
            pendingInstallApk = null
            _events.tryEmit(
                VentarioEvent.Message("El APK descargado ya no existe. Descárgalo nuevamente."),
            )
            return
        }
        if (GitHubUpdateService.canInstallUnknownApps(context)) {
            pendingInstallApk = null
            _events.tryEmit(VentarioEvent.InstallApk(file))
        } else {
            _events.tryEmit(
                VentarioEvent.Message(
                    "Permiso para instalar apps desconocidas no concedido.",
                ),
            )
        }
    }

    fun dismissUpdateBanner() {
        _state.update { it.copy(updateBannerDismissed = true) }
    }

    fun saveGitHubToken(rawToken: String) {
        val clean = rawToken.trim()
        if (clean.isEmpty()) {
            _events.tryEmit(VentarioEvent.Message("Ingresa un token de GitHub válido."))
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                gitHubTokenStore.saveToken(clean)
            }
            _events.emit(VentarioEvent.Message("Token de GitHub guardado de forma cifrada"))
            checkForGitHubUpdates(manual = true)
        }
    }

    fun clearGitHubToken() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                gitHubTokenStore.clearToken()
            }
            _state.update { it.copy(updateCheckResult = null) }
            _events.emit(VentarioEvent.Message("Token de GitHub eliminado"))
        }
    }

    fun openGitHubReleases() {
        _events.tryEmit(VentarioEvent.OpenUrl(RELEASES_PAGE_URL))
    }

    fun dismissCategorySheet() {
        _state.update { it.copy(editingItem = null) }
    }

    fun openCategorySheet(item: UldItem) {
        _state.update { it.copy(editingItem = item) }
    }

    private fun launchAnalysis(block: suspend CoroutineScope.() -> Unit) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch(block = block)
    }

    fun analyzeSample(sampleId: String) {
        val sample = SampleLirs.findById(sampleId) ?: return
        analyzeText(sample.rawText, sourceType = "MUESTRA")
    }

    fun analyzeText(rawText: String, sourceType: String = "TEXTO") {
        if (rawText.isBlank()) {
            _state.update { it.copy(errorMessage = "El texto está vacío.") }
            return
        }
        _state.update {
            it.copy(
                showPasteDialog = false,
                isProcessing = true,
                processingLabel = "Interpretando LIR...",
                errorMessage = null,
            )
        }
        launchAnalysis {
            runCatching {
                withContext(Dispatchers.Default) {
                    LirParser.parse(
                        rawText = rawText,
                        peaStand = _state.value.result?.peaStand ?: _state.value.standDraft,
                        inventoryConfig = _state.value.inventoryConfig,
                    )
                }
            }.onSuccess { parsed ->
                presentResult(parsed, sourceType)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failProcessing(error)
            }
        }
    }

    fun analyzeDocument(uri: Uri) {
        launchAnalysis {
            _state.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Abriendo documento...",
                    errorMessage = null,
                )
            }
            val displayName = resolveDisplayName(uri)
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            val isPdf = mimeType.contains("pdf", ignoreCase = true) ||
                displayName.endsWith(".pdf", ignoreCase = true)
            val isImage = mimeType.startsWith("image/") ||
                displayName.matches(Regex(""".*\.(png|jpe?g|webp|bmp|heic)$""", RegexOption.IGNORE_CASE))

            runCatching {
                when {
                    isPdf -> {
                        _state.update { it.copy(processingLabel = "Renderizando PDF y aplicando OCR...") }
                        val extraction = pdfExtractor.extractFromUri(context, uri)
                        if (extraction.extractedText.isBlank()) {
                            error("No se pudo extraer texto del PDF. Verifica que las páginas sean legibles.")
                        }
                        extraction.extractedText
                    }

                    isImage -> {
                        _state.update { it.copy(processingLabel = "Reconociendo imagen con OCR offline...") }
                        val extraction = ocrEngine.recognizeUri(context, uri)
                        if (extraction.text.isBlank()) {
                            error("No se detectó texto en la imagen. Intenta con una foto más nítida y sin reflejos.")
                        }
                        extraction.text
                    }

                    else -> {
                        _state.update { it.copy(processingLabel = "Leyendo documento...") }
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                                reader.readText()
                            } ?: error("No se pudo abrir el archivo seleccionado.")
                        }
                    }
                }
            }.onSuccess { rawText ->
                val sourceType = when {
                    isPdf -> "PDF"
                    isImage -> "IMAGEN"
                    else -> "TEXTO"
                }
                parseExtractedText(rawText, sourceType)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failProcessing(error)
            }
        }
    }

    fun analyzeImage(uri: Uri) {
        launchAnalysis {
            _state.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Reconociendo imagen con OCR offline...",
                    errorMessage = null,
                )
            }
            runCatching {
                val extraction = ocrEngine.recognizeUri(context, uri)
                if (extraction.text.isBlank()) {
                    error("No se detectó texto en la imagen. Intenta con una foto más nítida y sin reflejos.")
                }
                extraction.text
            }.onSuccess { rawText ->
                parseExtractedText(rawText, sourceType = "IMAGEN")
            }.onFailure { error ->
                if (error is CancellationException) throw error
                failProcessing(error)
            }
        }
    }

    private suspend fun parseExtractedText(rawText: String, sourceType: String) {
        _state.update { it.copy(processingLabel = "Calculando equipo GSE...") }
        runCatching {
            withContext(Dispatchers.Default) {
                LirParser.parse(
                    rawText = rawText,
                    peaStand = _state.value.result?.peaStand ?: _state.value.standDraft,
                    inventoryConfig = _state.value.inventoryConfig,
                )
            }
        }.onSuccess { parsed ->
            presentResult(parsed, sourceType)
        }.onFailure { error ->
            if (error is CancellationException) throw error
            failProcessing(error)
        }
    }

    private fun presentResult(parsed: ParsedLirResult, sourceType: String) {
        if (parsed.items.isEmpty() && parsed.bulkItems.isEmpty()) {
            _state.update {
                it.copy(
                    isProcessing = false,
                    processingLabel = null,
                    errorMessage = "No se detectaron posiciones de carga en el documento. " +
                        "Revisa el texto o ajusta la categoría manualmente.",
                )
            }
            return
        }
        _state.update {
            it.copy(
                result = parsed,
                selectedTab = FoxtroTab.ANALYZER,
                isProcessing = false,
                processingLabel = null,
                errorMessage = null,
                currentSourceType = sourceType,
                currentReportId = null,
                isSavedToHistory = false,
                aiAssessment = null,
                aiAssessmentLoading = false,
                aiAssessmentError = null,
            )
        }
        if (_state.value.settings.hapticFeedback) {
            _events.tryEmit(VentarioEvent.Haptic)
        }
        if (_state.value.settings.autoSaveReports) {
            saveCurrentReport()
        }
    }

    private fun failProcessing(error: Throwable) {
        Log.e("Foxtro", "Document analysis failed", error)
        _state.update {
            it.copy(
                isProcessing = false,
                processingLabel = null,
                errorMessage = error.message ?: "Ocurrió un error al procesar el documento.",
            )
        }
    }

    fun setPeaStand(stand: String) {
        val trimmed = stand.trim().uppercase().takeIf { value -> value.isNotBlank() }
        _state.update { current ->
            val result = current.result?.let {
                LirParser.recalculate(
                    result = it.copy(peaStand = trimmed),
                    inventoryConfig = current.inventoryConfig,
                    peaStand = trimmed,
                )
            }
            current.copy(
                showPeaStandDialog = false,
                result = result,
                standDraft = trimmed,
                isSavedToHistory = false,
            )
        }
    }

    fun overrideCategory(item: UldItem, category: LoadCategory) {
        _state.update { current ->
            val result = current.result ?: return@update current.copy(editingItem = null)
            val updatedItems = result.items.map { existing ->
                if (existing.id == item.id) {
                    existing.copy(
                        category = category,
                        isManual = true,
                        isMail = category == LoadCategory.MAIL,
                    )
                } else {
                    existing
                }
            }
            val recalculated = LirParser.recalculate(
                result = result,
                itemsOverride = updatedItems,
                inventoryConfig = current.inventoryConfig,
                peaStand = result.peaStand,
            )
            current.copy(
                result = recalculated,
                editingItem = null,
                isSavedToHistory = false,
            )
        }
    }

    fun saveCurrentReport() {
        val current = _state.value
        val result = current.result ?: return
        if (current.isSavedToHistory) return

        viewModelScope.launch {
            val report = PeaReportEntity(
                id = current.currentReportId ?: 0L,
                createdAtEpochMs = System.currentTimeMillis(),
                airlineCode = result.airline.code,
                airlineName = result.airline.displayName,
                flightNumber = result.flightNumber,
                flightDate = result.flightDate.orEmpty(),
                aircraftType = result.aircraftType.orEmpty(),
                route = result.route.orEmpty(),
                peaStand = result.peaStand,
                palletDolliesFullLocks = result.gseReport.palletDolliesFullLocksRequired,
                palletDolliesStandard = result.gseReport.palletDolliesStandardRequired,
                containerDollies = result.gseReport.containerDolliesRequired,
                mailDollies = result.gseReport.containerDolliesMail,
                bulkCarts = result.gseReport.bulkCartsRequired,
                hasOddAkeCargo = result.gseReport.hasOddAkeCargo,
                sourceType = current.currentSourceType,
                rawText = result.rawText,
                serializedResultJson = PeaReportExporter.toJson(result),
            )
            runCatching { dao.insertReport(report) }
                .onSuccess { id ->
                    _state.update {
                        it.copy(currentReportId = id, isSavedToHistory = true)
                    }
                    _events.emit(VentarioEvent.Message("Informe guardado en el Historial"))
                }
                .onFailure {
                    _events.emit(VentarioEvent.Message("No se pudo guardar el informe."))
                }
        }
    }

    fun openHistoryReport(report: PeaReportEntity) {
        runCatching { PeaReportExporter.fromJson(report.serializedResultJson) }
            .onSuccess { result ->
                _state.update {
                    it.copy(
                        result = result,
                        selectedTab = FoxtroTab.ANALYZER,
                        currentSourceType = report.sourceType,
                        currentReportId = report.id,
                        isSavedToHistory = true,
                        aiAssessment = null,
                        aiAssessmentLoading = false,
                        aiAssessmentError = null,
                        errorMessage = null,
                    )
                }
            }
            .onFailure {
                _events.tryEmit(VentarioEvent.Message("El informe guardado no se pudo abrir."))
            }
    }

    fun deleteHistoryReport(report: PeaReportEntity) {
        viewModelScope.launch {
            dao.deleteReportById(report.id)
            _state.update { current ->
                if (current.currentReportId == report.id) {
                    current.copy(currentReportId = null, isSavedToHistory = false)
                } else {
                    current
                }
            }
            _events.emit(VentarioEvent.Message("Informe eliminado"))
        }
    }

    fun copyWhatsAppText() {
        val current = _state.value
        val result = current.result ?: return
        val text = PeaReportExporter.toShareableText(
            result = result,
            stationLabel = current.inventory.stationLabel,
            supervisorName = current.inventory.supervisorName,
            dedicateMailDolly = current.inventory.dedicateMailDolly,
        )
        _events.tryEmit(VentarioEvent.CopyToClipboard(text))
    }

    fun exportPdf() {
        val current = _state.value
        val result = current.result ?: return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    PeaReportExporter.exportPdfReport(
                        context = context,
                        result = result,
                        stationLabel = current.inventory.stationLabel,
                        supervisorName = current.inventory.supervisorName,
                        dedicateMailDolly = current.inventory.dedicateMailDolly,
                    )
                }
            }.onSuccess { file ->
                _events.emit(VentarioEvent.SharePdf(file))
            }.onFailure {
                _events.emit(VentarioEvent.Message("No se pudo generar el PDF."))
            }
        }
    }

    fun exportHistoryPdf(report: PeaReportEntity) {
        viewModelScope.launch {
            runCatching {
                val result = PeaReportExporter.fromJson(report.serializedResultJson)
                withContext(Dispatchers.IO) {
                    PeaReportExporter.exportPdfReport(
                        context = context,
                        result = result,
                        stationLabel = _state.value.inventory.stationLabel,
                        supervisorName = _state.value.inventory.supervisorName,
                        dedicateMailDolly = _state.value.inventory.dedicateMailDolly,
                    )
                }
            }.onSuccess { file ->
                _events.emit(VentarioEvent.SharePdf(file))
            }.onFailure {
                _events.emit(VentarioEvent.Message("No se pudo generar el PDF del informe."))
            }
        }
    }

    fun saveInventory(
        fullLock: Int?,
        standard: Int?,
        containerDollies: Int?,
        bulkCarts: Int?,
        dedicateMail: Boolean,
        station: String,
        supervisor: String,
    ) {
        viewModelScope.launch {
            val entity = EquipmentInventoryEntity(
                fullLockAvailable = fullLock,
                standardAvailable = standard,
                containerDolliesAvailable = containerDollies,
                bulkCartsAvailable = bulkCarts,
                dedicateMailDolly = dedicateMail,
                stationLabel = station.trim().ifBlank { EquipmentInventoryEntity.DEFAULT_STATION_LABEL },
                supervisorName = supervisor.trim(),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            runCatching { dao.upsertInventory(entity) }
                .onSuccess {
                    _events.emit(VentarioEvent.Message("Inventario de PEA actualizado"))
                }
                .onFailure {
                    _events.emit(VentarioEvent.Message("No se pudo guardar el inventario."))
                }
        }
    }

    private fun EquipmentInventoryEntity.toConfig(): InventoryConfig = InventoryConfig(
        fullLockPalletDolliesAvailable = fullLockAvailable,
        standardPalletDolliesAvailable = standardAvailable,
        containerDolliesAvailable = containerDolliesAvailable,
        bulkCartsAvailable = bulkCartsAvailable,
        dedicateMailDolly = dedicateMailDolly,
    )

    private fun resolveDisplayName(uri: Uri): String {
        var name = uri.lastPathSegment.orEmpty()
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0).orEmpty()
                }
            }
        }
        return name
    }

    override fun onCleared() {
        super.onCleared()
        connectivityObserver.close()
        ocrEngine.close()
    }

    private companion object {
        const val AUTO_UPDATE_CHECK_INTERVAL_MS = 6 * 3600_000L
        const val PJ_SAVE_DEBOUNCE_MS = 350L
        const val PJ_MAX_NOTES_LENGTH = 400
        const val PJ_CODIGO_TICK_MS = 30_000L
        const val PJ_SIATA_AUTO_SYNC_MS = 15 * 60_000L
    }
}
