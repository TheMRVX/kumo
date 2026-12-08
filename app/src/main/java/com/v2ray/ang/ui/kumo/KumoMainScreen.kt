package com.v2ray.ang.ui.kumo

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import androidx.compose.ui.semantics.stateDescription
import com.v2ray.ang.ui.kumo.components.ActiveServerCard
import com.v2ray.ang.ui.kumo.components.AkatsukiCloudButton
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.TelemetryCapsule
import com.v2ray.ang.ui.kumo.components.TestConnectionButton
import com.v2ray.ang.ui.kumo.components.ToastType
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.sheets.AccountSettingsSheet
import com.v2ray.ang.ui.kumo.sheets.ServerSelectorContent
import com.v2ray.ang.ui.kumo.sheets.ServerSelectorSheet
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.rememberIsPersianLocale
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedProgressText
import com.v2ray.ang.ui.main.ConnectReadiness
import com.v2ray.ang.ui.main.MainAction
import com.v2ray.ang.ui.main.MainStatus
import com.v2ray.ang.ui.main.MainViewModel
import com.v2ray.ang.ui.main.MainViewModelEvent
import com.v2ray.ang.ui.main.resolveConnectReadiness
import com.v2ray.ang.ui.main.resolveDisplayedPingMillis

internal sealed interface ClipboardImportResult {
    data object Empty : ClipboardImportResult
    data object InvalidContent : ClipboardImportResult
    data class Valid(val text: String) : ClipboardImportResult
}

private val SUPPORTED_IMPORT_SCHEMES = listOf(
    "http://",
    "https://",
    "vmess://",
    "vless://",
    "trojan://",
    "ss://",
    "ssr://",
    "socks://",
    "socks5://",
    "wireguard://",
    "wg://",
    "hysteria://",
    "hysteria2://",
    "hy2://",
    "tuic://",
    "naive+https://",
    "naive+quic://"
)

private val BASE64_BATCH_REGEX = Regex("^[A-Za-z0-9+/_-]{16,}={0,2}$")

