package com.v2ray.ang.ui.main

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.GroupMapItem
import com.v2ray.ang.dto.LocateTarget
import com.v2ray.ang.dto.RealPingResult
import com.v2ray.ang.dto.SubscriptionImportError
import com.v2ray.ang.dto.TestServiceMessage
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.enums.Language
import com.v2ray.ang.extension.delay
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.matchesPattern
import com.v2ray.ang.extension.moveItem
import com.v2ray.ang.ui.base.BaseViewModel
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.PatternSyntaxException

private fun applyTestDelayResults(
    servers: List<ServersCache>,
    updates: Map<String, Long>,
): List<ServersCache> = servers.map { server ->
    val delayMillis = updates[server.guid]
    if (delayMillis == null || delayMillis == server.testDelayMillis) {
        server
    } else {
        server.copy(testDelayMillis = delayMillis)
    }
}

private fun applyTestDelayResultsToRows(
    rows: List<ServerRowUiModel>,
    updates: Map<String, Long>,
): List<ServerRowUiModel> = rows.map { row ->
    val delayMillis = updates[row.guid]
    if (delayMillis == null || delayMillis == row.testDelayMillis) {
        row
    } else {
        row.copy(testDelayMillis = delayMillis)
    }
}

internal fun connectionDurationFlow(
    connectedSinceElapsedMs: StateFlow<Long?>,
    clockMillis: () -> Long,
    tickMillis: Long = 1_000L
): Flow<Long> = channelFlow {
    connectedSinceElapsedMs.collectLatest { startedAtMs ->
        if (startedAtMs == null) {
            send(0L)
        } else {
            while (true) {
                val elapsedSeconds = ((clockMillis() - startedAtMs).coerceAtLeast(0L)) / 1_000L
                send(elapsedSeconds)
                delay(tickMillis)
            }
        }
    }
}

internal fun isConnectionStatusUnreachable(status: MainStatus): Boolean =
    (status as? MainStatus.ConnectionTest)?.result?.delayMillis?.let { it < 0L } == true

internal fun resolveConnectionIndicatorState(
    isRunning: Boolean,
    isConnecting: Boolean,
    isTesting: Boolean,
    durationSeconds: Long,
    isVerifyingConnection: Boolean = false,
    isConnectionUnreachable: Boolean = false
): ConnectionIndicatorState {
    val status = when {
        isRunning && isVerifyingConnection -> ConnectionStatus.CONNECTING
        isRunning && isConnectionUnreachable -> ConnectionStatus.UNREACHABLE
        isRunning -> ConnectionStatus.CONNECTED
        isConnecting -> ConnectionStatus.CONNECTING
        else -> ConnectionStatus.DISCONNECTED
    }
    return ConnectionIndicatorState(
        status = status,
        isTesting = isTesting,
        durationSeconds = if (status == ConnectionStatus.CONNECTED) durationSeconds.coerceAtLeast(0L) else 0L
    )
}

internal fun resolveDisplayedPingMillis(
    isRunning: Boolean,
    status: MainStatus,
    serverPingMillis: Long?
): Long? {
    if (!isRunning) return null
    return when (status) {
        is MainStatus.ConnectionTest -> status.result.delayMillis
        MainStatus.Testing -> null
        else -> serverPingMillis
    }
}

internal fun shouldAutoRefreshSubscriptionsOnOpen(
    hasActiveSubscriptions: Boolean,
    isSyncing: Boolean,
    lastAttemptElapsedMs: Long?,
    nowElapsedMs: Long,
    minGapMs: Long = AUTO_REFRESH_ON_OPEN_MIN_GAP_MS
): Boolean {
    if (!hasActiveSubscriptions || isSyncing) return false
    if (lastAttemptElapsedMs == null) return true
    return (nowElapsedMs - lastAttemptElapsedMs) >= minGapMs
}

internal const val AUTO_REFRESH_ON_OPEN_MIN_GAP_MS = 3_000L

internal fun shouldShowFirstLaunchLanguagePicker(
    onboardingCompleted: Boolean,
    savedLanguageCode: String?
): Boolean {
    if (onboardingCompleted) return false
    return savedLanguageCode.isNullOrBlank() || savedLanguageCode == Language.AUTO.code
}

internal fun shouldShowFirstRunGuide(guideDismissed: Boolean): Boolean = !guideDismissed

/**
 * Returns the IDs of all URL-backed subscriptions that should be removed to enforce
 * single-subscription mode, optionally preserving [keepSubscriptionId].
 */
internal fun findSupersededSubscriptionIds(
    subscriptions: List<SubscriptionCache>,
    keepSubscriptionId: String?
): List<String> = subscriptions
    .asSequence()
    .filter { it.guid.isNotEmpty() && it.subscription.url.isNotBlank() }
    .map { it.guid }
    .filter { it != keepSubscriptionId }
    .distinct()
    .toList()

/**
 * Selects the reachable server with the lowest positive measured latency from the fresh results
 * recorded during the current Smart Connect test batch, ignoring any previously cached delays.
 */
internal fun selectFastestFromFreshResults(
    servers: List<ServersCache>,
    freshDelays: Map<String, Long>
): ServersCache? = servers
    .mapNotNull { server ->
        val freshDelay = freshDelays[server.guid]?.takeIf { it > 0L } ?: return@mapNotNull null
        server to freshDelay
    }
    .minByOrNull { (_, delay) -> delay }
    ?.first

/**
 * Deterministic connection readiness decision so tapping Connect never falsely warns during cold-start
 * loading and never silently auto-connects to an unselected server.
 */
internal sealed interface ConnectReadiness {
    data object LoadingServers : ConnectReadiness
    data object NoServersAvailable : ConnectReadiness
    data object RequiresExplicitSelection : ConnectReadiness
    data class Ready(val guid: String) : ConnectReadiness
}

internal fun resolveConnectReadiness(
    isInitialServersLoaded: Boolean,
    selectedGuid: String?,
    servers: List<ServersCache>
): ConnectReadiness {
    val normalizedGuid = selectedGuid?.takeIf { it.isNotBlank() }
    if (normalizedGuid != null && servers.any { it.guid == normalizedGuid }) {
        return ConnectReadiness.Ready(normalizedGuid)
    }
    if (!isInitialServersLoaded) {
        return ConnectReadiness.LoadingServers
    }
    if (servers.isEmpty()) {
        return ConnectReadiness.NoServersAvailable
    }
    return ConnectReadiness.RequiresExplicitSelection
}

