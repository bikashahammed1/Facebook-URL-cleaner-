package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.HistoryRepository
import com.example.data.ProcessingSessionEntity
import com.example.data.SettingsRepository
import com.example.domain.AppSettings
import com.example.domain.ConversionOptions
import com.example.domain.ConversionStatus
import com.example.domain.ConversionSummary
import com.example.domain.DailyActivityPoint
import com.example.domain.FacebookUrlEngine
import com.example.domain.FileExportUtils
import com.example.domain.FilterMode
import com.example.domain.HistoryRangeFilter
import com.example.domain.SortMode
import com.example.domain.UrlResultItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class BulkProgressState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val total: Int = 0,
    val processed: Int = 0,
    val success: Int = 0,
    val failed: Int = 0,
    val duplicate: Int = 0,
    val statusMessage: String = "",
) {
    val progressFraction: Float
        get() = if (total <= 0) 0f else (processed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val percentInt: Int
        get() = (progressFraction * 100f).toInt()
}

data class HomeUiState(
    val inputText: String = "",
    val results: List<UrlResultItem> = emptyList(),
    val searchQuery: String = "",
    val filterMode: FilterMode = FilterMode.ALL,
    val sortMode: SortMode = SortMode.DEFAULT,
    val isProcessing: Boolean = false,
    val canUndo: Boolean = false,
    val inputError: String? = null,
) {
    val sessionSummary: ConversionSummary
        get() = FacebookUrlEngine.summarize(results)
}

data class SessionDetailState(
    val session: ProcessingSessionEntity,
    val items: List<UrlResultItem>,
)

data class StatsSnapshot(
    val totalProcessed: Int = 0,
    val totalSuccess: Int = 0,
    val totalFailed: Int = 0,
    val totalDuplicate: Int = 0,
    val successRatePercent: Float = 0f,
    val dailyActivity: List<DailyActivityPoint> = emptyList(),
    val weeklyTotal: Int = 0,
    val sessionCount: Int = 0,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val historyRepository = HistoryRepository(database.historyDao())
    private val settingsRepository = SettingsRepository(application)

    private val idGenerator = AtomicLong(1L)
    private var lastResultsSnapshot: List<UrlResultItem>? = null
    private var lastInputSnapshot: String? = null

    private var bulkJob: Job? = null
    private val bulkPaused = AtomicBoolean(false)

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _bulkInput = MutableStateFlow("")
    val bulkInput: StateFlow<String> = _bulkInput.asStateFlow()

    private val _bulkResults = MutableStateFlow<List<UrlResultItem>>(emptyList())
    val bulkResults: StateFlow<List<UrlResultItem>> = _bulkResults.asStateFlow()

    private val _bulkProgress = MutableStateFlow(BulkProgressState())
    val bulkProgress: StateFlow<BulkProgressState> = _bulkProgress.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryRangeFilter.ALL)
    val historyFilter: StateFlow<HistoryRangeFilter> = _historyFilter.asStateFlow()

    private val _selectedSessionDetail = MutableStateFlow<SessionDetailState?>(null)
    val selectedSessionDetail: StateFlow<SessionDetailState?> = _selectedSessionDetail.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val allSessions: StateFlow<List<ProcessingSessionEntity>> = historyRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSessions: StateFlow<List<ProcessingSessionEntity>> =
        combine(allSessions, _historyFilter) { sessions, filter ->
            val now = Calendar.getInstance()
            when (filter) {
                HistoryRangeFilter.ALL -> sessions
                HistoryRangeFilter.TODAY -> {
                    val start = startOfDay(now.timeInMillis)
                    sessions.filter { it.timestampMs >= start }
                }
                HistoryRangeFilter.THIS_WEEK -> {
                    val weekAgo = startOfDay(now.timeInMillis) - (6L * 86_400_000L)
                    sessions.filter { it.timestampMs >= weekAgo }
                }
                HistoryRangeFilter.THIS_MONTH -> {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    sessions.filter { it.timestampMs >= cal.timeInMillis }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredHomeResults: StateFlow<List<UrlResultItem>> = _homeState
        .combine(settings) { state, _ -> state }
        .combine(_homeState) { state, _ ->
            var list = state.results
            if (state.filterMode != FilterMode.ALL) {
                list = list.filter {
                    when (state.filterMode) {
                        FilterMode.SUCCESS -> it.status == ConversionStatus.SUCCESS
                        FilterMode.FAILED -> it.status == ConversionStatus.FAILED
                        FilterMode.DUPLICATE -> it.status == ConversionStatus.DUPLICATE
                        FilterMode.ALL -> true
                    }
                }
            }
            val q = state.searchQuery.trim().lowercase(Locale.ROOT)
            if (q.isNotEmpty()) {
                list = list.filter {
                    it.originalUrl.lowercase(Locale.ROOT).contains(q) ||
                        it.cleanUrl.lowercase(Locale.ROOT).contains(q) ||
                        it.reason.lowercase(Locale.ROOT).contains(q) ||
                        it.sourceType.label.lowercase(Locale.ROOT).contains(q)
                }
            }
            when (state.sortMode) {
                SortMode.DEFAULT -> list
                SortMode.STATUS -> list.sortedBy { it.status.ordinal }
                SortMode.CLEAN_AZ -> list.sortedBy { it.cleanUrl.lowercase(Locale.ROOT) }
                SortMode.CLEAN_ZA -> list.sortedByDescending { it.cleanUrl.lowercase(Locale.ROOT) }
                SortMode.NEWEST -> list.sortedByDescending { it.timestampMs }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statsSnapshot: StateFlow<StatsSnapshot> = allSessions
        .combine(_homeState) { sessions, _ ->
            val total = sessions.sumOf { it.totalCount }
            val success = sessions.sumOf { it.successCount }
            val failed = sessions.sumOf { it.failedCount }
            val duplicate = sessions.sumOf { it.duplicateCount }
            val rate = if (total == 0) 0f else (success.toFloat() / total.toFloat()) * 100f

            // Build last 7 days buckets in chronological order (Mon..Sun or actual day labels)
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val todayStart = startOfDay(System.currentTimeMillis())
            val points = (6 downTo 0).map { daysAgo ->
                val dayStart = todayStart - (daysAgo * 86_400_000L)
                val dayEnd = dayStart + 86_400_000L
                val daySessions = sessions.filter { it.timestampMs in dayStart until dayEnd }
                DailyActivityPoint(
                    dayLabel = dayFormat.format(Date(dayStart)),
                    dayStartMs = dayStart,
                    totalProcessed = daySessions.sumOf { it.totalCount },
                    successCount = daySessions.sumOf { it.successCount },
                    failedCount = daySessions.sumOf { it.failedCount },
                )
            }
            StatsSnapshot(
                totalProcessed = total,
                totalSuccess = success,
                totalFailed = failed,
                totalDuplicate = duplicate,
                successRatePercent = rate,
                dailyActivity = points,
                weeklyTotal = points.sumOf { it.totalProcessed },
                sessionCount = sessions.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsSnapshot())

    init {
        ensureNotificationChannel()
    }

    // ---- Home Input Actions ----

    fun onHomeInputChanged(text: String) {
        _homeState.update { it.copy(inputText = text, inputError = null) }
    }

    fun onBulkInputChanged(text: String) {
        _bulkInput.value = text
    }

    fun pasteIntoHome() {
        val text = readClipboard()
        if (text.isNullOrBlank()) {
            emitMessage("Clipboard is empty")
            return
        }
        val currentSettings = settings.value
        val processed = if (currentSettings.autoDetectPastedUrls) {
            FacebookUrlEngine.extractLines(text, autoDetect = true).joinToString("\n")
        } else {
            text
        }
        _homeState.update { state ->
            val combined = if (state.inputText.isBlank()) processed else "${state.inputText.trimEnd()}\n$processed"
            state.copy(inputText = combined, inputError = null)
        }
        emitMessage("Pasted from clipboard")
    }

    fun pasteIntoBulk() {
        val text = readClipboard()
        if (text.isNullOrBlank()) {
            emitMessage("Clipboard is empty")
            return
        }
        _bulkInput.update { current ->
            if (current.isBlank()) text else "${current.trimEnd()}\n$text"
        }
        emitMessage("Bulk URLs pasted from clipboard")
    }

    fun clearHomeInput() {
        _homeState.update { it.copy(inputText = "", inputError = null) }
    }

    fun autoDetectInHomeInput() {
        val raw = _homeState.value.inputText
        if (raw.isBlank()) {
            emitMessage("Paste text first to detect URLs")
            return
        }
        val detected = FacebookUrlEngine.extractLines(raw, autoDetect = true)
            .filter {
                val lower = it.lowercase(Locale.ROOT)
                lower.contains("facebook.com") || lower.contains("fb.com") || lower.contains("fb.me")
            }
        if (detected.isEmpty()) {
            _homeState.update { it.copy(inputError = "No Facebook URLs detected in the text.") }
            return
        }
        _homeState.update {
            it.copy(inputText = detected.joinToString("\n"), inputError = null)
        }
        emitMessage("Detected ${detected.size} Facebook URL${if (detected.size == 1) "" else "s"}")
    }

    fun loadExampleUrlsIntoHome() {
        _homeState.update {
            it.copy(
                inputText = "${FacebookUrlEngine.EXAMPLE_URL_1}\n${FacebookUrlEngine.EXAMPLE_URL_2}",
                inputError = null,
            )
        }
    }

    fun convertHomeUrls() {
        val raw = _homeState.value.inputText
        if (raw.isBlank()) {
            _homeState.update {
                it.copy(inputError = getApplication<Application>().getString(R.string.error_empty_input))
            }
            return
        }

        val currentSettings = settings.value
        val options = ConversionOptions(
            removeTrailingSlash = currentSettings.autoRemoveTrailingSlash,
            removeTrackingParams = currentSettings.autoRemoveTrackingParams,
            removeDuplicates = currentSettings.autoRemoveDuplicates,
        )

        lastResultsSnapshot = _homeState.value.results
        lastInputSnapshot = raw
        _homeState.update { it.copy(isProcessing = true, inputError = null) }

        viewModelScope.launch {
            val converted = withContext(Dispatchers.Default) {
                val lines = FacebookUrlEngine.extractLines(raw, autoDetect = currentSettings.autoDetectPastedUrls)
                if (lines.isEmpty()) return@withContext emptyList<UrlResultItem>()
                FacebookUrlEngine.convertBatch(
                    urls = lines,
                    options = options,
                    startId = idGenerator.getAndAdd(lines.size.toLong() + 1L),
                )
            }

            if (converted.isEmpty()) {
                _homeState.update {
                    it.copy(isProcessing = false, inputError = "No valid URLs found in input.")
                }
                return@launch
            }

            _homeState.update {
                it.copy(
                    results = converted,
                    isProcessing = false,
                    canUndo = true,
                    inputError = null,
                )
            }

            val summary = FacebookUrlEngine.summarize(converted)
            historyRepository.saveSession(converted, sourceLabel = if (converted.size > 10) "Quick Batch" else "Manual")

            if (currentSettings.autoCopyResults) {
                val cleanUrls = converted
                    .filter { it.status == ConversionStatus.SUCCESS }
                    .map { it.cleanUrl }
                if (cleanUrls.isNotEmpty()) {
                    copyToClipboard(cleanUrls.joinToString("\n"), silent = true)
                    emitMessage("Converted ${summary.success} URLs • Auto-copied to clipboard")
                }
            } else {
                emitMessage("Converted ${summary.success}/${summary.total} • ${summary.failed} failed • ${summary.duplicate} duplicates")
            }

            if (currentSettings.notificationsEnabled) {
                showCompletionNotification(summary)
            }
        }
    }

    fun undoLastAction() {
        val prevResults = lastResultsSnapshot ?: return
        _homeState.update {
            it.copy(
                results = prevResults,
                inputText = lastInputSnapshot ?: it.inputText,
                canUndo = false,
            )
        }
        lastResultsSnapshot = null
        lastInputSnapshot = null
        emitMessage("Last processing action undone")
    }

    fun updateSearchQuery(query: String) {
        _homeState.update { it.copy(searchQuery = query) }
    }

    fun updateFilterMode(mode: FilterMode) {
        _homeState.update { it.copy(filterMode = mode) }
    }

    fun updateSortMode(mode: SortMode) {
        _homeState.update { it.copy(sortMode = mode) }
    }

    fun removeHomeResult(itemId: Long) {
        lastResultsSnapshot = _homeState.value.results
        _homeState.update {
            it.copy(results = it.results.filterNot { item -> item.id == itemId }, canUndo = true)
        }
    }

    fun clearHomeResults() {
        if (_homeState.value.results.isEmpty()) return
        lastResultsSnapshot = _homeState.value.results
        _homeState.update { it.copy(results = emptyList(), canUndo = true) }
        emitMessage("Results cleared • Tap Undo to restore")
    }

    fun removeDuplicatesFromHome() {
        val current = _homeState.value.results
        val filtered = current.filterNot { it.status == ConversionStatus.DUPLICATE }
        val removed = current.size - filtered.size
        if (removed == 0) {
            emitMessage("No duplicates to remove")
            return
        }
        lastResultsSnapshot = current
        _homeState.update { it.copy(results = filtered, canUndo = true) }
        emitMessage("Removed $removed duplicate URL${if (removed == 1) "" else "s"}")
    }

    fun copyAllCleanHomeUrls() {
        val clean = _homeState.value.results
            .filter {
                it.status == ConversionStatus.SUCCESS ||
                    (!settings.value.autoRemoveDuplicates && it.status == ConversionStatus.DUPLICATE)
            }
            .map { it.cleanUrl }
            .distinct()
        if (clean.isEmpty()) {
            emitMessage(getApplication<Application>().getString(R.string.msg_nothing_to_copy))
            return
        }
        copyToClipboard(clean.joinToString("\n"), silent = true)
        emitMessage("Copied ${clean.size} clean Facebook URL${if (clean.size == 1) "" else "s"}")
    }

    // ---- Bulk Converter Actions ----

    fun startBulkConversion(rawOverride: String? = null) {
        val sourceText = rawOverride ?: _bulkInput.value
        if (sourceText.isBlank()) {
            emitMessage(getApplication<Application>().getString(R.string.error_empty_input))
            return
        }
        bulkJob?.cancel()
        bulkPaused.set(false)

        val currentSettings = settings.value
        val options = ConversionOptions(
            removeTrailingSlash = currentSettings.autoRemoveTrailingSlash,
            removeTrackingParams = currentSettings.autoRemoveTrackingParams,
            removeDuplicates = currentSettings.autoRemoveDuplicates,
        )

        bulkJob = viewModelScope.launch {
            val lines = withContext(Dispatchers.Default) {
                FacebookUrlEngine.extractLines(sourceText, autoDetect = currentSettings.autoDetectPastedUrls)
            }
            if (lines.isEmpty()) {
                emitMessage("No URLs found for bulk processing.")
                return@launch
            }

            _bulkResults.value = emptyList()
            _bulkProgress.value = BulkProgressState(
                isRunning = true,
                isPaused = false,
                total = lines.size,
                processed = 0,
                statusMessage = "Please wait, processing large URL list in background…",
            )

            val seenKeys = mutableSetOf<String>()
            val accumulated = ArrayList<UrlResultItem>(lines.size)
            var success = 0
            var failed = 0
            var duplicate = 0
            val batchSize = if (lines.size > 500) 50 else 15
            val now = System.currentTimeMillis()

            try {
                withContext(Dispatchers.Default) {
                    var i = 0
                    while (i < lines.size && isActive) {
                        while (bulkPaused.get() && isActive) {
                            delay(120L)
                        }
                        if (!isActive) break

                        val end = (i + batchSize).coerceAtMost(lines.size)
                        for (idx in i until end) {
                            val item = FacebookUrlEngine.convertSingle(
                                rawInput = lines[idx],
                                id = idGenerator.getAndIncrement(),
                                options = options,
                                seenCanonicalKeys = seenKeys,
                                timestampMs = now,
                            )
                            accumulated.add(item)
                            when (item.status) {
                                ConversionStatus.SUCCESS -> success++
                                ConversionStatus.FAILED -> failed++
                                ConversionStatus.DUPLICATE -> duplicate++
                            }
                        }
                        i = end
                        _bulkProgress.value = BulkProgressState(
                            isRunning = i < lines.size,
                            isPaused = bulkPaused.get(),
                            total = lines.size,
                            processed = i,
                            success = success,
                            failed = failed,
                            duplicate = duplicate,
                            statusMessage = if (i < lines.size) {
                                "Please wait, processing large URL list in background…"
                            } else {
                                "Bulk conversion complete!"
                            },
                        )
                        // Small cooperative yield keeps UI silky smooth on low-end devices
                        if (lines.size > 100) delay(16L)
                    }
                }

                _bulkResults.value = accumulated
                _bulkProgress.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        statusMessage = "Completed: $success success, $failed failed, $duplicate duplicate",
                    )
                }
                if (accumulated.isNotEmpty()) {
                    historyRepository.saveSession(accumulated, sourceLabel = "Bulk Import")
                    if (currentSettings.autoCopyResults && success > 0) {
                        val clean = accumulated
                            .filter { it.status == ConversionStatus.SUCCESS }
                            .map { it.cleanUrl }
                        copyToClipboard(clean.joinToString("\n"), silent = true)
                    }
                    if (currentSettings.notificationsEnabled) {
                        showCompletionNotification(FacebookUrlEngine.summarize(accumulated))
                    }
                }
                emitMessage("Bulk conversion finished: $success clean URLs")
            } catch (_: CancellationException) {
                _bulkResults.value = accumulated
                _bulkProgress.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        statusMessage = "Cancelled after ${accumulated.size} URLs",
                    )
                }
                emitMessage("Bulk conversion cancelled")
            }
        }
    }

    fun togglePauseBulk() {
        val current = _bulkProgress.value
        if (!current.isRunning) return
        val nextPaused = !bulkPaused.get()
        bulkPaused.set(nextPaused)
        _bulkProgress.update {
            it.copy(
                isPaused = nextPaused,
                statusMessage = if (nextPaused) "Paused. Tap Resume to continue." else "Resuming background processing…",
            )
        }
    }

    fun cancelBulk() {
        bulkPaused.set(false)
        bulkJob?.cancel()
    }

    fun toggleBulkSelectAll() {
        val items = _bulkResults.value
        if (items.isEmpty()) return
        val selectAll = items.any { !it.selected }
        _bulkResults.value = items.map { it.copy(selected = selectAll) }
    }

    fun toggleBulkItemSelection(id: Long) {
        _bulkResults.update { list ->
            list.map { if (it.id == id) it.copy(selected = !it.selected) else it }
        }
    }

    fun removeBulkDuplicates() {
        val current = _bulkResults.value
        val cleaned = current.filterNot { it.status == ConversionStatus.DUPLICATE }
        val removed = current.size - cleaned.size
        if (removed == 0) {
            emitMessage("No duplicates in bulk results")
            return
        }
        _bulkResults.value = cleaned
        emitMessage("Removed $removed duplicates")
    }

    fun copyAllBulkClean() {
        val target = _bulkResults.value.let { list ->
            val selected = list.filter { it.selected && it.status == ConversionStatus.SUCCESS }
            if (selected.isNotEmpty()) selected else list.filter { it.status == ConversionStatus.SUCCESS }
        }.map { it.cleanUrl }.distinct()
        if (target.isEmpty()) {
            emitMessage(getApplication<Application>().getString(R.string.msg_nothing_to_copy))
            return
        }
        copyToClipboard(target.joinToString("\n"), silent = true)
        emitMessage("Copied ${target.size} clean URL${if (target.size == 1) "" else "s"}")
    }

    // ---- File Import / Export via Storage Access Framework ----

    fun importFromUri(uri: Uri, isCsv: Boolean, targetBulk: Boolean) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                    }
                }.getOrNull()
            }
            if (content.isNullOrBlank()) {
                emitMessage(getApplication<Application>().getString(R.string.error_file_import))
                return@launch
            }
            val parsed = withContext(Dispatchers.Default) {
                FileExportUtils.parseImportedText(content, isCsv = isCsv)
            }
            if (parsed.isEmpty()) {
                emitMessage("No URLs found inside the selected file.")
                return@launch
            }
            val joined = parsed.joinToString("\n")
            if (targetBulk) {
                _bulkInput.value = joined
                emitMessage("Loaded ${parsed.size} URLs into Bulk Converter")
            } else {
                _homeState.update { it.copy(inputText = joined, inputError = null) }
                emitMessage("Imported ${parsed.size} URLs from file")
            }
        }
    }

    fun exportCsvToUri(
        uri: Uri,
        items: List<UrlResultItem>,
        includeSuccess: Boolean = true,
        includeFailed: Boolean = true,
    ) {
        if (items.isEmpty()) {
            emitMessage("No results available to export")
            return
        }
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = FileExportUtils.toCsv(items, includeFailed = includeFailed, includeSuccess = includeSuccess)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        OutputStreamWriter(stream, Charsets.UTF_8).use { it.write(csv) }
                    } != null
                }.getOrDefault(false)
            }
            if (success) {
                emitMessage("Exported CSV file successfully")
            } else {
                emitMessage(getApplication<Application>().getString(R.string.error_file_export))
            }
        }
    }

    fun exportHistoryCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val all = historyRepository.getAllResultsOnce()
            if (all.isEmpty()) {
                emitMessage("No processing history to export")
                return@launch
            }
            exportCsvToUri(uri, all, includeSuccess = true, includeFailed = true)
        }
    }

    fun exportSessionCsvToUri(uri: Uri, sessionId: Long) {
        viewModelScope.launch {
            val items = historyRepository.getSessionResults(sessionId)
            exportCsvToUri(uri, items, includeSuccess = true, includeFailed = true)
        }
    }

    // ---- History Management ----

    fun setHistoryFilter(filter: HistoryRangeFilter) {
        _historyFilter.value = filter
    }

    fun openSessionDetail(session: ProcessingSessionEntity) {
        viewModelScope.launch {
            val items = historyRepository.getSessionResults(session.id)
            _selectedSessionDetail.value = SessionDetailState(session = session, items = items)
        }
    }

    fun dismissSessionDetail() {
        _selectedSessionDetail.value = null
    }

    fun restoreSessionToHome(sessionDetail: SessionDetailState) {
        lastResultsSnapshot = _homeState.value.results
        _homeState.update {
            it.copy(
                results = sessionDetail.items,
                inputText = sessionDetail.items.joinToString("\n") { item -> item.originalUrl },
                canUndo = true,
                inputError = null,
            )
        }
        _selectedSessionDetail.value = null
        emitMessage("Restored ${sessionDetail.items.size} URLs to Home")
    }

    fun copySessionCleanUrls(items: List<UrlResultItem>) {
        val clean = items.filter { it.status == ConversionStatus.SUCCESS }.map { it.cleanUrl }.distinct()
        if (clean.isEmpty()) {
            emitMessage(getApplication<Application>().getString(R.string.msg_nothing_to_copy))
            return
        }
        copyToClipboard(clean.joinToString("\n"), silent = true)
        emitMessage("Copied ${clean.size} clean URLs from session")
    }

    fun deleteHistorySession(sessionId: Long) {
        viewModelScope.launch {
            historyRepository.deleteSession(sessionId)
            if (_selectedSessionDetail.value?.session?.id == sessionId) {
                _selectedSessionDetail.value = null
            }
            emitMessage("Session deleted")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _selectedSessionDetail.value = null
            emitMessage(getApplication<Application>().getString(R.string.msg_history_cleared))
        }
    }

    // ---- Settings Management ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAll()
            emitMessage(getApplication<Application>().getString(R.string.msg_settings_reset))
        }
    }

    fun clearAppCache() {
        runCatching {
            getApplication<Application>().cacheDir.deleteRecursively()
        }
        emitMessage(getApplication<Application>().getString(R.string.msg_cache_cleared))
    }

    // ---- Clipboard & External Browser ----

    fun copyToClipboard(text: String, silent: Boolean = false) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Facebook URL", text))
        if (!silent) {
            emitMessage(getApplication<Application>().getString(R.string.msg_copied))
        }
    }

    private fun readClipboard(): String? {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(getApplication())?.toString()
    }

    fun openExternalUrl(context: Context, url: String) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        if (!FacebookUrlEngine.isAllowedFacebookHost(host)) {
            emitMessage(getApplication<Application>().getString(R.string.error_unsupported_domain))
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            emitMessage("No browser app available to open this link")
        }
    }

    fun shareText(context: Context, text: String, title: String = "Clean Facebook URLs") {
        if (text.isBlank()) {
            emitMessage(getApplication<Application>().getString(R.string.msg_nothing_to_copy))
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private fun startOfDay(timeMs: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timeMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Conversion Updates",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Notifications when Facebook URL conversions finish."
            }
            val nm = getApplication<Application>().getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun showCompletionNotification(summary: ConversionSummary) {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Facebook URL Cleaner")
            .setContentText("Converted ${summary.success} of ${summary.total} URLs (${summary.failed} failed)")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(ctx).notify(NOTIFICATION_ID, notification)
        }
    }

    override fun onCleared() {
        bulkJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val CHANNEL_ID = "fb_url_cleaner_updates"
        private const val NOTIFICATION_ID = 2026
    }
}