internal fun classifyClipboardContent(rawText: String?): ClipboardImportResult {
    val trimmed = rawText?.trim().orEmpty()
    if (trimmed.isEmpty()) return ClipboardImportResult.Empty

    val lines = trimmed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val hasSupportedScheme = lines.any { line ->
        val lower = line.lowercase(java.util.Locale.ROOT)
        SUPPORTED_IMPORT_SCHEMES.any { scheme -> lower.startsWith(scheme) }
    }
    if (hasSupportedScheme) return ClipboardImportResult.Valid(trimmed)

    if ((trimmed.startsWith("{") && trimmed.endsWith("}")) ||
        (trimmed.startsWith("[") && trimmed.endsWith("]"))
    ) {
        return ClipboardImportResult.Valid(trimmed)
    }

    val compact = trimmed.filterNot { it.isWhitespace() }
    if (BASE64_BATCH_REGEX.matches(compact)) {
        return ClipboardImportResult.Valid(trimmed)
    }

    return ClipboardImportResult.InvalidContent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KumoMainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit
) {
    val context = LocalContext.current
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val connectionState by mainViewModel.connectionIndicatorState.collectAsStateWithLifecycle()
    val isRunning = uiState.isRunning
    val isTesting = uiState.isTesting
    val rawTestProgressText = (uiState.status as? MainStatus.TestProgress)?.progress
    val testProgressText = rememberLocalizedProgressText(rawTestProgressText)
    val serversFlow = remember(uiState.selectedGroupId, mainViewModel) {
        mainViewModel.serversForGroup(uiState.selectedGroupId)
    }
    val servers by serversFlow.collectAsStateWithLifecycle()
    val selectedGuid = uiState.selectedGuid

    val activeServer = selectedGuid?.takeIf { it.isNotBlank() }?.let { guid ->
        servers.find { it.guid == guid }
    }
    val activeServerName = activeServer?.profile?.remarks
    val activeServerPing = activeServer?.testDelayMillis
    val displayedPingMillis = resolveDisplayedPingMillis(
        isRunning = isRunning,
        status = uiState.status,
        serverPingMillis = activeServerPing
    )

    var showServerSheet by rememberSaveable { mutableStateOf(false) }
    var showAccountSheet by rememberSaveable { mutableStateOf(false) }

    val loadingServersMsg = stringResource(R.string.kumo_loading_servers)
    val noServersMsg = stringResource(R.string.kumo_no_servers)
    val noServerSelectedMsg = stringResource(R.string.kumo_no_server_selected)
    val clipboardEmptyMsg = stringResource(R.string.kumo_clipboard_empty)
    val clipboardInvalidMsg = stringResource(R.string.kumo_clipboard_invalid_content)

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(mainViewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            mainViewModel.viewModelEvent.collect { event ->
                when (event) {
                    is MainViewModelEvent.SmartConnectReady -> {
                        showServerSheet = false
                        onAction(MainAction.ConnectSelectedServer)
                    }
                }
            }
        }
    }

    val isSubscriptionSyncing = uiState.isSubscriptionSyncing

    val handleClipboardPaste: () -> Unit = {
        if (!isSubscriptionSyncing) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val rawText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.text?.toString()
            when (val result = classifyClipboardContent(rawText)) {
                ClipboardImportResult.Empty -> {
                    KumoToastManager.show(clipboardEmptyMsg, ToastType.WARNING)
                }

                ClipboardImportResult.InvalidContent -> {
                    KumoToastManager.show(clipboardInvalidMsg, ToastType.WARNING)
                }

                is ClipboardImportResult.Valid -> {
                    onAction(MainAction.ImportBatchConfig(result.text))
                }
            }
        }
    }

    val handlePingTap: () -> Unit = {
        if (isTesting) {
            onAction(MainAction.CancelTesting)
        } else {
            onAction(MainAction.TestCurrentServer)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedLayout = maxWidth >= KumoLayout.ExpandedBreakpoint

        val handleConnectToggle: () -> Unit = {
            if (isRunning) {
                onAction(MainAction.ToggleService)
            } else {
                when (resolveConnectReadiness(uiState.isInitialServersLoaded, selectedGuid, servers)) {
                    ConnectReadiness.LoadingServers -> {
                        KumoToastManager.show(loadingServersMsg, ToastType.INFO)
                    }

                    ConnectReadiness.NoServersAvailable -> {
                        KumoToastManager.show(noServersMsg, ToastType.WARNING)
                        showAccountSheet = true
                    }

                    ConnectReadiness.RequiresExplicitSelection -> {
                        KumoToastManager.show(noServerSelectedMsg, ToastType.WARNING)
                        if (!isExpandedLayout) {
                            showServerSheet = true
                        }
                    }

                    is ConnectReadiness.Ready -> {
                        onAction(MainAction.ToggleService)
                    }
                }
            }
        }

        Scaffold(
            containerColor = KumoColor.PureBlack,
            topBar = {
                KumoTopBar(
                    isExpandedLayout = isExpandedLayout,
                    onChangeLanguage = { languageCode ->
                        onAction(MainAction.ChangeLanguage(languageCode))
                    },
                    onOpenSettings = { showAccountSheet = true }
                )
            }
        ) { innerPadding ->
            if (isExpandedLayout) {
                // Desktop / Tablet / Unfolded: Centered Two-Column Split Workspace
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = KumoLayout.DesktopMaxWidth)
                            .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(KumoSpacing.xxl),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary Left Pane: Hero Cloud, Telemetry & Onboarding
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            AkatsukiCloudButton(
                                connectionState = connectionState,
                                onToggleClick = handleConnectToggle,
                                modifier = Modifier.padding(vertical = KumoSpacing.md)
                            )

                            Spacer(modifier = Modifier.height(KumoSpacing.xl))

                            TelemetryCapsule(
                                pingMillis = displayedPingMillis,
                                isRunning = isRunning,
                                isTesting = isTesting,
                                testProgressText = testProgressText,
                                onPingClick = handlePingTap,
                                modifier = Modifier.widthIn(max = 460.dp)
                            )

                            TestConnectionButton(
                                visible = isRunning,
                                isTesting = isTesting,
                                onClick = handlePingTap
                            )

                            if (servers.isEmpty()) {
                                Spacer(modifier = Modifier.height(KumoSpacing.xl))
                                OnboardingCard(
                                    isSyncing = isSubscriptionSyncing,
                                    onAddSubClick = { showAccountSheet = true },
                                    onPasteClick = handleClipboardPaste,
                                    modifier = Modifier.widthIn(max = 460.dp)
                                )
                            }
                        }

                        // Secondary Right Pane: Persistent Inline Server Panel
                        Box(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                                .kumoCard(
                                    shape = KumoRadius.cardShape,
                                    backgroundColor = KumoColor.ObsidianCard,
                                    borderColor = KumoColor.WhiteHairline
                                )
                                .padding(KumoSpacing.xl)
                        ) {
                            ServerSelectorContent(
                                servers = servers,
                                selectedGuid = selectedGuid.orEmpty(),
                                isTesting = isTesting,
                                testingServerGuids = uiState.testingServerGuids,
                                isSmartConnecting = uiState.isSmartConnecting,
                                testProgressText = testProgressText,
                                onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                                onSmartConnect = { onAction(MainAction.SmartConnect) },
                                onPingAll = { onAction(MainAction.TestRealAllServers) },
                                onCancelTesting = { onAction(MainAction.CancelTesting) },
                                onAddSubscriptionClick = { showAccountSheet = true },
                                fillListHeight = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                // Mobile / Compact: Thumb-Friendly Single Column Workspace
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = KumoSpacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(KumoSpacing.sm))

                    AkatsukiCloudButton(
                        connectionState = connectionState,
                        onToggleClick = handleConnectToggle,
                        modifier = Modifier.padding(vertical = KumoSpacing.lg)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TelemetryCapsule(
                            pingMillis = displayedPingMillis,
                            isRunning = isRunning,
                            isTesting = isTesting,
                            testProgressText = testProgressText,
                            onPingClick = handlePingTap,
                            modifier = Modifier.widthIn(max = 480.dp)
                        )

                        TestConnectionButton(
                            visible = isRunning,
                            isTesting = isTesting,
                            onClick = handlePingTap
                        )
                    }

                    Spacer(modifier = Modifier.height(KumoSpacing.xl))

                    if (servers.isEmpty()) {
                        OnboardingCard(
                            isSyncing = isSubscriptionSyncing,
                            onAddSubClick = { showAccountSheet = true },
                            onPasteClick = handleClipboardPaste,
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .padding(bottom = KumoSpacing.xxl)
                        )
                    } else {
                        ActiveServerCard(
                            serverName = activeServerName,
                            pingMillis = displayedPingMillis ?: activeServerPing,
                            onClick = { showServerSheet = true },
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .padding(bottom = KumoSpacing.xxl)
                        )
                    }
                }
            }
        }

        // Mobile-Only Server Selection Bottom Sheet
        if (showServerSheet && !isExpandedLayout) {
            ServerSelectorSheet(
                servers = servers,
                selectedGuid = selectedGuid.orEmpty(),
                isTesting = isTesting,
                testingServerGuids = uiState.testingServerGuids,
                isSmartConnecting = uiState.isSmartConnecting,
                testProgressText = testProgressText,
                onSelectServer = { guid ->
                    onAction(MainAction.SelectServer(guid))
                },
                onSmartConnect = {
                    onAction(MainAction.SmartConnect)
                },
                onPingAll = {
                    onAction(MainAction.TestRealAllServers)
                },
                onCancelTesting = {
                    onAction(MainAction.CancelTesting)
                },
                onAddSubscriptionClick = {
                    showAccountSheet = true
                },
                onDismissRequest = { showServerSheet = false }
            )
        }
    }

    // Account & Settings Modal Bottom Sheet
    if (showAccountSheet) {
        AccountSettingsSheet(
            activeSubscription = uiState.activeSubscription,
            isSyncing = isSubscriptionSyncing,
            onImportConfig = { config ->
                onAction(MainAction.ImportBatchConfig(config))
            },
            onScanQrClick = {
                onAction(MainAction.ImportQRcode)
            },
            onRefreshSubscription = { subId ->
                onAction(MainAction.RefreshSubscription(subId))
            },
            onRemoveSubscription = { subId ->
                onAction(MainAction.RemoveSubscription(subId))
            },
            onUpdateSubscriptions = {
                onAction(MainAction.UpdateSubscriptions)
            },
            onChangeLanguage = { languageCode ->
                onAction(MainAction.ChangeLanguage(languageCode))
            },
            onDismissRequest = { showAccountSheet = false }
        )
    }
}

