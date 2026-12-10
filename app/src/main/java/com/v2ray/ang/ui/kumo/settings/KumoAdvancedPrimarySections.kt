package com.v2ray.ang.ui.kumo.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.v2ray.ang.R

@Composable
internal fun RoutingAndDiagnosticsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit
) {
    KumoCollapsibleSectionCard(
        title = stringResource(R.string.kumo_settings_section_routing_tools),
        icon = Icons.Default.Route,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_routing_header"
    ) {
        KumoSettingActionRow(
            title = stringResource(R.string.routing_settings_title),
            testTag = "kumo_adv_routing_row",
            onClick = { onAction(KumoSettingsAction.OpenRoutingSettings) }
        )

        KumoSettingsDivider()

        KumoSettingActionRow(
            title = stringResource(R.string.title_user_asset_setting),
            testTag = "kumo_adv_user_assets_row",
            onClick = { onAction(KumoSettingsAction.OpenUserAssets) }
        )

        if (state.systemVpnSettingsAvailable) {
            KumoSettingsDivider()
            KumoSettingActionRow(
                title = stringResource(R.string.title_system_vpn_settings),
                subtitle = stringResource(R.string.summary_system_vpn_settings),
                testTag = "kumo_adv_system_vpn_row",
                onClick = { onAction(KumoSettingsAction.OpenSystemVpnSettings) }
            )
        }

        KumoSettingsDivider()

        KumoSettingActionRow(
            title = stringResource(R.string.title_configuration_backup_restore),
            testTag = "kumo_adv_backup_row",
            onClick = { onAction(KumoSettingsAction.OpenBackup) }
        )

        KumoSettingsDivider()

        KumoSettingActionRow(
            title = stringResource(R.string.title_logcat),
            testTag = "kumo_adv_logcat_row",
            onClick = { onAction(KumoSettingsAction.OpenLogcat) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_confirm_remove),
            subtitle = stringResource(R.string.summary_pref_confirm_remove),
            checked = state.confirmRemove,
            testTag = "kumo_adv_confirm_remove_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetConfirmRemove(it)) }
        )
    }
}

