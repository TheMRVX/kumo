package com.v2ray.ang.ui.kumo.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R

@Composable
internal fun LocalProxySettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val defaultPlaceholder = stringResource(R.string.kumo_settings_value_default)
    val notSetPlaceholder = stringResource(R.string.kumo_settings_value_not_set)
    val socksPortTitle = stringResource(R.string.title_pref_socks_port)
    val socksUsernameTitle = stringResource(R.string.title_pref_socks_username)
    val socksPasswordTitle = stringResource(R.string.title_pref_socks_password)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.kumo_settings_section_local_proxy),
        icon = Icons.Default.Share,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_proxy_header"
    ) {
        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_enable_local_proxy),
            subtitle = stringResource(R.string.summary_pref_enable_local_proxy),
            checked = state.enableLocalProxy,
            enabled = !state.isLocalProxyForced,
            testTag = "kumo_adv_local_proxy_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetEnableLocalProxy(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_proxy_sharing_enabled),
            subtitle = stringResource(R.string.summary_pref_proxy_sharing_enabled),
            checked = state.proxySharingEnabled,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_proxy_sharing_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetProxySharingEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_dynamic_socks_port),
            subtitle = stringResource(R.string.summary_pref_dynamic_socks_port),
            checked = state.dynamicSocksPort,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_dynamic_socks_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetDynamicSocksPort(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = socksPortTitle,
            value = state.socksPort,
            placeholder = defaultPlaceholder,
            enabled = state.isSocksPortEditable,
            testTag = "kumo_adv_socks_port_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = socksPortTitle,
                        initialValue = state.socksPort,
                        placeholder = defaultPlaceholder,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetSocksPort(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = socksUsernameTitle,
            value = state.socksUsername,
            placeholder = notSetPlaceholder,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_socks_user_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = socksUsernameTitle,
                        initialValue = state.socksUsername,
                        placeholder = notSetPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetSocksUsername(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = socksPasswordTitle,
            value = formatPasswordPreview(state.socksPassword),
            placeholder = notSetPlaceholder,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_socks_pass_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = socksPasswordTitle,
                        initialValue = state.socksPassword,
                        placeholder = notSetPlaceholder,
                        isPassword = true,
                        onConfirm = { onAction(KumoSettingsAction.SetSocksPassword(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_socks_enable_udp),
            subtitle = stringResource(R.string.summary_pref_socks_enable_udp),
            checked = state.socksEnableUdp,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_socks_udp_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetSocksEnableUdp(it)) }
        )
    }
}

@Composable
internal fun MuxSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val concurrencyTitle = stringResource(R.string.title_pref_mux_concurrency)
    val xudpConcurrencyTitle = stringResource(R.string.title_pref_mux_xudp_concurrency)
    val xudpQuicTitle = stringResource(R.string.title_pref_mux_xudp_quic)
    val xudpQuicEntries = stringArrayResource(R.array.mux_xudp_quic_entries).toList()
    val xudpQuicValues = stringArrayResource(R.array.mux_xudp_quic_value).toList()

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_mux_settings),
        icon = Icons.Default.Layers,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_mux_header"
    ) {
        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_mux_enabled),
            subtitle = stringResource(R.string.summary_pref_mux_enabled),
            checked = state.muxEnabled,
            testTag = "kumo_adv_mux_enabled_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetMuxEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = concurrencyTitle,
            value = state.muxConcurrency,
            placeholder = KumoSettingsUiState.DEFAULT_MUX_CONCURRENCY,
            enabled = state.muxEnabled,
            testTag = "kumo_adv_mux_concurrency_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = concurrencyTitle,
                        initialValue = state.muxConcurrency,
                        placeholder = KumoSettingsUiState.DEFAULT_MUX_CONCURRENCY,
                        isNumber = true,
                        allowNegative = true,
                        onConfirm = { onAction(KumoSettingsAction.SetMuxConcurrency(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = xudpConcurrencyTitle,
            value = state.muxXudpConcurrency,
            placeholder = AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY,
            enabled = state.muxEnabled,
            testTag = "kumo_adv_mux_xudp_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = xudpConcurrencyTitle,
                        initialValue = state.muxXudpConcurrency,
                        placeholder = AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY,
                        isNumber = true,
                        allowNegative = true,
                        onConfirm = { onAction(KumoSettingsAction.SetMuxXudpConcurrency(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = xudpQuicTitle,
            value = resolveListEntryLabel(state.muxXudpQuic, xudpQuicEntries, xudpQuicValues),
            enabled = state.isMuxXudpQuicEnabled,
            testTag = "kumo_adv_mux_quic_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = xudpQuicTitle,
                        entries = xudpQuicEntries,
                        values = xudpQuicValues,
                        selectedValue = state.muxXudpQuic,
                        onSelect = { onAction(KumoSettingsAction.SetMuxXudpQuic(it)) }
                    )
                )
            }
        )
    }
}