class MainViewModel(
    application: Application,
    private val dataSource: MainDataSource,
    private val clockMillis: () -> Long = SystemClock::elapsedRealtime
) : BaseViewModel(application) {

    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
    private val preloadDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)

    // ---------- UI state ----------
    private val _uiState = MutableStateFlow(
        MainUiState(
            selectedGroupId = dataSource.getSelectedSubscriptionId(),
            selectedGuid = dataSource.getSelectServer(),
            confirmRemove = dataSource.getConfirmRemove(),
            doubleColumnDisplay = dataSource.getDoubleColumnDisplay(),
            requiresLanguageSelection = shouldShowFirstLaunchLanguagePicker(
                onboardingCompleted = dataSource.isLanguageOnboardingCompleted(),
                savedLanguageCode = dataSource.getSavedLanguageCode()
            ),
            showFirstRunGuide = shouldShowFirstRunGuide(
                guideDismissed = dataSource.isFirstRunGuideDismissed()
            )
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // ---------- Connection status & duration flows ----------
    private val _isConnecting = MutableStateFlow(false)
    private val _isVerifyingConnection = MutableStateFlow(false)
    private var verifyingConnectionRequestId: String? = null
    private val _connectedSinceElapsedMs = MutableStateFlow<Long?>(null)
    private var connectingTimeoutJob: Job? = null

    val connectionDurationSeconds: StateFlow<Long> = connectionDurationFlow(
        connectedSinceElapsedMs = _connectedSinceElapsedMs,
        clockMillis = clockMillis,
        tickMillis = CONNECTION_TIMER_TICK_MS
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = CONNECTION_STATE_STOP_TIMEOUT_MS),
        initialValue = 0L
    )

    val connectionIndicatorState: StateFlow<ConnectionIndicatorState> = combine(
        uiState,
        _isConnecting,
        _isVerifyingConnection,
        connectionDurationSeconds
    ) { state, connecting, verifyingConnection, durationSeconds ->
        resolveConnectionIndicatorState(
            isRunning = state.isRunning,
            isConnecting = connecting,
            isTesting = state.isTesting,
            durationSeconds = durationSeconds,
            isVerifyingConnection = verifyingConnection,
            isConnectionUnreachable = isConnectionStatusUnreachable(state.status)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = CONNECTION_STATE_STOP_TIMEOUT_MS),
        initialValue = ConnectionIndicatorState()
    )

    // ---------- Keyword filtering ----------
    @Volatile
    private var keywordFilter: String = ""
    private var filterJob: Job? = null

    // ---------- Groups & cache ----------
    private val cacheMutex = Mutex()
    private val subscriptionSyncMutex = Mutex()
    @Volatile
    private var lastAutoRefreshAttemptElapsedMs: Long? = null
    private val groupDataCache = mutableMapOf<String, List<ServersCache>>()
    private val groupUiFlows = ConcurrentHashMap<String, MutableStateFlow<ServerGroupUiState>>()
    private val groupServerFlows = ConcurrentHashMap<String, StateFlow<List<ServersCache>>>()
    private val groupLoadMutexes = ConcurrentHashMap<String, Mutex>()
    private val serverOrderPersistenceJobs = mutableMapOf<String, Job>()

    private var setupGroupJob: Job? = null
    private var preloadJob: Job? = null
    private var selectedGroupLoadJob: Job? = null
    private var reloadJob: Job? = null
    private var testResultFlushJob: Job? = null
    private val pendingTestResults = linkedMapOf<String, Long>()

    private val testRequests = MainTestRequests()
    private var bulkTestJob: Job? = null
    private var pendingSmartConnectRequestId: String? = null
    private val smartConnectFreshDelays = ConcurrentHashMap<String, Long>()

    private val initialPageReady = CompletableDeferred<Unit>()

    // ---------- Service events ----------
    init {
        collectServiceEvents()
        setupGroupTab()
    }

    private fun collectServiceEvents() {
        viewModelScope.launch {
            dataSource.mainServiceEvent.collect { event ->
                handleServiceEvent(event)
            }
        }
    }

    private fun handleServiceEvent(event: MainServiceEvent) {
        when (event) {
            MainServiceEvent.StateRunning -> {
                val wasRunning = _uiState.value.isRunning
                updateRunningState(
                    running = true,
                    clearTestingText = false,
                    resetDurationTimer = false
                )
                if (!wasRunning && !testRequests.isTesting && _uiState.value.status !is MainStatus.ConnectionTest) {
                    testCurrentServerRealPing()
                }
            }
            MainServiceEvent.StateNotRunning -> updateRunningState(
                running = false,
                clearTestingText = false
            )
            MainServiceEvent.StateStartSuccess -> {
                updateRunningState(running = true, resetDurationTimer = true)
                testCurrentServerRealPing(isInitialConnectVerification = true)
            }

            is MainServiceEvent.StateStartFailure -> {
                if (!event.message.isNullOrBlank()) {
                    toastError(event.message)
                } else {
                    toastError(R.string.toast_services_failure)
                }
                updateRunningState(running = false)
            }

            MainServiceEvent.StateStopSuccess -> updateRunningState(running = false)
            is MainServiceEvent.MeasureDelayResult -> {
                if (!uiState.value.isRunning || !testRequests.completeCurrent(event.requestId)) return
                val wasVerifyingConnection = verifyingConnectionRequestId == event.requestId
                clearConnectionVerificationIfMatches(event.requestId)
                if (event.result.delayMillis < 0L) {
                    _connectedSinceElapsedMs.value = null
                } else {
                    if (wasVerifyingConnection || _connectedSinceElapsedMs.value == null) {
                        _connectedSinceElapsedMs.value = clockMillis()
                    }
                    dismissFirstRunGuide()
                }
                _uiState.update { state ->
                    val updatedTestingGuids = if (testRequests.isTesting) {
                        state.selectedGuid?.let { state.testingServerGuids - it } ?: state.testingServerGuids
                    } else {
                        emptySet()
                    }
                    state.copy(
                        isTesting = testRequests.isTesting,
                        status = MainStatus.ConnectionTest(event.result),
                        testingServerGuids = updatedTestingGuids
                    )
                }
                applyActiveConnectionPingResult(event.result.delayMillis)
            }

            is MainServiceEvent.MeasureConfigSuccess -> {
                val request = testRequests.bulk?.takeIf { it.id == event.requestId } ?: return
                if (pendingSmartConnectRequestId == request.id) {
                    smartConnectFreshDelays[event.result.guid] = event.result.delayMillis
                }
                queueTestResult(event.result, request)
            }

            is MainServiceEvent.MeasureConfigNotify -> {
                if (event.requestId == testRequests.bulk?.id) {
                    _uiState.update { it.copy(status = MainStatus.TestProgress(event.progress)) }
                }
            }

            is MainServiceEvent.MeasureConfigFinish -> {
                val request = testRequests.bulk?.takeIf { it.id == event.requestId } ?: return
                val scheduledFlush = testResultFlushJob
                testResultFlushJob = viewModelScope.launch {
                    scheduledFlush?.cancelAndJoin()
                    if (testRequests.bulk?.id != request.id) return@launch
                    flushPendingTestResults(request)
                    onTestsFinished(request.id)
                }
            }

            is MainServiceEvent.MeasureDelayCancelled -> {
                if (testRequests.completeCurrent(event.requestId)) {
                    clearConnectionVerificationIfMatches(event.requestId)
                    resetTestStatus()
                }
            }

            is MainServiceEvent.MeasureConfigCancelled -> {
                if (testRequests.completeBulk(event.requestId) != null) {
                    if (pendingSmartConnectRequestId == event.requestId) {
                        pendingSmartConnectRequestId = null
                        smartConnectFreshDelays.clear()
                    }
                    cancelPendingTestResults()
                    resetTestStatus()
                }
            }
        }
    }

    private fun queueTestResult(result: RealPingResult, request: MainTestRequests.Bulk) {
        pendingTestResults[result.guid] = result.delayMillis
        if (testResultFlushJob?.isActive == true) return

        testResultFlushJob = viewModelScope.launch {
            while (pendingTestResults.isNotEmpty()) {
                delay(TEST_RESULT_FLUSH_INTERVAL_MS)
                flushPendingTestResults(request)
            }
        }
    }

    private suspend fun flushPendingTestResults(request: MainTestRequests.Bulk) {
        if (pendingTestResults.isEmpty()) return
        if (testRequests.bulk?.id != request.id) return

        val updates = cacheMutex.withLock {
            val drained = pendingTestResults.toMap()
            pendingTestResults.clear()
            groupDataCache[request.groupId]?.let { cached ->
                groupDataCache[request.groupId] = applyTestDelayResults(cached, drained)
            }
            drained
        }
        if (updates.isEmpty()) return
        if (testRequests.bulk?.id != request.id) return
        mutableServerGroupState(request.groupId).update { current ->
            current.copy(
                servers = applyTestDelayResults(current.servers, updates),
                rows = applyTestDelayResultsToRows(current.rows, updates),
            )
        }
        _uiState.update { current ->
            if (current.testingServerGuids.isEmpty()) current
            else current.copy(testingServerGuids = current.testingServerGuids - updates.keys)
        }
    }

    internal fun formatStatus(status: MainStatus): String = when (status) {
        MainStatus.Disconnected -> dataSource.getString(R.string.connection_not_connected)
        MainStatus.Connected -> dataSource.getString(R.string.connection_connected)
        MainStatus.Testing -> dataSource.getString(R.string.connection_test_testing)
        is MainStatus.TestProgress -> {
            val locale = androidx.core.os.ConfigurationCompat
                .getLocales(localizedContext.resources.configuration)[0] ?: java.util.Locale.getDefault()
            val localizedProgress = com.v2ray.ang.ui.kumo.theme.localizeDigitsForLocale(status.progress, locale)
            dataSource.getString(
                R.string.connection_running_task_left,
                localizedProgress
            )
        }

        is MainStatus.ConnectionTest -> formatConnectionTestResult(status.result)
    }

    private fun formatConnectionTestResult(result: ConnectionTestResult): String {
        val status = if (result.delayMillis >= 0) {
            val delay = dataSource.getString(R.string.server_test_delay_value, result.delayMillis)
            dataSource.getString(R.string.connection_test_available, delay)
        } else {
            val detail = result.errorMessage.ifBlank {
                dataSource.getString(R.string.connection_test_empty_message)
            }
            dataSource.getString(R.string.connection_test_error, detail)
        }

        if (result.delayMillis < 0 || (result.country == null && result.ipAddress == null)) {
            return status
        }

        val unknown = dataSource.getString(R.string.value_unknown)
        return "$status\n(${result.country ?: unknown}) ${result.ipAddress ?: unknown}"
    }

    // ---------- Public state accessors ----------
    fun serversForGroup(groupId: String): StateFlow<List<ServersCache>> =
        groupServerFlows.computeIfAbsent(groupId) {
            val groupState = mutableServerGroupState(groupId)
            groupState
                .map { it.servers }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                    initialValue = groupState.value.servers,
                )
        }

    internal fun serverGroupState(groupId: String): StateFlow<ServerGroupUiState> =
        mutableServerGroupState(groupId).asStateFlow()

    private fun mutableServerGroupState(groupId: String): MutableStateFlow<ServerGroupUiState> =
        groupUiFlows.computeIfAbsent(groupId) { MutableStateFlow(ServerGroupUiState()) }

    private fun currentServers(): List<ServersCache> =
        mutableServerGroupState(uiState.value.selectedGroupId).value.servers

    // ---------- Action handler ----------
    fun onAction(action: MainAction) {
        when (action) {
            MainAction.Initialize -> initialize()
            MainAction.RefreshGroups -> setupGroupTab(forceRefresh = true)
            MainAction.SmartConnect -> startSmartConnect()
            MainAction.MarkConnecting -> markConnecting()
            MainAction.TestAllServers -> testAllRealPing(true)
            MainAction.TestRealAllServers -> testAllRealPing()
            MainAction.CancelTesting -> cancelAllPing()
            MainAction.RemoveAllServers -> removeAllServerAsync()
            MainAction.RemoveDuplicateServers -> removeDuplicateServerAsync()
            MainAction.RemoveInvalidServers -> removeInvalidServerAsync()
            MainAction.SortByTestResults -> sortByTestResultsAsync()
            MainAction.UpdateSubscriptions -> importConfigViaSub()
            MainAction.RefreshSubscriptionsOnAppOpen -> refreshSubscriptionsOnAppOpen()
            MainAction.ExportAll -> exportAllAsync()
            is MainAction.SelectGroup -> subscriptionIdChanged(action.groupId)
            is MainAction.SelectServer -> updateSelectedGuid(action.guid)
            is MainAction.RemoveServer -> removeServerAndRefresh(action.guid)
            is MainAction.Search -> filterConfig(action.query)
            is MainAction.ImportBatchConfig -> importBatchConfig(action.configText)
            is MainAction.RefreshSubscription -> refreshSubscription(action.subscriptionId)
            is MainAction.RemoveSubscription -> removeSubscription(action.subscriptionId)
            is MainAction.CompleteLanguageOnboarding -> applyLanguageSelection(action.languageCode)
            is MainAction.ChangeLanguage -> applyLanguageSelection(action.languageCode)
            MainAction.DismissFirstRunGuide -> dismissFirstRunGuide()
            MainAction.MarkFirstRunGuideSeen -> markFirstRunGuideSeen()
            MainAction.LocateHandled -> consumeLocateTarget()
            is MainAction.ShareQRCode -> {
                val bitmap = dataSource.share2QRCode(action.guid)
                _uiState.update { it.copy(shareQRCodeBitmap = bitmap) }
            }

            MainAction.DismissQRCodeDialog -> {
                _uiState.update { it.copy(shareQRCodeBitmap = null) }
            }

            MainAction.ToggleService,
            MainAction.ConnectSelectedServer,
            MainAction.TestCurrentServer,
            MainAction.ImportQRcode,
            MainAction.ImportClipboard,
            MainAction.ImportConfigLocal,
            is MainAction.ImportManually,
            MainAction.RestartService,
            MainAction.LocateSelectedServer,
            is MainAction.EditServer,
            is MainAction.ShareClipboard,
            is MainAction.ShareFullContent -> {
                // Handled by Activity via its onAction lambda
            }
        }
    }

    private fun dismissFirstRunGuide() {
        if (!uiState.value.showFirstRunGuide) return
        dataSource.setFirstRunGuideDismissed(true)
        _uiState.update { it.copy(showFirstRunGuide = false) }
    }

    private fun markFirstRunGuideSeen() {
        if (uiState.value.requiresLanguageSelection) return
        dataSource.setFirstRunGuideDismissed(true)
    }

    private fun applyLanguageSelection(languageCode: String) {
        val resolved = when (Language.fromCode(languageCode)) {
            Language.PERSIAN -> Language.PERSIAN
            else -> Language.ENGLISH
        }
        dataSource.setLanguageOnboardingCompleted(true)
        _uiState.update { it.copy(requiresLanguageSelection = false) }
        dataSource.setApplicationLanguage(resolved.code)
    }

    // ---------- Initialization ----------
    fun initialize() {
        viewModelScope.launch(preloadDispatcher) {
            try {
                initialPageReady.await()
                delay(32)
                dataSource.initAssets()
                dataSource.syncSubscriptions()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LogUtil.e(AppConfig.TAG, "Main background initialization failed", error)
            }
        }
    }

    fun refreshUiSettings() {
        _uiState.update {
            it.copy(
                confirmRemove = dataSource.getConfirmRemove(),
                doubleColumnDisplay = dataSource.getDoubleColumnDisplay()
            )
        }
    }

    // ---------- Group & server loading ----------
    private suspend fun buildServersCache(guids: List<String>): List<ServersCache> =
        guids.mapNotNull { guid ->
            currentCoroutineContext().ensureActive()
            val profile = dataSource.decodeServerConfig(guid) ?: return@mapNotNull null
            val affiliation = dataSource.decodeAffiliationInfo(guid)
            ServersCache(
                guid = guid,
                profile = profile.copy(),
                testDelayMillis = affiliation?.testDelayMillis ?: 0L
            )
        }

    private suspend fun loadGroup(
        groupId: String,
        forceRefresh: Boolean = false
    ): List<ServersCache> {
        val loadMutex = groupLoadMutexes.computeIfAbsent(groupId) { Mutex() }
        return loadMutex.withLock {
            if (!forceRefresh) {
                cacheMutex.withLock { groupDataCache[groupId]?.let { return@withLock it } }
            }
            val servers = buildServersCache(dataSource.getServerGuidList(groupId))
            currentCoroutineContext().ensureActive()
            cacheMutex.withLock { groupDataCache[groupId] = servers }
            servers
        }
    }

    private fun applyKeywordFilter(servers: List<ServersCache>): List<ServersCache> {
        val keyword = keywordFilter.trim()
        if (keyword.isEmpty()) return servers
        val regex = try {
            Regex(keyword, RegexOption.IGNORE_CASE)
        } catch (_: PatternSyntaxException) {
            return servers
        }
        return servers.filter { cache ->
            val profile = cache.profile
            profile.remarks.matchesPattern(regex, keyword) ||
                    profile.description.orEmpty().matchesPattern(regex, keyword) ||
                    profile.server.orEmpty().matchesPattern(regex, keyword) ||
                    profile.configType.name.matchesPattern(regex, keyword)
        }
    }

    private fun updateGroupUi(groupId: String, servers: List<ServersCache>) {
        val filteredServers = applyKeywordFilter(servers)
        mutableServerGroupState(groupId).value = ServerGroupUiState(
            servers = filteredServers,
            rows = buildServerRows(groupId, filteredServers)
        )
    }

    private fun buildServerRows(groupId: String, servers: List<ServersCache>): List<ServerRowUiModel> {
        val subscriptionRemarks = if (groupId.isEmpty()) {
            servers.asSequence()
                .map { it.profile.subscriptionId }
                .filter { it.isNotEmpty() }
                .distinct()
                .associateWith { subscriptionId ->
                    dataSource.getSubscriptionItem(subscriptionId)?.remarks.orEmpty()
                }
        } else {
            emptyMap()
        }
        return servers.map { server ->
            buildServerRowUiModel(
                server = server,
                subscriptionRemarks = subscriptionRemarks[server.profile.subscriptionId].orEmpty()
            )
        }
    }

    fun getSubscriptions(): List<SubscriptionCache> = dataSource.getSubscriptions()

    private fun resolveSelectedGroup(groups: List<GroupMapItem>): String {
        val current = uiState.value.selectedGroupId
        val resolved = when {
            groups.isEmpty() -> ""
            groups.any { it.id == current } -> current
            else -> groups.first().id
        }
        if (resolved != current) {
            dataSource.setSelectedSubscriptionId(resolved)
        }
        return resolved
    }

    private fun radialPreloadOrder(groups: List<GroupMapItem>, selectedIndex: Int): List<String> {
        if (groups.isEmpty()) return emptyList()
        val result = ArrayList<String>((groups.size - 1).coerceAtLeast(0))
        for (distance in 1 until groups.size) {
            val right = selectedIndex + distance
            val left = selectedIndex - distance
            if (right in groups.indices) result += groups[right].id
            if (left in groups.indices) result += groups[left].id
        }
        return result
    }

    fun setupGroupTab(forceRefresh: Boolean = false): Job {
        setupGroupJob?.cancel()
        preloadJob?.cancel()
        selectedGroupLoadJob?.cancel()

        return viewModelScope.launch(ioDispatcher) {
            try {
                if (forceRefresh) {
                    cacheMutex.withLock { groupDataCache.clear() }
                }
                val rawSubscriptions = dataSource.getSubscriptions()
                val groups = rawSubscriptions.map {
                    GroupMapItem(id = it.guid, remarks = it.subscription.remarks)
                }
                val selectedGroup = resolveSelectedGroup(groups)
                val subscriptionModels = resolveSubscriptions(rawSubscriptions)
                val activeSubscription = resolveActiveSubscription(subscriptionModels, selectedGroup)
                val validIds = groups.mapTo(HashSet()) { it.id }
                groupUiFlows.keys.removeAll { it !in validIds }
                groupServerFlows.keys.removeAll { it !in validIds }
                groupLoadMutexes.keys.removeAll { it !in validIds }

                _uiState.update {
                    it.copy(
                        groups = groups,
                        selectedGroupId = selectedGroup,
                        selectedGuid = dataSource.getSelectServer(),
                        activeSubscription = activeSubscription,
                        subscriptions = subscriptionModels,
                    )
                }
                groups.forEach { mutableServerGroupState(it.id) }

                if (groups.isEmpty()) {
                    cacheMutex.withLock { groupDataCache.clear() }
                    _uiState.update { it.copy(isInitialServersLoaded = true) }
                    return@launch
                }

                val selectedServers = loadGroup(selectedGroup, forceRefresh)
                updateGroupUi(selectedGroup, selectedServers)
                _uiState.update { it.copy(isInitialServersLoaded = true) }

                if (!initialPageReady.isCompleted) {
                    initialPageReady.complete(Unit)
                }

                val selectedIndex =
                    groups.indexOfFirst { it.id == selectedGroup }.coerceAtLeast(0)
                val preloadOrder = radialPreloadOrder(groups, selectedIndex)
                preloadJob = viewModelScope.launch(preloadDispatcher) {
                    preloadOrder.forEach { groupId ->
                        ensureActive()
                        delay(32)
                        val servers = loadGroup(groupId, forceRefresh)
                        updateGroupUi(groupId, servers)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to set up group tabs", error)
            } finally {
                if (!initialPageReady.isCompleted) {
                    initialPageReady.complete(Unit)
                    _uiState.update { it.copy(isInitialServersLoaded = true) }
                }
            }
        }.also { setupGroupJob = it }
    }

    private fun resolveSubscriptions(
        subscriptions: List<SubscriptionCache>
    ): List<ActiveSubscriptionUiModel> = subscriptions
        .filter { it.guid.isNotEmpty() && it.subscription.url.isNotBlank() }
        .map { item ->
            ActiveSubscriptionUiModel(
                id = item.guid,
                remarks = item.subscription.remarks.ifBlank { item.subscription.url },
                url = item.subscription.url,
                serverCount = dataSource.getServerGuidList(item.guid).size,
                lastUpdatedMillis = item.subscription.lastUpdated,
                uploadBytes = item.subscription.uploadBytes,
                downloadBytes = item.subscription.downloadBytes,
                totalBytes = item.subscription.totalBytes,
                expireEpochSeconds = item.subscription.expireEpochSeconds
            )
        }

    private fun resolveActiveSubscription(
        subscriptions: List<ActiveSubscriptionUiModel>,
        selectedGroupId: String
    ): ActiveSubscriptionUiModel? {
        if (subscriptions.isEmpty()) return null
        return subscriptions.firstOrNull { it.id == selectedGroupId } ?: subscriptions.last()
    }

    // ---------- Business actions (coroutine-based) ----------
    private fun importBatchConfig(configText: String) {
        if (uiState.value.isSubscriptionSyncing) return
        launchLoading {
            subscriptionSyncMutex.withLock {
                _uiState.update { it.copy(isSubscriptionSyncing = true) }
                try {
                    withContext(ioDispatcher) {
                        val result = dataSource.importBatchConfigDetailed(
                            configText,
                            uiState.value.selectedGroupId,
                            true
                        )
                        val matchedSubId = result.matchedSubscriptionId
                        var replacedPreviousSubscription = false
                        if (matchedSubId != null && result.subscriptionConfigCount > 0) {
                            val supersededIds = findSupersededSubscriptionIds(
                                subscriptions = dataSource.getSubscriptions(),
                                keepSubscriptionId = matchedSubId
                            )
                            supersededIds.forEach { oldSubId ->
                                dataSource.removeSubscription(oldSubId)
                            }
                            replacedPreviousSubscription = supersededIds.isNotEmpty()
                            if (replacedPreviousSubscription) {
                                cacheMutex.withLock { groupDataCache.clear() }
                            }
                        }
                        matchedSubId?.let { subId ->
                            dataSource.setSelectedSubscriptionId(subId)
                            _uiState.update { it.copy(selectedGroupId = subId) }
                        }
                        if (result.isSuccess || matchedSubId != null) {
                            setupGroupTab(forceRefresh = true).join()
                            refreshSelectedGuid()
                        }
                        when {
                            result.subscriptionConfigCount > 0 -> {
                                val resId = when {
                                    replacedPreviousSubscription -> R.string.kumo_subscription_replaced_count
                                    result.refreshedExisting -> R.string.kumo_subscription_refreshed_count
                                    else -> R.string.kumo_subscription_synced_count
                                }
                                toastSuccess(dataSource.getString(resId, result.subscriptionConfigCount))
                            }

                            result.directConfigCount > 0 -> {
                                toastSuccess(
                                    dataSource.getString(
                                        R.string.title_import_config_count,
                                        result.directConfigCount
                                    )
                                )
                            }

                            else -> showSubscriptionImportError(result.error)
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Failed to import batch config", e)
                    toastError(R.string.toast_failure)
                } finally {
                    _uiState.update { it.copy(isSubscriptionSyncing = false) }
                }
            }
        }
    }

    private fun showSubscriptionImportError(error: SubscriptionImportError) {
        when (error) {
            SubscriptionImportError.HTTP_NOT_ALLOWED ->
                toastError(R.string.kumo_subscription_http_blocked)

            SubscriptionImportError.FETCH_FAILED ->
                toastError(R.string.kumo_subscription_fetch_failed)

            SubscriptionImportError.NO_CONFIGS_FOUND ->
                toastError(R.string.kumo_subscription_no_configs)

            SubscriptionImportError.EMPTY_INPUT,
            SubscriptionImportError.INVALID_INPUT ->
                toastError(R.string.kumo_subscription_invalid)

            SubscriptionImportError.STORAGE_ERROR,
            SubscriptionImportError.NONE ->
                toastError(R.string.toast_failure)
        }
    }

    private fun importConfigViaSub() {
        val subId = uiState.value.selectedGroupId
        refreshSubscriptionInternal(subId)
    }

    private fun refreshSubscription(subscriptionId: String) {
        refreshSubscriptionInternal(subscriptionId)
    }

    private fun refreshSubscriptionsOnAppOpen() {
        viewModelScope.launch {
            try {
                initialPageReady.await()
                val hasActiveSubscriptions = withContext(ioDispatcher) {
                    dataSource.getSubscriptions().any {
                        it.subscription.enabled && it.subscription.url.isNotBlank()
                    }
                }
                val nowElapsedMs = clockMillis()
                if (!shouldAutoRefreshSubscriptionsOnOpen(
                        hasActiveSubscriptions = hasActiveSubscriptions,
                        isSyncing = uiState.value.isSubscriptionSyncing,
                        lastAttemptElapsedMs = lastAutoRefreshAttemptElapsedMs,
                        nowElapsedMs = nowElapsedMs
                    )
                ) {
                    return@launch
                }
                lastAutoRefreshAttemptElapsedMs = nowElapsedMs

                subscriptionSyncMutex.withLock {
                    _uiState.update { it.copy(isSubscriptionSyncing = true) }
                    try {
                        withContext(ioDispatcher) {
                            val result = dataSource.updateConfigViaSubAll()
                            if (result.configCount > 0) {
                                setupGroupTab(forceRefresh = true).join()
                                refreshSelectedGuid()
                                dataSource.syncSubscriptions(forceReschedule = true)
                            } else {
                                dataSource.syncSubscriptions(forceReschedule = false)
                            }
                            LogUtil.i(
                                AppConfig.TAG,
                                "App-open subscription sync finished: configs=${result.configCount}, " +
                                    "success=${result.successCount}, failed=${result.failureCount}"
                            )
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (e: Exception) {
                        LogUtil.e(AppConfig.TAG, "App-open subscription auto-refresh failed", e)
                    } finally {
                        _uiState.update { it.copy(isSubscriptionSyncing = false) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "App-open subscription check failed", e)
            }
        }
    }

    private fun refreshSubscriptionInternal(subId: String) {
        if (uiState.value.isSubscriptionSyncing) return
        launchLoading {
            subscriptionSyncMutex.withLock {
                _uiState.update { it.copy(isSubscriptionSyncing = true) }
                try {
                    withContext(ioDispatcher) {
                        val result = if (subId.isEmpty()) {
                            dataSource.updateConfigViaSubAll()
                        } else {
                            val item = dataSource.getSubscriptionItem(subId)
                            if (item == null) {
                                dataSource.updateConfigViaSubAll()
                            } else {
                                dataSource.updateConfigViaSub(SubscriptionCache(subId, item))
                            }
                        }
                        if (result.configCount > 0) {
                            setupGroupTab(forceRefresh = true).join()
                            refreshSelectedGuid()
                            dataSource.syncSubscriptions(forceReschedule = true)
                        }
                        when {
                            result.successCount + result.failureCount + result.skipCount == 0 ->
                                toast(R.string.title_update_subscription_no_subscription)

                            result.successCount > 0 && result.failureCount + result.skipCount == 0 ->
                                toastSuccess(
                                    dataSource.getString(
                                        R.string.kumo_subscription_refreshed_count,
                                        result.configCount
                                    )
                                )

                            result.configCount == 0 && result.failureCount > 0 ->
                                showSubscriptionImportError(result.lastError)

                            else ->
                                toast(
                                    dataSource.getString(
                                        R.string.title_update_subscription_result,
                                        result.configCount,
                                        result.successCount,
                                        result.failureCount,
                                        result.skipCount
                                    )
                                )
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Subscription update failed", e)
                    toastError(R.string.kumo_subscription_fetch_failed)
                } finally {
                    _uiState.update { it.copy(isSubscriptionSyncing = false) }
                }
            }
        }
    }

    private fun removeSubscription(subscriptionId: String) {
        if (subscriptionId.isBlank() || uiState.value.isSubscriptionSyncing) return
        launchLoading {
            subscriptionSyncMutex.withLock {
                try {
                    withContext(ioDispatcher) {
                        val idsToRemove = buildList {
                            add(subscriptionId)
                            addAll(
                                findSupersededSubscriptionIds(
                                    subscriptions = dataSource.getSubscriptions(),
                                    keepSubscriptionId = null
                                )
                            )
                        }.distinct()
                        idsToRemove.forEach { id ->
                            dataSource.removeSubscription(id)
                        }
                        cacheMutex.withLock { groupDataCache.clear() }
                        setupGroupTab(forceRefresh = true).join()
                        refreshSelectedGuid()
                        toast(R.string.kumo_subscription_removed)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Remove subscription failed for sub=$subscriptionId", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun exportAllAsync() {
        launchLoading {
            withContext(ioDispatcher) {
                try {
                    val groupId = uiState.value.selectedGroupId
                    val list = if (groupId.isEmpty() && keywordFilter.isEmpty()) {
                        dataSource.getServerGuidList("")
                    } else {
                        currentServers().map { it.guid }
                    }
                    val ret = dataSource.shareNonCustomConfigsToClipboard(list)
                    if (ret > 0) {
                        toast(dataSource.getString(R.string.title_export_config_count, ret))
                    } else {
                        toastError(R.string.toast_failure)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Export failed", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun removeAllServerAsync() {
        launchLoading {
            withContext(ioDispatcher) {
                try {
                    val count =
                        if (uiState.value.selectedGroupId.isEmpty() && keywordFilter.isEmpty()) {
                            dataSource.removeAllServer()
                        } else {
                            val guids = currentServers().map { it.guid }
                            guids.forEach { dataSource.removeServer(it) }
                            guids.size
                        }
                    viewModelScope.launch(ioDispatcher) {
                        cacheMutex.withLock { groupDataCache.clear() }
                    }
                    setupGroupTab(forceRefresh = true)
                    toast(dataSource.getString(R.string.title_del_config_count, count))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Delete all failed", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun removeDuplicateServerAsync() {
        launchLoading {
            withContext(ioDispatcher) {
                try {
                    val seen = HashSet<ProfileItem>()
                    val duplicates = ArrayList<String>()
                    currentServers().forEach { server ->
                        val profile = server.profile
                        if (!profile.configType.isComplexType()) {
                            val identity = profile.duplicateIdentity()
                            if (!seen.add(identity)) duplicates += server.guid
                        }
                    }
                    duplicates.forEach { dataSource.removeServer(it) }
                    setupGroupTab(forceRefresh = true)
                    toast(dataSource.getString(R.string.title_del_duplicate_config_count, duplicates.size))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Delete duplicate failed", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun removeInvalidServerAsync() {
        launchLoading {
            withContext(ioDispatcher) {
                try {
                    val count = removeInvalidServerInternal()
                    viewModelScope.launch(ioDispatcher) {
                        cacheMutex.withLock { groupDataCache.clear() }
                        setupGroupTab(forceRefresh = true)
                    }
                    toast(dataSource.getString(R.string.title_del_config_count, count))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Delete invalid failed", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun removeInvalidServerInternal(): Int {
        val visibleServersOnly =
            uiState.value.selectedGroupId.isNotEmpty() || keywordFilter.isNotBlank()
        return if (visibleServersOnly) {
            currentServers().sumOf { server ->
                dataSource.removeInvalidServerByGuid(server.guid)
            }
        } else {
            dataSource.removeInvalidServersInGroup("")
        }
    }

    private fun sortByTestResultsAsync() {
        launchLoading {
            withContext(ioDispatcher) {
                try {
                    sortByTestResultsInternal()
                    cacheMutex.withLock { groupDataCache.clear() }
                    setupGroupTab(forceRefresh = true)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Sort by test results failed", e)
                    toastError(R.string.toast_failure)
                }
            }
        }
    }

    private fun sortByTestResultsInternal() {
        val subs = if (uiState.value.selectedGroupId.isEmpty()) {
            dataSource.getSubsList()
        } else {
            listOf(uiState.value.selectedGroupId)
        }
        subs.forEach { dataSource.sortByTestResultsForSub(it) }
    }

    fun subscriptionIdChanged(id: String) {
        if (_uiState.value.groups.none { it.id == id }) return
        mutableServerGroupState(id)
        if (uiState.value.selectedGroupId != id) {
            dataSource.setSelectedSubscriptionId(id)
            _uiState.update { state ->
                state.copy(
                    selectedGroupId = id,
                    activeSubscription = state.subscriptions.firstOrNull { it.id == id }
                        ?: state.activeSubscription
                )
            }
        }
        selectedGroupLoadJob?.cancel()
        selectedGroupLoadJob = viewModelScope.launch(ioDispatcher) {
            try {
                updateGroupUi(id, loadGroup(id))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to load selected group: $id", error)
            }
        }
    }

    fun reloadServerList() {
        val groupId = uiState.value.selectedGroupId
        selectedGroupLoadJob?.cancel()
        selectedGroupLoadJob = viewModelScope.launch(ioDispatcher) {
            updateGroupUi(groupId, loadGroup(groupId, forceRefresh = true))
        }
    }

    fun reloadAllGroups(groupIds: List<String>) {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch(preloadDispatcher) {
            val selected = uiState.value.selectedGroupId
            val order = buildList {
                if (selected in groupIds) add(selected)
                addAll(groupIds.filter { it != selected })
            }
            order.forEachIndexed { index, groupId ->
                ensureActive()
                if (index > 0) delay(32)
                updateGroupUi(groupId, loadGroup(groupId, forceRefresh = true))
            }
        }
    }

    fun filterConfig(keyword: String) {
        if (keyword == keywordFilter) return
        keywordFilter = keyword
        filterJob?.cancel()
        filterJob = viewModelScope.launch(defaultDispatcher) {
            delay(300)
            val snapshot = cacheMutex.withLock { groupDataCache.toMap() }
            ensureActive()
            snapshot.forEach { (groupId, servers) ->
                ensureActive()
                updateGroupUi(groupId, servers)
            }
        }
    }

    fun updateSelectedGuid(guid: String) {
        dataSource.setSelectServer(guid)
        _uiState.update { it.copy(selectedGuid = guid) }
    }

    fun refreshSelectedGuid() {
        _uiState.update { it.copy(selectedGuid = dataSource.getSelectServer()) }
    }

    fun removeServerAndRefresh(guid: String) {
        if (guid == uiState.value.selectedGuid) {
            toast(R.string.toast_action_not_allowed)
            return
        }
        viewModelScope.launch(ioDispatcher) {
            dataSource.removeServer(guid)
            cacheMutex.withLock { groupDataCache.clear() }
            setupGroupTab(forceRefresh = true).join()
        }
    }

    fun moveServer(groupId: String, fromPosition: Int, toPosition: Int) {
        val groupState = mutableServerGroupState(groupId).value
        val servers = groupState.servers.toMutableList()
        if (!servers.moveItem(fromPosition, toPosition)) return
        val rows = groupState.rows.toMutableList()
        rows.moveItem(fromPosition, toPosition)
        val guids = servers.map { it.guid }
        mutableServerGroupState(groupId).value = ServerGroupUiState(servers, rows)
        // A drag emits several moves; serialize writes so an older order cannot overwrite a newer one.
        val previousPersistenceJob = serverOrderPersistenceJobs[groupId]
        serverOrderPersistenceJobs[groupId] = viewModelScope.launch(ioDispatcher) {
            previousPersistenceJob?.join()
            dataSource.encodeServerList(guids, groupId)
            cacheMutex.withLock { groupDataCache[groupId] = servers }
        }
    }

    // ---------- Testing & Smart Connect ----------
    fun startSmartConnect() {
        val servers = currentServers()
        if (servers.isEmpty()) {
            toastError(R.string.kumo_no_servers)
            return
        }
        // Always run a fresh probe across all servers so Smart Connect never trusts stale cached pings.
        val requestId = startBulkRealPing(onlyTcp = false) ?: return
        smartConnectFreshDelays.clear()
        pendingSmartConnectRequestId = requestId
        _uiState.update { it.copy(isSmartConnecting = true) }
    }

    private fun selectAndTriggerSmartConnect(server: ServersCache) {
        pendingSmartConnectRequestId = null
        smartConnectFreshDelays.clear()
        updateSelectedGuid(server.guid)
        _uiState.update { it.copy(isSmartConnecting = false) }
        viewModelScope.launch {
            _viewModelEvent.send(MainViewModelEvent.SmartConnectReady(server.guid))
        }
    }

    fun cancelAllPing() {
        bulkTestJob?.cancel()
        bulkTestJob = null
        pendingSmartConnectRequestId = null
        smartConnectFreshDelays.clear()
        clearConnectionVerification()
        testRequests.cancelBulk()
        testRequests.invalidateCurrent()
        cancelPendingTestResults()
        resetTestStatus()
        dataSource.cancelAllPing()
    }

    private fun resetTestStatus(keepSmartConnecting: Boolean = false) {
        _uiState.update {
            it.copy(
                isTesting = testRequests.isTesting,
                isSmartConnecting = keepSmartConnecting || pendingSmartConnectRequestId != null,
                status = if (testRequests.isTesting) MainStatus.Testing
                else if (it.isRunning) MainStatus.Connected else MainStatus.Disconnected,
                testingServerGuids = if (testRequests.isTesting) it.testingServerGuids else emptySet()
            )
        }
    }

    fun testAllRealPing(onlyTcp: Boolean = false) {
        startBulkRealPing(onlyTcp = onlyTcp)
    }

    private fun startBulkRealPing(onlyTcp: Boolean = false): String? {
        cancelAllPing()
        val groupId = uiState.value.selectedGroupId
        val servers = currentServers()
        if (servers.isEmpty()) {
            return null
        }
        val serverGuids = servers.map { it.guid }
        mutableServerGroupState(groupId).update { current ->
            current.copy(
                servers = current.servers.map { server ->
                    if (server.testDelayMillis == 0L) server
                    else server.copy(testDelayMillis = 0L)
                },
                rows = current.rows.map { row ->
                    if (row.testDelayMillis == 0L) row
                    else row.copy(testDelayMillis = 0L)
                }
            )
        }
        val request = testRequests.beginBulk(groupId)
        val message = TestServiceMessage(
            key = AppConfig.MSG_MEASURE_CONFIG_START,
            subscriptionId = groupId,
            serverGuids = if (keywordFilter.isNotEmpty()) serverGuids else emptyList(),
            onlyTcp = onlyTcp
        )
        _uiState.update {
            it.copy(
                isTesting = true,
                status = MainStatus.Testing,
                testingServerGuids = serverGuids.toSet()
            )
        }
        bulkTestJob = viewModelScope.launch {
            withContext(ioDispatcher) {
                dataSource.clearAllTestDelayResults(serverGuids)
                val resetGuids = serverGuids.toHashSet()
                cacheMutex.withLock {
                    groupDataCache[groupId]?.let { cached ->
                        groupDataCache[groupId] = cached.map { server ->
                            if (server.guid !in resetGuids || server.testDelayMillis == 0L) server
                            else server.copy(testDelayMillis = 0L)
                        }
                    }
                }
            }
            dataSource.sendMsg2TestService(message, request.id)
        }
        return request.id
    }

    private fun cancelPendingTestResults() {
        testResultFlushJob?.cancel()
        testResultFlushJob = null
        pendingTestResults.clear()
    }

    fun testCurrentServerRealPing(isInitialConnectVerification: Boolean = false) {
        if (!uiState.value.isRunning) return
        val requestId = testRequests.beginCurrent()
        val shouldVerify = isInitialConnectVerification ||
            _connectedSinceElapsedMs.value == null ||
            isConnectionStatusUnreachable(_uiState.value.status)
        if (shouldVerify) {
            verifyingConnectionRequestId = requestId
            _isVerifyingConnection.value = true
        } else {
            clearConnectionVerification()
        }
        _uiState.update { state ->
            val currentGuid = state.selectedGuid?.takeIf { it.isNotBlank() }
            state.copy(
                isTesting = true,
                status = MainStatus.Testing,
                testingServerGuids = if (currentGuid != null) {
                    state.testingServerGuids + currentGuid
                } else {
                    state.testingServerGuids
                }
            )
        }
        dataSource.testCurrentServerRealPing(requestId)
    }

    private fun clearConnectionVerification() {
        verifyingConnectionRequestId = null
        _isVerifyingConnection.value = false
    }

    private fun clearConnectionVerificationIfMatches(requestId: String) {
        if (verifyingConnectionRequestId == requestId) {
            clearConnectionVerification()
        }
    }

    private fun applyActiveConnectionPingResult(delayMillis: Long) {
        val guid = _uiState.value.selectedGuid?.takeIf { it.isNotBlank() } ?: return
        val updates = mapOf(guid to delayMillis)
        viewModelScope.launch {
            withContext(ioDispatcher) {
                dataSource.updateServerTestDelayMillis(guid, delayMillis)
            }
            val affectedGroupIds = cacheMutex.withLock {
                groupDataCache.entries.mapNotNull { (groupId, cached) ->
                    val updated = applyTestDelayResults(cached, updates)
                    if (updated !== cached) {
                        groupDataCache[groupId] = updated
                        groupId
                    } else null
                }
            }
            val targetGroupIds = (affectedGroupIds + _uiState.value.selectedGroupId).distinct()
            targetGroupIds.forEach { groupId ->
                groupUiFlows[groupId]?.update { current ->
                    current.copy(
                        servers = applyTestDelayResults(current.servers, updates),
                        rows = applyTestDelayResultsToRows(current.rows, updates)
                    )
                }
            }
        }
    }

    private fun onTestsFinished(requestId: String) {
        val completedRequest = testRequests.completeBulk(requestId) ?: return
        val shouldSmartConnect = pendingSmartConnectRequestId == requestId
        val freshSnapshot = if (shouldSmartConnect) {
            pendingSmartConnectRequestId = null
            smartConnectFreshDelays.toMap().also { smartConnectFreshDelays.clear() }
        } else {
            emptyMap()
        }
        resetTestStatus(keepSmartConnecting = shouldSmartConnect)
        viewModelScope.launch(ioDispatcher) {
            cacheMutex.withLock { groupDataCache.clear() }
            val reloadedServers = loadGroup(completedRequest.groupId, forceRefresh = true)
            updateGroupUi(completedRequest.groupId, reloadedServers)
            if (shouldSmartConnect) {
                val fastest = selectFastestFromFreshResults(
                    servers = applyKeywordFilter(reloadedServers),
                    freshDelays = freshSnapshot
                )
                if (fastest != null) {
                    selectAndTriggerSmartConnect(fastest)
                } else {
                    _uiState.update { it.copy(isSmartConnecting = false) }
                    toastError(R.string.kumo_smart_connect_no_reachable)
                }
            }
            val otherGroupIds = _uiState.value.groups
                .map { it.id }
                .filter { it != completedRequest.groupId }
            if (otherGroupIds.isNotEmpty()) {
                reloadAllGroups(otherGroupIds)
            }
        }
    }

    fun triggerLocateSelectedServer() {
        val selected = dataSource.getSelectServer() ?: return
        val profile = dataSource.decodeServerConfig(selected) ?: return
        val groupId = profile.subscriptionId
        if (_uiState.value.groups.none { it.id == groupId }) return
        viewModelScope.launch(ioDispatcher) {
            updateGroupUi(groupId, loadGroup(groupId))
            if (_uiState.value.selectedGroupId != groupId) {
                dataSource.setSelectedSubscriptionId(groupId)
            }
            val target = LocateTarget(groupId, selected)
            _uiState.update {
                it.copy(selectedGroupId = groupId, locateTarget = target)
            }
        }
    }

    private fun consumeLocateTarget() {
        _uiState.update { it.copy(locateTarget = null) }
    }

    // ---------- Running state ----------
    private fun markConnecting() {
        if (_uiState.value.isRunning) return
        _isConnecting.value = true
        connectingTimeoutJob?.cancel()
        connectingTimeoutJob = viewModelScope.launch {
            delay(CONNECTING_TIMEOUT_MS)
            if (!_uiState.value.isRunning) {
                _isConnecting.value = false
            }
        }
    }

    private fun updateRunningState(
        running: Boolean,
        clearTestingText: Boolean = true,
        resetDurationTimer: Boolean = false
    ) {
        connectingTimeoutJob?.cancel()
        connectingTimeoutJob = null
        _isConnecting.value = false
        if (running) {
            if (resetDurationTimer || _connectedSinceElapsedMs.value == null) {
                _connectedSinceElapsedMs.value = clockMillis()
            }
        } else {
            _connectedSinceElapsedMs.value = null
        }

        if (!running || clearTestingText) {
            clearConnectionVerification()
            testRequests.invalidateCurrent()
        }
        _uiState.update { state ->
            state.copy(
                isRunning = running,
                isTesting = testRequests.isTesting,
                status = if (!clearTestingText && state.isRunning == running) state.status
                else if (running) MainStatus.Connected else MainStatus.Disconnected,
                testingServerGuids = if (testRequests.isTesting) state.testingServerGuids else emptySet()
            )
        }
    }

    override fun onCleared() {
        setupGroupJob?.cancel()
        preloadJob?.cancel()
        selectedGroupLoadJob?.cancel()
        reloadJob?.cancel()
        filterJob?.cancel()
        connectingTimeoutJob?.cancel()
        cancelAllPing()
        dataSource.close()
        super.onCleared()
    }

    // ---------- Factory ----------
    class Factory(private val application: Application, private val dataSource: MainDataSource) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(application, dataSource) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }

    private companion object {
        const val TEST_RESULT_FLUSH_INTERVAL_MS = 500L
        const val CONNECTION_TIMER_TICK_MS = 1_000L
        const val CONNECTION_STATE_STOP_TIMEOUT_MS = 5_000L
        const val CONNECTING_TIMEOUT_MS = 15_000L
    }
}
