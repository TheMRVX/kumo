package com.v2ray.ang.ui.kumo

import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.settings.AdvancedSettingDialog
import com.v2ray.ang.ui.kumo.settings.ConnectionTestingSettingsSection
import com.v2ray.ang.ui.kumo.settings.CoreAndDnsSettingsSection
import com.v2ray.ang.ui.kumo.settings.FragmentSettingsSection
import com.v2ray.ang.ui.kumo.settings.KumoListPickerDialog
import com.v2ray.ang.ui.kumo.settings.KumoSettingsAction
import com.v2ray.ang.ui.kumo.settings.KumoSettingsEffectHandler
import com.v2ray.ang.ui.kumo.settings.KumoSettingsRefreshOnResume
import com.v2ray.ang.ui.kumo.settings.KumoSettingsTopBar
import com.v2ray.ang.ui.kumo.settings.KumoSettingsUiState
import com.v2ray.ang.ui.kumo.settings.KumoSettingsViewModel
import com.v2ray.ang.ui.kumo.settings.KumoTextEditDialog
import com.v2ray.ang.ui.kumo.settings.LocalProxySettingsSection
import com.v2ray.ang.ui.kumo.settings.MuxSettingsSection
import com.v2ray.ang.ui.kumo.settings.ObservatorySettingsSection
import com.v2ray.ang.ui.kumo.settings.RoutingAndDiagnosticsSection
import com.v2ray.ang.ui.kumo.settings.RunModeAndRootSettingsSection
import com.v2ray.ang.ui.kumo.settings.VpnTunnelSettingsSection
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTheme

/**
 * Complete Advanced Settings screen exposing all 9 collapsible KUMO cards wired strictly to
 * [KumoSettingsViewModel].
 */
class KumoAdvancedSettingsActivity : HelperBaseComponentActivity() {

    private val viewModel: KumoSettingsViewModel by viewModels()

    @Composable
    override fun ScreenContent() {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        KumoSettingsEffectHandler(viewModel)
        KumoSettingsRefreshOnResume(viewModel)

        KumoTheme {
            KumoAdvancedSettingsScreen(
                state = state,
                onAction = viewModel::onAction,
                onNavigateBack = { finish() }
            )
        }
    }
}

@Composable
fun KumoAdvancedSettingsScreen(
    state: KumoSettingsUiState,
    onAction: (KumoSettingsAction) -> Unit,
    onNavigateBack: () -> Unit
) {
    // Sections A, B, C expanded by default; Sections D-I collapsed by default.
    var routingExpanded by rememberSaveable { mutableStateOf(true) }
    var fragmentExpanded by rememberSaveable { mutableStateOf(true) }
    var vpnExpanded by rememberSaveable { mutableStateOf(true) }
    var coreExpanded by rememberSaveable { mutableStateOf(false) }
    var localProxyExpanded by rememberSaveable { mutableStateOf(false) }
    var muxExpanded by rememberSaveable { mutableStateOf(false) }
    var testingExpanded by rememberSaveable { mutableStateOf(false) }
    var observatoryExpanded by rememberSaveable { mutableStateOf(false) }
    var modeExpanded by rememberSaveable { mutableStateOf(false) }

    var activeDialog by remember { mutableStateOf<AdvancedSettingDialog?>(null) }

    Scaffold(
        containerColor = KumoColor.PureBlack,
        topBar = {
            KumoSettingsTopBar(
                title = stringResource(R.string.kumo_advanced_settings),
                backTestTag = "kumo_advanced_settings_back_button",
                titleTestTag = "kumo_advanced_settings_title",
                onNavigateBack = onNavigateBack,
                isLoading = state.isLoading
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = KumoLayout.SheetMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.lg)
                    .testTag("kumo_advanced_settings_list"),
                verticalArrangement = Arrangement.spacedBy(KumoSpacing.lg)
            ) {
                RoutingAndDiagnosticsSection(
                    state = state,
                    expanded = routingExpanded,
                    onToggleExpand = { routingExpanded = !routingExpanded },
                    onAction = onAction
                )

                FragmentSettingsSection(
                    state = state,
                    expanded = fragmentExpanded,
                    onToggleExpand = { fragmentExpanded = !fragmentExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                VpnTunnelSettingsSection(
                    state = state,
                    expanded = vpnExpanded,
                    onToggleExpand = { vpnExpanded = !vpnExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                CoreAndDnsSettingsSection(
                    state = state,
                    expanded = coreExpanded,
                    onToggleExpand = { coreExpanded = !coreExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                LocalProxySettingsSection(
                    state = state,
                    expanded = localProxyExpanded,
                    onToggleExpand = { localProxyExpanded = !localProxyExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                MuxSettingsSection(
                    state = state,
                    expanded = muxExpanded,
                    onToggleExpand = { muxExpanded = !muxExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                ConnectionTestingSettingsSection(
                    state = state,
                    expanded = testingExpanded,
                    onToggleExpand = { testingExpanded = !testingExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                ObservatorySettingsSection(
                    state = state,
                    expanded = observatoryExpanded,
                    onToggleExpand = { observatoryExpanded = !observatoryExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                RunModeAndRootSettingsSection(
                    state = state,
                    expanded = modeExpanded,
                    onToggleExpand = { modeExpanded = !modeExpanded },
                    onAction = onAction,
                    onOpenDialog = { activeDialog = it }
                )

                Spacer(modifier = Modifier.height(KumoSpacing.lg))
            }
        }
    }

    when (val dialog = activeDialog) {
        is AdvancedSettingDialog.Picker -> {
            KumoListPickerDialog(
                title = dialog.title,
                entries = dialog.entries,
                values = dialog.values,
                selectedValue = dialog.selectedValue,
                onSelect = dialog.onSelect,
                onDismiss = { activeDialog = null }
            )
        }

        is AdvancedSettingDialog.TextInput -> {
            KumoTextEditDialog(
                title = dialog.title,
                initialValue = dialog.initialValue,
                placeholder = dialog.placeholder,
                isNumber = dialog.isNumber,
                allowNegative = dialog.allowNegative,
                isPassword = dialog.isPassword,
                onConfirm = dialog.onConfirm,
                onDismiss = { activeDialog = null }
            )
        }

        null -> Unit
    }
}
