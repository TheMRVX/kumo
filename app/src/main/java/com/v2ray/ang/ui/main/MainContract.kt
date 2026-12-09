package com.v2ray.ang.ui.main

import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.dto.GroupMapItem
import com.v2ray.ang.dto.LocateTarget

/** Locale-neutral connection lifecycle state exposed for status & duration indicators. */
enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNREACHABLE
}

/** Immutable snapshot of connection status, probe activity, and active session duration. */
data class ConnectionIndicatorState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val isTesting: Boolean = false,
    val durationSeconds: Long = 0L
)

/** Locale-neutral state formatted only when it reaches the main UI. */
sealed interface MainStatus {
    data object Disconnected : MainStatus
    data object Connected : MainStatus
    data object Testing : MainStatus
    data class TestProgress(val progress: String) : MainStatus
    data class ConnectionTest(val result: ConnectionTestResult) : MainStatus
}

/**
 * Summary of the currently active saved subscription shown in KUMO settings.
 */
data class ActiveSubscriptionUiModel(
    val id: String,
    val remarks: String,
    val url: String,
    val serverCount: Int,
    val lastUpdatedMillis: Long,
    val uploadBytes: Long? = null,
    val downloadBytes: Long? = null,
    val totalBytes: Long? = null,
    val expireEpochSeconds: Long? = null
)

/**
 * Main UI state
 */
data class MainUiState(
    val groups: List<GroupMapItem> = emptyList(),
    val selectedGroupId: String = "",
    val selectedGuid: String? = null,
    val isRunning: Boolean = false,
    val isTesting: Boolean = false,
    val status: MainStatus = MainStatus.Disconnected,
    val locateTarget: LocateTarget? = null,
    val confirmRemove: Boolean = false,
    val doubleColumnDisplay: Boolean = false,
    val shareQRCodeBitmap: android.graphics.Bitmap? = null,
    val activeSubscription: ActiveSubscriptionUiModel? = null,
    val subscriptions: List<ActiveSubscriptionUiModel> = emptyList(),
    val isSubscriptionSyncing: Boolean = false,
    val isSmartConnecting: Boolean = false,
    val isInitialServersLoaded: Boolean = false,
    val testingServerGuids: Set<String> = emptySet(),
    val requiresLanguageSelection: Boolean = false,
    val showFirstRunGuide: Boolean = false
)

/**
 * One-shot UI events emitted by [MainViewModel].
 */
sealed interface MainViewModelEvent : com.v2ray.ang.ui.base.ViewModelEvent {
    data class SmartConnectReady(val guid: String) : MainViewModelEvent
}

/**
 * All possible user interaction intents
 */
sealed interface MainAction {
    data object Initialize : MainAction
    data object RefreshGroups : MainAction
    data object ToggleService : MainAction
    data object ConnectSelectedServer : MainAction
    data object SmartConnect : MainAction
    data object MarkConnecting : MainAction
    data object TestCurrentServer : MainAction
    data object TestAllServers : MainAction
    data object TestRealAllServers : MainAction
    data object CancelTesting : MainAction
    data object RemoveAllServers : MainAction
    data object RemoveDuplicateServers : MainAction
    data object RemoveInvalidServers : MainAction
    data object SortByTestResults : MainAction
    data object UpdateSubscriptions : MainAction
    data object RefreshSubscriptionsOnAppOpen : MainAction
    data object ExportAll : MainAction

    data object ImportQRcode : MainAction
    data object ImportClipboard : MainAction
    data object ImportConfigLocal : MainAction
    data class ImportManually(val type: Int) : MainAction
    data object RestartService : MainAction
    data object LocateSelectedServer : MainAction

    data class SelectGroup(val groupId: String) : MainAction
    data class SelectServer(val guid: String) : MainAction
    data class RemoveServer(val guid: String) : MainAction
    data class EditServer(val guid: String, val profile: com.v2ray.ang.dto.entities.ProfileItem) : MainAction
    data class Search(val query: String) : MainAction
    data class ShareQRCode(val guid: String) : MainAction
    data class ShareClipboard(val guid: String) : MainAction
    data class ShareFullContent(val guid: String) : MainAction
    data object DismissQRCodeDialog : MainAction

    data class ImportBatchConfig(val configText: String) : MainAction
    data class RefreshSubscription(val subscriptionId: String) : MainAction
    data class RemoveSubscription(val subscriptionId: String) : MainAction
    data class CompleteLanguageOnboarding(val languageCode: String) : MainAction
    data class ChangeLanguage(val languageCode: String) : MainAction
    data object DismissFirstRunGuide : MainAction
    data object MarkFirstRunGuideSeen : MainAction

    data object LocateHandled : MainAction
}