@Composable
internal fun FragmentSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val packetsEntries = stringArrayResource(R.array.fragment_packets).toList()
    val packetsTitle = stringResource(R.string.title_pref_fragment_packets)
    val lengthTitle = stringResource(R.string.title_pref_fragment_length)
    val intervalTitle = stringResource(R.string.title_pref_fragment_interval)
    val maxSplitTitle = stringResource(R.string.title_pref_fragment_maxsplit)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_fragment_settings),
        icon = Icons.Default.Tune,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_fragment_header"
    ) {
        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_fragment_enabled),
            checked = state.fragmentEnabled,
            testTag = "kumo_adv_fragment_enabled_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetFragmentEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = packetsTitle,
            value = resolveListEntryLabel(state.fragmentPackets, packetsEntries, packetsEntries),
            testTag = "kumo_adv_fragment_packets_row",
            enabled = state.fragmentEnabled,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = packetsTitle,
                        entries = packetsEntries,
                        values = packetsEntries,
                        selectedValue = state.fragmentPackets,
                        onSelect = { onAction(KumoSettingsAction.SetFragmentPackets(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = lengthTitle,
            value = state.fragmentLength,
            testTag = "kumo_adv_fragment_length_row",
            enabled = state.fragmentEnabled,
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = lengthTitle,
                        initialValue = state.fragmentLength,
                        placeholder = KumoSettingsUiState.DEFAULT_FRAGMENT_LENGTH,
                        onConfirm = { onAction(KumoSettingsAction.SetFragmentLength(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = intervalTitle,
            value = state.fragmentInterval,
            testTag = "kumo_adv_fragment_interval_row",
            enabled = state.fragmentEnabled,
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = intervalTitle,
                        initialValue = state.fragmentInterval,
                        placeholder = KumoSettingsUiState.DEFAULT_FRAGMENT_INTERVAL,
                        onConfirm = { onAction(KumoSettingsAction.SetFragmentInterval(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = maxSplitTitle,
            value = state.fragmentMaxSplit,
            testTag = "kumo_adv_fragment_maxsplit_row",
            enabled = state.fragmentEnabled,
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = maxSplitTitle,
                        initialValue = state.fragmentMaxSplit,
                        placeholder = KumoSettingsUiState.DEFAULT_FRAGMENT_MAX_SPLIT,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetFragmentMaxSplit(it)) }
                    )
                )
            }
        )
    }
}

@Composable
internal fun VpnTunnelSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val defaultPlaceholder = stringResource(R.string.kumo_settings_value_default)
    val vpnDnsTitle = stringResource(R.string.title_pref_vpn_dns)
    val bypassLanTitle = stringResource(R.string.title_pref_vpn_bypass_lan)
    val bypassLanEntries = stringArrayResource(R.array.vpn_bypass_lan).toList()
    val bypassLanValues = stringArrayResource(R.array.vpn_bypass_lan_value).toList()
    val vpnInterfaceTitle = stringResource(R.string.title_pref_vpn_interface_address)
    val vpnInterfaceEntries = stringArrayResource(R.array.vpn_interface_address).toList()
    val vpnInterfaceValues = stringArrayResource(R.array.vpn_interface_address_value).toList()
    val vpnMtuTitle = stringResource(R.string.title_pref_vpn_mtu)
    val hevLogLevelTitle = stringResource(R.string.title_pref_hev_tunnel_loglevel)
    val hevLogLevelEntries = stringArrayResource(R.array.hev_tunnel_loglevel).toList()
    val hevTimeoutTitle = stringResource(R.string.title_pref_hev_tunnel_rw_timeout)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_vpn_settings),
        icon = Icons.Default.VpnKey,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_vpn_header"
    ) {
        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_ipv6_enabled),
            subtitle = stringResource(R.string.summary_pref_ipv6_enabled),
            checked = state.ipv6Enabled,
            testTag = "kumo_adv_ipv6_enabled_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetIpv6Enabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_prefer_ipv6),
            subtitle = stringResource(R.string.summary_pref_prefer_ipv6),
            checked = state.preferIpv6,
            testTag = "kumo_adv_prefer_ipv6_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetPreferIpv6(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_local_dns_enabled),
            subtitle = stringResource(R.string.summary_pref_local_dns_enabled),
            checked = state.localDnsEnabled,
            enabled = state.isVpnMode,
            testTag = "kumo_adv_local_dns_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetLocalDnsEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_fake_dns_enabled),
            subtitle = stringResource(R.string.summary_pref_fake_dns_enabled),
            checked = state.fakeDnsEnabled,
            enabled = state.isFakeDnsEnabled,
            testTag = "kumo_adv_fake_dns_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetFakeDnsEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = vpnDnsTitle,
            value = state.vpnDns,
            placeholder = defaultPlaceholder,
            enabled = state.isVpnDnsEditable,
            testTag = "kumo_adv_vpn_dns_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = vpnDnsTitle,
                        initialValue = state.vpnDns,
                        placeholder = defaultPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetVpnDns(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_append_http_proxy),
            subtitle = stringResource(R.string.summary_pref_append_http_proxy),
            checked = state.appendHttpProxy,
            enabled = state.isEffectiveLocalProxy,
            testTag = "kumo_adv_append_http_proxy_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetAppendHttpProxy(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = bypassLanTitle,
            value = resolveListEntryLabel(state.vpnBypassLan, bypassLanEntries, bypassLanValues),
            enabled = state.isVpnMode,
            testTag = "kumo_adv_bypass_lan_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = bypassLanTitle,
                        entries = bypassLanEntries,
                        values = bypassLanValues,
                        selectedValue = state.vpnBypassLan,
                        onSelect = { onAction(KumoSettingsAction.SetVpnBypassLan(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = vpnInterfaceTitle,
            value = resolveListEntryLabel(
                state.vpnInterfaceAddressIndex,
                vpnInterfaceEntries,
                vpnInterfaceValues
            ),
            enabled = state.isVpnMode,
            testTag = "kumo_adv_vpn_interface_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = vpnInterfaceTitle,
                        entries = vpnInterfaceEntries,
                        values = vpnInterfaceValues,
                        selectedValue = state.vpnInterfaceAddressIndex,
                        onSelect = { onAction(KumoSettingsAction.SetVpnInterfaceAddressIndex(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = vpnMtuTitle,
            value = state.vpnMtu,
            placeholder = defaultPlaceholder,
            enabled = state.isVpnMode,
            testTag = "kumo_adv_vpn_mtu_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = vpnMtuTitle,
                        initialValue = state.vpnMtu,
                        placeholder = defaultPlaceholder,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetVpnMtu(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_use_hev_tunnel),
            subtitle = stringResource(R.string.summary_pref_use_hev_tunnel),
            checked = state.useHevTunnel,
            enabled = state.isVpnMode,
            testTag = "kumo_adv_use_hev_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetUseHevTunnel(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = hevLogLevelTitle,
            value = resolveListEntryLabel(state.hevTunnelLogLevel, hevLogLevelEntries, hevLogLevelEntries),
            enabled = state.isHevTunnelActive,
            testTag = "kumo_adv_hev_loglevel_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = hevLogLevelTitle,
                        entries = hevLogLevelEntries,
                        values = hevLogLevelEntries,
                        selectedValue = state.hevTunnelLogLevel,
                        onSelect = { onAction(KumoSettingsAction.SetHevTunnelLogLevel(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = hevTimeoutTitle,
            value = state.hevTunnelRwTimeout,
            placeholder = defaultPlaceholder,
            enabled = state.isHevTunnelActive,
            testTag = "kumo_adv_hev_timeout_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = hevTimeoutTitle,
                        initialValue = state.hevTunnelRwTimeout,
                        placeholder = defaultPlaceholder,
                        isNumber = true,
                        onConfirm = { onAction(KumoSettingsAction.SetHevTunnelRwTimeout(it)) }
                    )
                )
            }
        )
    }
}

@Composable
internal fun CoreAndDnsSettingsSection(
    state: KumoSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAction: (KumoSettingsAction) -> Unit,
    onOpenDialog: (AdvancedSettingDialog) -> Unit
) {
    val defaultPlaceholder = stringResource(R.string.kumo_settings_value_default)
    val notSetPlaceholder = stringResource(R.string.kumo_settings_value_not_set)
    val remoteDnsTitle = stringResource(R.string.title_pref_remote_dns)
    val domesticDnsTitle = stringResource(R.string.title_pref_domestic_dns)
    val dnsHostsTitle = stringResource(R.string.title_pref_dns_hosts)
    val coreLogLevelTitle = stringResource(R.string.title_core_loglevel)
    val coreLogLevelEntries = stringArrayResource(R.array.core_loglevel).toList()
    val outboundResolveTitle = stringResource(R.string.title_outbound_domain_resolve_method)
    val outboundResolveEntries = stringArrayResource(R.array.outbound_domain_resolve_method).toList()
    val outboundResolveValues = stringArrayResource(R.array.outbound_domain_resolve_method_value).toList()
    val hysteriaHoppingTitle = stringResource(R.string.title_pref_hysteria_port_hopping_interval)

    KumoCollapsibleSectionCard(
        title = stringResource(R.string.title_core_settings),
        icon = Icons.Default.Dns,
        expanded = expanded,
        onToggleExpand = onToggleExpand,
        headerTestTag = "kumo_adv_section_core_header"
    ) {
        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_sniffing_enabled),
            subtitle = stringResource(R.string.summary_pref_sniffing_enabled),
            checked = state.sniffingEnabled,
            testTag = "kumo_adv_sniffing_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetSniffingEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_route_only_enabled),
            subtitle = stringResource(R.string.summary_pref_route_only_enabled),
            checked = state.routeOnlyEnabled,
            testTag = "kumo_adv_route_only_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetRouteOnlyEnabled(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = remoteDnsTitle,
            value = state.remoteDns,
            placeholder = defaultPlaceholder,
            testTag = "kumo_adv_remote_dns_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = remoteDnsTitle,
                        initialValue = state.remoteDns,
                        placeholder = defaultPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetRemoteDns(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = domesticDnsTitle,
            value = state.domesticDns,
            placeholder = defaultPlaceholder,
            testTag = "kumo_adv_domestic_dns_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = domesticDnsTitle,
                        initialValue = state.domesticDns,
                        placeholder = defaultPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetDomesticDns(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_dns_parallel_query),
            subtitle = stringResource(R.string.summary_dns_parallel_query),
            checked = state.dnsParallelQuery,
            testTag = "kumo_adv_dns_parallel_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetDnsParallelQuery(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_dns_serve_stale),
            subtitle = stringResource(R.string.summary_dns_serve_stale),
            checked = state.dnsServeStale,
            testTag = "kumo_adv_dns_stale_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetDnsServeStale(it)) }
        )

        KumoSettingsDivider()

        KumoSettingSwitchRow(
            title = stringResource(R.string.title_pref_dns_validate_region),
            subtitle = stringResource(R.string.summary_pref_dns_validate_region),
            checked = state.dnsValidateRegion,
            testTag = "kumo_adv_dns_region_row",
            onCheckedChange = { onAction(KumoSettingsAction.SetDnsValidateRegion(it)) }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = dnsHostsTitle,
            value = state.dnsHosts,
            placeholder = notSetPlaceholder,
            testTag = "kumo_adv_dns_hosts_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = dnsHostsTitle,
                        initialValue = state.dnsHosts,
                        placeholder = notSetPlaceholder,
                        onConfirm = { onAction(KumoSettingsAction.SetDnsHosts(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = coreLogLevelTitle,
            value = resolveListEntryLabel(state.coreLogLevel, coreLogLevelEntries, coreLogLevelEntries),
            testTag = "kumo_adv_core_loglevel_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = coreLogLevelTitle,
                        entries = coreLogLevelEntries,
                        values = coreLogLevelEntries,
                        selectedValue = state.coreLogLevel,
                        onSelect = { onAction(KumoSettingsAction.SetCoreLogLevel(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = outboundResolveTitle,
            value = resolveListEntryLabel(
                state.outboundDomainResolveMethod,
                outboundResolveEntries,
                outboundResolveValues
            ),
            testTag = "kumo_adv_outbound_resolve_row",
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.Picker(
                        title = outboundResolveTitle,
                        entries = outboundResolveEntries,
                        values = outboundResolveValues,
                        selectedValue = state.outboundDomainResolveMethod,
                        onSelect = { onAction(KumoSettingsAction.SetOutboundDomainResolveMethod(it)) }
                    )
                )
            }
        )

        KumoSettingsDivider()

        KumoSettingValueRow(
            title = hysteriaHoppingTitle,
            value = state.hysteriaPortHoppingInterval,
            placeholder = KumoSettingsUiState.DEFAULT_HYSTERIA_PORT_HOPPING_INTERVAL,
            testTag = "kumo_adv_hysteria_hopping_row",
            isTabular = true,
            onClick = {
                onOpenDialog(
                    AdvancedSettingDialog.TextInput(
                        title = hysteriaHoppingTitle,
                        initialValue = state.hysteriaPortHoppingInterval,
                        placeholder = KumoSettingsUiState.DEFAULT_HYSTERIA_PORT_HOPPING_INTERVAL,
                        onConfirm = { onAction(KumoSettingsAction.SetHysteriaPortHoppingInterval(it)) }
                    )
                )
            }
        )
    }
}