@Composable
internal fun ConnectionTestingSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val defaultPlaceholder = stringResource(R.string.kumo_settings_value_default)
    val delayTestUrlTitle = stringResource(R.string.title_pref_delay_test_url)
    val pingConcurrencyTitle = stringResource(R.string.title_pref_real_ping_concurrency)
    val ipApiUrlTitle = stringResource(R.string.title_pref_ip_api_url)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.kumo_settings_section_testing),
        icon = Icons.Default.NetworkCheck,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_testing_header"
    ) {
        KumoSettingValueRow(
            title = delayTestUrlTitle,
            value = state.delayTestUrl,
            placeholder = defaultPlaceholder,
            testTag = "kumo_adv_delay_url_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = delayTestUrlTitle,
                        initialValue = state.delayTestUrl,
                        placeholder = defaultPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetDelayTestUrl(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = pingConcurrencyTitle,
            value = state.realPingConcurrency,
            placeholder = KumoSettingsUiState.DEFAULT_REAL_PING_CONCURRENCY,
            testTag = "kumo_adv_ping_concurrency_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = pingConcurrencyTitle,
                        initialValue = state.realPingConcurrency,
                        placeholder = KumoSettingsUiState.DEFAULT_REAL_PING_CONCURRENCY,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetRealPingConcurrency(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = ipApiUrlTitle,
            value = state.ipApiUrl,
            placeholder = defaultPlaceholder,
            testTag = "kumo_adv_ip_api_url_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = ipApiUrlTitle,
                        initialValue = state.ipApiUrl,
                        placeholder = defaultPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetIpApiUrl(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_auto_remove_invalid_after_test),
            subtitle = stringResource(R.string.summary_pref_auto_remove_invalid_after_test),
            checked = state.autoRemoveInvalidAfterTest,
            testTag = "kumo_adv_auto_remove_invalid_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetAutoRemoveInvalidAfterTest(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_auto_sort_after_test),
            subtitle = stringResource(R.string.summary_pref_auto_sort_after_test),
            checked = state.autoSortAfterTest,
            testTag = "kumo_adv_auto_sort_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetAutoSortAfterTest(it)) }
        )
    }
}

@Composable
internal fun ObservatorySettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val pingIntervalTitle = stringResource(R.string.title_pref_observatory_least_ping_interval)
    val loadIntervalTitle = stringResource(R.string.title_pref_observatory_least_load_interval)
    val loadMethodTitle = stringResource(R.string.title_pref_observatory_least_load_method)
    val loadMethodEntries = stringArrayResource(R.array.observatory_least_load_method).toList()
    val loadSamplingTitle = stringResource(R.string.title_pref_observatory_least_load_sampling)
    val loadTimeoutTitle = stringResource(R.string.title_pref_observatory_least_load_timeout)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_observatory_settings),
        icon = Icons.Default.MonitorHeart,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_observatory_header"
    ) {
        KumoSettingValueRow(
            title = pingIntervalTitle,
            value = state.observatoryLeastPingInterval,
            placeholder = AppConfig.OBSERVATORY_LEAST_PING_INTERVAL,
            testTag = "kumo_adv_obs_ping_interval_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = pingIntervalTitle,
                        initialValue = state.observatoryLeastPingInterval,
                        placeholder = AppConfig.OBSERVATORY_LEAST_PING_INTERVAL,
                        onConfirm = { onAction(KumoSettingsAction.SetObservatoryLeastPingInterval(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = loadIntervalTitle,
            value = state.observatoryLeastLoadInterval,
            placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL,
            testTag = "kumo_adv_obs_load_interval_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = loadIntervalTitle,
                        initialValue = state.observatoryLeastLoadInterval,
                        placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL,
                        onConfirm = { onAction(KumoSettingsAction.SetObservatoryLeastLoadInterval(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = loadMethodTitle,
            value = resolveListEntryLabel(
                state.observatoryLeastLoadMethod,
                loadMethodEntries,
                loadMethodEntries
            ),
            testTag = "kumo_adv_obs_load_method_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = loadMethodTitle,
                        entries = loadMethodEntries,
                        values = loadMethodEntries,
                        selectedValue = state.observatoryLeastLoadMethod,
                        onSelect = { onAction(KumoSettingsAction.SetObservatoryLeastLoadMethod(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = loadSamplingTitle,
            value = state.observatoryLeastLoadSampling,
            placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING,
            testTag = "kumo_adv_obs_load_sampling_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = loadSamplingTitle,
                        initialValue = state.observatoryLeastLoadSampling,
                        placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetObservatoryLeastLoadSampling(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = loadTimeoutTitle,
            value = state.observatoryLeastLoadTimeout,
            placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT,
            testTag = "kumo_adv_obs_load_timeout_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = loadTimeoutTitle,
                        initialValue = state.observatoryLeastLoadTimeout,
                        placeholder = AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT,
                        onConfirm = { onAction(KumoSettingsAction.SetObservatoryLeastLoadTimeout(it)) }
                    )
                )
            }
        )
    }
}

@Composable
internal fun RunModeAndRootSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val modeTitle = stringResource(R.string.title_mode)
    val modeEntries = stringArrayResource(R.array.mode_entries).toList()
    val modeValues = stringArrayResource(R.array.mode_value).toList()

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_mode_settings),
        icon = Icons.Default.AdminPanelSettings,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_mode_header"
    ) {
        KumoSettingValueRow(
            title = modeTitle,
            value = resolveListEntryLabel(state.mode, modeEntries, modeValues),
            testTag = "kumo_adv_mode_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = modeTitle,
                        entries = modeEntries,
                        values = modeValues,
                        selectedValue = state.mode,
                        onSelect = { onAction(KumoSettingsAction.SetMode(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingActionRow(
            title = stringResource(R.string.title_mode_help),
            testTag = "kumo_adv_mode_help_row",
            onClick = { onAction(KumoSettingsAction.OpenModeHelp) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_root_mode_enabled),
            subtitle = stringResource(R.string.summary_root_mode_enabled),
            checked = state.rootModeEnabled,
            testTag = "kumo_adv_root_mode_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetRootModeEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_root_lan_sharing),
            subtitle = stringResource(R.string.summary_root_lan_sharing),
            checked = state.rootLanSharing,
            testTag = "kumo_adv_root_lan_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetRootLanSharing(it)) }
        )
    }
}