internal fun resolveLanguageSwitchLabelRes(isPersian: Boolean): Int =
    if (isPersian) R.string.kumo_lang_english else R.string.kumo_lang_persian

@Composable
private fun KumoTopBar(
    isExpandedLayout: Boolean,
    onChangeLanguage: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val isFa = rememberIsPersianLocale()
    val langLabel = stringResource(resolveLanguageSwitchLabelRes(isFa))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isExpandedLayout) Modifier.widthIn(max = KumoLayout.DesktopMaxWidth)
                    else Modifier
                )
                .padding(
                    horizontal = if (isExpandedLayout) KumoSpacing.xxl else KumoSpacing.xl,
                    vertical = KumoSpacing.md
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KUMO",
                style = KumoTextStyles.brandWordmark,
                color = KumoColor.TextPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
            ) {
                // Language Toggle Pill (enforced >= 48dp touch target)
                Box(
                    modifier = Modifier
                        .heightIn(min = KumoLayout.MinTouchTarget)
                        .widthIn(min = KumoLayout.MinTouchTarget)
                        .testTag("kumo_language_toggle_button")
                        .semantics(mergeDescendants = true) {}
                        .clip(KumoRadius.pillShape)
                        .background(KumoColor.ElevatedSurface, KumoRadius.pillShape)
                        .border(KumoBorder.hairline, KumoColor.WhiteHairline, KumoRadius.pillShape)
                        .appleClickable(
                            shape = KumoRadius.pillShape,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.kumo_acc_switch_language),
                            onClick = {
                                val target = if (isFa) Language.ENGLISH.code else Language.PERSIAN.code
                                onChangeLanguage(target)
                            }
                        )
                        .padding(horizontal = KumoSpacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = langLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = KumoColor.TextPrimary
                    )
                }

                // Account & Settings Button (enforced 48dp circle touch target)
                Box(
                    modifier = Modifier
                        .size(KumoLayout.MinTouchTarget)
                        .testTag("kumo_settings_button")
                        .clip(CircleShape)
                        .background(KumoColor.ElevatedSurface, CircleShape)
                        .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape)
                        .appleClickable(
                            shape = CircleShape,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.kumo_acc_open_settings),
                            onClick = onOpenSettings
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.kumo_acc_open_settings),
                        tint = KumoColor.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingCard(
    isSyncing: Boolean,
    onAddSubClick: () -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kumo_onboarding_card")
            .kumoCard(
                shape = KumoRadius.cardShape,
                backgroundColor = KumoColor.ObsidianCard
            )
            .padding(KumoSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.kumo_onboarding_title),
            style = MaterialTheme.typography.titleMedium,
            color = KumoColor.TextPrimary
        )
        Spacer(modifier = Modifier.height(KumoSpacing.xs))
        Text(
            text = stringResource(R.string.kumo_onboarding_desc),
            style = MaterialTheme.typography.bodySmall,
            color = KumoColor.TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(KumoSpacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
        ) {
            Row(
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = KumoLayout.MinTouchTarget)
                    .testTag("kumo_onboarding_add_button")
                    .kumoCard(
                        shape = KumoRadius.controlShape,
                        backgroundColor = KumoColor.AkatsukiRed,
                        borderColor = Color.Transparent,
                        borderWidth = 0.dp
                    )
                    .appleClickable(
                        shape = KumoRadius.controlShape,
                        role = Role.Button,
                        onClick = onAddSubClick
                    )
                    .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.md),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AddLink,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.kumo_add_subscription),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }

            val syncingHint = stringResource(R.string.kumo_sync_actions_disabled_hint)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = KumoLayout.MinTouchTarget)
                    .testTag("kumo_onboarding_paste_button")
                    .alpha(if (isSyncing) 0.68f else 1f)
                    .semantics {
                        if (isSyncing) {
                            stateDescription = syncingHint
                        }
                    }
                    .kumoCard(
                        shape = KumoRadius.controlShape,
                        backgroundColor = KumoColor.ElevatedSurface
                    )
                    .appleClickable(
                        enabled = !isSyncing,
                        shape = KumoRadius.controlShape,
                        role = Role.Button,
                        onClick = onPasteClick
                    )
                    .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.md),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = KumoColor.AkatsukiRedVibrant
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = null,
                        tint = KumoColor.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSyncing) {
                        stringResource(R.string.kumo_subscription_syncing)
                    } else {
                        stringResource(R.string.kumo_paste)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = KumoColor.TextPrimary
                )
            }
        }
    }
}
