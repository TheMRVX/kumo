package com.v2ray.ang.ui.kumo

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.components.AkatsukiCloudButton
import com.v2ray.ang.ui.kumo.components.FirstRunGuideBanner
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ServerDrawerPeekContentHeight
import com.v2ray.ang.ui.kumo.components.ServerDrawerPeekHeader
import com.v2ray.ang.ui.kumo.components.ServiceInfoSummaryTile
import com.v2ray.ang.ui.kumo.components.SubscriptionHoverTooltip
import com.v2ray.ang.ui.kumo.components.TelemetryCapsule
import com.v2ray.ang.ui.kumo.components.TestConnectionButton
import com.v2ray.ang.ui.kumo.components.ToastType
import com.v2ray.ang.ui.kumo.components.shouldShowAddSubscriptionHoverHint
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.sheets.KumoSubscriptionScreen
import com.v2ray.ang.ui.kumo.sheets.ServerSelectorContent
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedProgressText
import com.v2ray.ang.ui.main.ConnectReadiness
import com.v2ray.ang.ui.main.MainAction
import com.v2ray.ang.ui.main.MainStatus
import com.v2ray.ang.ui.main.MainViewModel
import com.v2ray.ang.ui.main.MainViewModelEvent
import com.v2ray.ang.ui.main.resolveConnectReadiness
import com.v2ray.ang.ui.main.resolveDisplayedPingMillis
import kotlinx.coroutines.launch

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

    var showSubscriptionScreen by rememberSaveable { mutableStateOf(false) }

    val openSettingsScreen: () -> Unit = {
        context.startActivity(Intent(context, KumoSettingsActivity::class.java))
    }

    val loadingServersMsg = stringResource(R.string.kumo_loading_servers)
    val noServersMsg = stringResource(R.string.kumo_no_servers)
    val noServerSelectedMsg = stringResource(R.string.kumo_no_server_selected)

    val isSubscriptionSyncing = uiState.isSubscriptionSyncing
    val activeSubscription = uiState.activeSubscription
    val coroutineScope = rememberCoroutineScope()

    val bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val bottomSheetScaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = bottomSheetState
    )

    LaunchedEffect(uiState.showFirstRunGuide) {
        if (uiState.showFirstRunGuide) {
            onAction(MainAction.MarkFirstRunGuideSeen)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(mainViewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            mainViewModel.viewModelEvent.collect { event ->
                when (event) {
                    is MainViewModelEvent.SmartConnectReady -> {
                        coroutineScope.launch {
                            if (bottomSheetState.currentValue == SheetValue.Expanded) {
                                bottomSheetState.partialExpand()
                            }
                        }
                        onAction(MainAction.ConnectSelectedServer)
                    }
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

    val handleUpdateServers: () -> Unit = {
        activeSubscription?.let { sub ->
            onAction(MainAction.RefreshSubscription(sub.id))
        } ?: onAction(MainAction.UpdateSubscriptions)
    }

    if (showSubscriptionScreen) {
        KumoSubscriptionScreen(
            activeSubscription = activeSubscription,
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
            onNavigateBack = { showSubscriptionScreen = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedLayout = maxWidth >= KumoLayout.ExpandedBreakpoint
        val screenMaxHeight = maxHeight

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
                        showSubscriptionScreen = true
                    }

                    ConnectReadiness.RequiresExplicitSelection -> {
                        KumoToastManager.show(noServerSelectedMsg, ToastType.WARNING)
                        if (!isExpandedLayout) {
                            coroutineScope.launch {
                                bottomSheetState.expand()
                            }
                        }
                    }

                    is ConnectReadiness.Ready -> {
                        onAction(MainAction.ToggleService)
                    }
                }
            }
        }

        if (isExpandedLayout) {
            // Desktop / Tablet / Unfolded: Centered Two-Column Split Workspace
            Scaffold(
                containerColor = KumoColor.PureBlack,
                topBar = {
                    KumoTopBar(
                        isExpandedLayout = true,
                        onOpenSettings = openSettingsScreen
                    )
                }
            ) { innerPadding ->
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
                        // Primary Left Pane: Hero Cloud, Telemetry, Guide & Minimal Service Tile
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
                                connectionStatus = connectionState.status,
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

                            Spacer(modifier = Modifier.height(KumoSpacing.xl))

                            if (shouldShowAddSubscriptionHoverHint(
                                    hasActiveSubscription = activeSubscription != null,
                                    isDrawerExpanded = false
                                )
                            ) {
                                SubscriptionHoverTooltip(
                                    onClick = { showSubscriptionScreen = true },
                                    modifier = Modifier.padding(bottom = KumoSpacing.xs)
                                )
                            }

                            ServiceInfoSummaryTile(
                                activeSubscription = activeSubscription,
                                onClick = { showSubscriptionScreen = true },
                                isSubscriptionSyncing = isSubscriptionSyncing,
                                onRefreshSubscription = handleUpdateServers,
                                modifier = Modifier.widthIn(max = 460.dp)
                            )

                            if (uiState.showFirstRunGuide) {
                                Spacer(modifier = Modifier.height(KumoSpacing.md))
                                FirstRunGuideBanner(
                                    hasServiceOrServers = activeSubscription != null || servers.isNotEmpty(),
                                    hasSelectedServer = activeServer != null,
                                    isExpandedLayout = true,
                                    onAddServiceStepClick = { showSubscriptionScreen = true },
                                    onSelectServerStepClick = {},
                                    onDismiss = { onAction(MainAction.DismissFirstRunGuide) },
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
                                hasActiveSubscription = activeSubscription != null,
                                isSubscriptionSyncing = isSubscriptionSyncing,
                                onUpdateServers = handleUpdateServers,
                                onAddSubscriptionClick = { showSubscriptionScreen = true },
                                fillListHeight = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        } else {
            // Mobile / Compact: Untouched Upper 4/5 + Persistent Pull-Up Server Drawer
            val isDrawerExpanded = bottomSheetState.currentValue == SheetValue.Expanded ||
                bottomSheetState.targetValue == SheetValue.Expanded

            BackHandler(enabled = isDrawerExpanded) {
                coroutineScope.launch {
                    bottomSheetState.partialExpand()
                }
            }

            val navBarBottomPadding = WindowInsets.navigationBars
                .asPaddingValues()
                .calculateBottomPadding()
            val sheetPeekHeight = ServerDrawerPeekContentHeight + navBarBottomPadding
            val expandedDrawerListHeight = (
                screenMaxHeight - ServerDrawerPeekContentHeight - navBarBottomPadding - 96.dp
                ).coerceAtLeast(360.dp)
            val sheetShape = RoundedCornerShape(topStart = KumoRadius.xl, topEnd = KumoRadius.xl)

            BottomSheetScaffold(
                scaffoldState = bottomSheetScaffoldState,
                containerColor = KumoColor.PureBlack,
                sheetContainerColor = KumoColor.ObsidianCard,
                sheetContentColor = KumoColor.TextPrimary,
                sheetShape = sheetShape,
                sheetTonalElevation = 0.dp,
                sheetShadowElevation = 0.dp,
                sheetDragHandle = null,
                sheetPeekHeight = sheetPeekHeight,
                topBar = {
                    KumoTopBar(
                        isExpandedLayout = false,
                        onOpenSettings = openSettingsScreen,
                        onEmptySpaceTap = if (isDrawerExpanded) {
                            {
                                coroutineScope.launch {
                                    bottomSheetState.partialExpand()
                                }
                            }
                        } else null
                    )
                },
                sheetContent = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                val strokePx = KumoBorder.hairline.toPx()
                                val radiusPx = KumoRadius.xl.toPx()
                                drawRoundRect(
                                    color = KumoColor.WhiteHairline,
                                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                                    size = Size(
                                        width = size.width - strokePx,
                                        height = size.height + radiusPx
                                    ),
                                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                                    style = Stroke(width = strokePx)
                                )
                            }
                    ) {
                        ServerDrawerPeekHeader(
                            activeServerName = activeServerName,
                            activeServerPingMillis = activeServerPing,
                            serverCount = servers.size,
                            activeSubscription = activeSubscription,
                            isDrawerExpanded = isDrawerExpanded,
                            onServerColumnClick = {
                                coroutineScope.launch {
                                    if (bottomSheetState.currentValue == SheetValue.Expanded) {
                                        bottomSheetState.partialExpand()
                                    } else {
                                        bottomSheetState.expand()
                                    }
                                }
                            },
                            onServiceColumnClick = { showSubscriptionScreen = true },
                            isSubscriptionSyncing = isSubscriptionSyncing,
                            onRefreshSubscription = handleUpdateServers
                        )

                        HorizontalDivider(
                            thickness = KumoBorder.hairline,
                            color = KumoColor.WhiteHairlineSubtle
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(expandedDrawerListHeight)
                                .navigationBarsPadding()
                                .padding(
                                    start = KumoSpacing.xl,
                                    end = KumoSpacing.xl,
                                    top = KumoSpacing.lg,
                                    bottom = KumoSpacing.md
                                )
                        ) {
                            ServerSelectorContent(
                                servers = servers,
                                selectedGuid = selectedGuid.orEmpty(),
                                isTesting = isTesting,
                                testingServerGuids = uiState.testingServerGuids,
                                isSmartConnecting = uiState.isSmartConnecting,
                                testProgressText = testProgressText,
                                onSelectServer = { guid ->
                                    onAction(MainAction.SelectServer(guid))
                                    coroutineScope.launch {
                                        bottomSheetState.partialExpand()
                                    }
                                },
                                onSmartConnect = { onAction(MainAction.SmartConnect) },
                                onPingAll = { onAction(MainAction.TestRealAllServers) },
                                onCancelTesting = { onAction(MainAction.CancelTesting) },
                                hasActiveSubscription = activeSubscription != null,
                                isSubscriptionSyncing = isSubscriptionSyncing,
                                onUpdateServers = handleUpdateServers,
                                onAddSubscriptionClick = {
                                    coroutineScope.launch {
                                        bottomSheetState.partialExpand()
                                    }
                                    showSubscriptionScreen = true
                                },
                                showServerCountSubtitle = false,
                                fillListHeight = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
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
                                connectionStatus = connectionState.status,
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

                        if (uiState.showFirstRunGuide) {
                            Spacer(modifier = Modifier.height(KumoSpacing.lg))
                            FirstRunGuideBanner(
                                hasServiceOrServers = activeSubscription != null || servers.isNotEmpty(),
                                hasSelectedServer = activeServer != null,
                                isExpandedLayout = false,
                                onAddServiceStepClick = { showSubscriptionScreen = true },
                                onSelectServerStepClick = {
                                    coroutineScope.launch {
                                        bottomSheetState.expand()
                                    }
                                },
                                onDismiss = { onAction(MainAction.DismissFirstRunGuide) },
                                modifier = Modifier
                                    .widthIn(max = 480.dp)
                                    .padding(bottom = KumoSpacing.md)
                            )
                        } else {
                            Spacer(modifier = Modifier.height(KumoSpacing.xl))
                        }
                    }

                    // Tapping the empty area above the expanded server drawer collapses it cleanly
                    if (isDrawerExpanded) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("kumo_drawer_dismiss_scrim")
                                .background(Color.Black.copy(alpha = 0.48f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClickLabel = stringResource(R.string.kumo_acc_collapse_server_drawer),
                                    onClick = {
                                        coroutineScope.launch {
                                            bottomSheetState.partialExpand()
                                        }
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

internal fun resolveLanguageSwitchLabelRes(isPersian: Boolean): Int =
    if (isPersian) R.string.kumo_lang_english else R.string.kumo_lang_persian

@Composable
private fun KumoTopBar(
    isExpandedLayout: Boolean,
    onOpenSettings: () -> Unit,
    onEmptySpaceTap: (() -> Unit)? = null
) {
    val settingsIconSize = 22.dp
    // Compensate for the invisible inset inside the 48dp borderless touch target so the
    // visible icon edge aligns flush with the 24dp outer margin of the main content cards.
    val settingsIconOpticalInset = (KumoLayout.MinTouchTarget - settingsIconSize) / 2

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onEmptySpaceTap != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onEmptySpaceTap
                    )
                } else {
                    Modifier
                }
            )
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
                    start = KumoSpacing.xxl,
                    end = (KumoSpacing.xxl - settingsIconOpticalInset).coerceAtLeast(0.dp),
                    top = KumoSpacing.sm,
                    bottom = KumoSpacing.sm
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KUMO",
                style = KumoTextStyles.brandWordmark,
                color = KumoColor.TextPrimary
            )

            // Account & Settings Button (borderless 48dp circle touch target)
            Box(
                modifier = Modifier
                    .size(KumoLayout.MinTouchTarget)
                    .testTag("kumo_settings_button")
                    .clip(CircleShape)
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
                    modifier = Modifier.size(settingsIconSize)
                )
            }
        }
    }
}
