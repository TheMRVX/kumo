package com.v2ray.ang.ui.kumo.settings

import androidx.annotation.StringRes
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.Language

/**
 * Immutable UI state backing both KumoSettingsActivity and KumoAdvancedSettingsActivity.
 *
 * All persisted values and derived enablement rules live here so composables remain purely
 * presentational (per ui/AGENTS.md) and AI Studio can bind any row directly without duplicating
 * business or dependency logic.
 */
data class KumoSettingsUiState(
    // Loading & environment availability
    val isLoading: Boolean = false,
    val systemVpnSettingsAvailable: Boolean = false,

    // General / Primary KUMO Settings
    val bypassIran: Boolean = true,
    val autoConnectOnBoot: Boolean = false,
    val allowHttpSubscriptions: Boolean = false,
    val languageCode: String = Language.ENGLISH.code,
    val speedEnabled: Boolean = false,
    val confirmRemove: Boolean = false,

    // VPN & Tunnel Settings
    val ipv6Enabled: Boolean = false,
    val preferIpv6: Boolean = false,
    val localDnsEnabled: Boolean = false,
    val fakeDnsEnabled: Boolean = false,
    val vpnDns: String = "",
    val appendHttpProxy: Boolean = false,
    val vpnBypassLan: String = AppConfig.DEFAULT_VPN_BYPASS_LAN,
    val vpnInterfaceAddressIndex: String = "0",
    val vpnMtu: String = "",
    val useHevTunnel: Boolean = true,
    val hevTunnelLogLevel: String = AppConfig.DEFAULT_HEV_TUNNEL_LOGLEVEL,
    val hevTunnelRwTimeout: String = "",

    // Core, Sniffing & DNS Settings
    val sniffingEnabled: Boolean = true,
    val routeOnlyEnabled: Boolean = false,
    val enableLocalProxy: Boolean = true,
    val proxySharingEnabled: Boolean = false,
    val dynamicSocksPort: Boolean = false,
    val socksPort: String = "",
    val socksUsername: String = "",
    val socksPassword: String = "",
    val socksEnableUdp: Boolean = AppConfig.DEFAULT_SOCKS_ENABLE_UDP,
    val remoteDns: String = "",
    val domesticDns: String = "",
    val dnsParallelQuery: Boolean = false,
    val dnsServeStale: Boolean = false,
    val dnsValidateRegion: Boolean = false,
    val dnsHosts: String = "",
    val coreLogLevel: String = "warning",
    val outboundDomainResolveMethod: String = AppConfig.DEFAULT_OUTBOUND_DOMAIN_RESOLVE_METHOD,
    val hysteriaPortHoppingInterval: String = DEFAULT_HYSTERIA_PORT_HOPPING_INTERVAL,

    // Mux Settings
    val muxEnabled: Boolean = false,
    val muxConcurrency: String = DEFAULT_MUX_CONCURRENCY,
    val muxXudpConcurrency: String = AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY,
    val muxXudpQuic: String = DEFAULT_MUX_XUDP_QUIC,

    // Fragment (DPI Bypass) Settings
    val fragmentEnabled: Boolean = false,
    val fragmentPackets: String = DEFAULT_FRAGMENT_PACKETS,
    val fragmentLength: String = DEFAULT_FRAGMENT_LENGTH,
    val fragmentInterval: String = DEFAULT_FRAGMENT_INTERVAL,
    val fragmentMaxSplit: String = DEFAULT_FRAGMENT_MAX_SPLIT,

    // Observatory / Load Balancer Settings
    val observatoryLeastPingInterval: String = AppConfig.OBSERVATORY_LEAST_PING_INTERVAL,
    val observatoryLeastLoadInterval: String = AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL,
    val observatoryLeastLoadMethod: String = AppConfig.OBSERVATORY_LEAST_LOAD_METHOD,
    val observatoryLeastLoadSampling: String = AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING,
    val observatoryLeastLoadTimeout: String = AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT,

    // Connection Testing & Diagnostics
    val delayTestUrl: String = "",
    val realPingConcurrency: String = DEFAULT_REAL_PING_CONCURRENCY,
    val ipApiUrl: String = "",
    val autoRemoveInvalidAfterTest: Boolean = false,
    val autoSortAfterTest: Boolean = false,

    // Run Mode & Root Settings
    val mode: String = AppConfig.VPN,
    val rootModeEnabled: Boolean = false,
    val rootLanSharing: Boolean = false,
) {
    val isVpnMode: Boolean
        get() = mode == AppConfig.VPN

    val isHevTunnelActive: Boolean
        get() = isVpnMode && useHevTunnel

    val isLocalProxyForced: Boolean
        get() = isHevTunnelActive

    val isEffectiveLocalProxy: Boolean
        get() = enableLocalProxy || isLocalProxyForced

    val isFakeDnsEnabled: Boolean
        get() = isVpnMode && localDnsEnabled

    val isVpnDnsEditable: Boolean
        get() = isVpnMode && !localDnsEnabled

    val isSocksPortEditable: Boolean
        get() = isEffectiveLocalProxy && !dynamicSocksPort

    val isMuxXudpQuicEnabled: Boolean
        get() = muxEnabled && (muxXudpConcurrency.toIntOrNull()
            ?: AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY.toInt()) >= 0

    companion object {
        const val KUMO_BYPASS_IRAN_PREF = "kumo_bypass_iran_pref"
        const val DEFAULT_HYSTERIA_PORT_HOPPING_INTERVAL = "30"
        const val DEFAULT_MUX_CONCURRENCY = "8"
        const val DEFAULT_MUX_XUDP_QUIC = "reject"
        const val DEFAULT_FRAGMENT_PACKETS = "tlshello"
        const val DEFAULT_FRAGMENT_LENGTH = "50-100"
        const val DEFAULT_FRAGMENT_INTERVAL = "10-20"
        const val DEFAULT_FRAGMENT_MAX_SPLIT = "10"
        const val DEFAULT_REAL_PING_CONCURRENCY = "16"
    }
}

/**
 * Every user interaction supported by KUMO's Settings & Advanced Settings screens.
 */
sealed interface KumoSettingsAction {
    // Lifecycle
    data object Refresh : KumoSettingsAction

    // General / Primary
    data class SetBypassIran(val enabled: Boolean) : KumoSettingsAction
    data class SetAutoConnectOnBoot(val enabled: Boolean) : KumoSettingsAction
    data class SetAllowHttpSubscriptions(val enabled: Boolean) : KumoSettingsAction
    data class SetLanguage(val languageCode: String) : KumoSettingsAction
    data class SetSpeedEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetConfirmRemove(val enabled: Boolean) : KumoSettingsAction

    // VPN & Tunnel
    data class SetIpv6Enabled(val enabled: Boolean) : KumoSettingsAction
    data class SetPreferIpv6(val enabled: Boolean) : KumoSettingsAction
    data class SetLocalDnsEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetFakeDnsEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetVpnDns(val value: String) : KumoSettingsAction
    data class SetAppendHttpProxy(val enabled: Boolean) : KumoSettingsAction
    data class SetVpnBypassLan(val value: String) : KumoSettingsAction
    data class SetVpnInterfaceAddressIndex(val value: String) : KumoSettingsAction
    data class SetVpnMtu(val value: String) : KumoSettingsAction
    data class SetUseHevTunnel(val enabled: Boolean) : KumoSettingsAction
    data class SetHevTunnelLogLevel(val value: String) : KumoSettingsAction
    data class SetHevTunnelRwTimeout(val value: String) : KumoSettingsAction

    // Core, Local Proxy & DNS
    data class SetSniffingEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetRouteOnlyEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetEnableLocalProxy(val enabled: Boolean) : KumoSettingsAction
    data class SetProxySharingEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetDynamicSocksPort(val enabled: Boolean) : KumoSettingsAction
    data class SetSocksPort(val value: String) : KumoSettingsAction
    data class SetSocksUsername(val value: String) : KumoSettingsAction
    data class SetSocksPassword(val value: String) : KumoSettingsAction
    data class SetSocksEnableUdp(val enabled: Boolean) : KumoSettingsAction
    data class SetRemoteDns(val value: String) : KumoSettingsAction
    data class SetDomesticDns(val value: String) : KumoSettingsAction
    data class SetDnsParallelQuery(val enabled: Boolean) : KumoSettingsAction
    data class SetDnsServeStale(val enabled: Boolean) : KumoSettingsAction
    data class SetDnsValidateRegion(val enabled: Boolean) : KumoSettingsAction
    data class SetDnsHosts(val value: String) : KumoSettingsAction
    data class SetCoreLogLevel(val value: String) : KumoSettingsAction
    data class SetOutboundDomainResolveMethod(val value: String) : KumoSettingsAction
    data class SetHysteriaPortHoppingInterval(val value: String) : KumoSettingsAction

    // Mux
    data class SetMuxEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetMuxConcurrency(val value: String) : KumoSettingsAction
    data class SetMuxXudpConcurrency(val value: String) : KumoSettingsAction
    data class SetMuxXudpQuic(val value: String) : KumoSettingsAction

    // Fragment
    data class SetFragmentEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetFragmentPackets(val value: String) : KumoSettingsAction
    data class SetFragmentLength(val value: String) : KumoSettingsAction
    data class SetFragmentInterval(val value: String) : KumoSettingsAction
    data class SetFragmentMaxSplit(val value: String) : KumoSettingsAction

    // Observatory
    data class SetObservatoryLeastPingInterval(val value: String) : KumoSettingsAction
    data class SetObservatoryLeastLoadInterval(val value: String) : KumoSettingsAction
    data class SetObservatoryLeastLoadMethod(val value: String) : KumoSettingsAction
    data class SetObservatoryLeastLoadSampling(val value: String) : KumoSettingsAction
    data class SetObservatoryLeastLoadTimeout(val value: String) : KumoSettingsAction

    // Connection Testing
    data class SetDelayTestUrl(val value: String) : KumoSettingsAction
    data class SetRealPingConcurrency(val value: String) : KumoSettingsAction
    data class SetIpApiUrl(val value: String) : KumoSettingsAction
    data class SetAutoRemoveInvalidAfterTest(val enabled: Boolean) : KumoSettingsAction
    data class SetAutoSortAfterTest(val enabled: Boolean) : KumoSettingsAction

    // Mode & Root
    data class SetMode(val value: String) : KumoSettingsAction
    data class SetRootModeEnabled(val enabled: Boolean) : KumoSettingsAction
    data class SetRootLanSharing(val enabled: Boolean) : KumoSettingsAction

    // Navigation & External Actions
    data object OpenPerAppProxy : KumoSettingsAction
    data object OpenRoutingSettings : KumoSettingsAction
    data object OpenUserAssets : KumoSettingsAction
    data object OpenBackup : KumoSettingsAction
    data object OpenLogcat : KumoSettingsAction
    data object OpenSystemVpnSettings : KumoSettingsAction
    data object OpenModeHelp : KumoSettingsAction
    data object OpenCheckUpdate : KumoSettingsAction
    data object OpenAbout : KumoSettingsAction
    data object OpenAdvancedSettings : KumoSettingsAction
}

/**
 * One-shot effects emitted by [KumoSettingsViewModel] for navigation and localized error feedback.
 */
sealed interface KumoSettingsEffect {
    data class ShowError(@StringRes val messageRes: Int) : KumoSettingsEffect
    data object OpenPerAppProxy : KumoSettingsEffect
    data object OpenRoutingSettings : KumoSettingsEffect
    data object OpenUserAssets : KumoSettingsEffect
    data object OpenBackup : KumoSettingsEffect
    data object OpenLogcat : KumoSettingsEffect
    data object OpenSystemVpnSettings : KumoSettingsEffect
    data class OpenModeHelp(val url: String) : KumoSettingsEffect
    data object OpenCheckUpdate : KumoSettingsEffect
    data object OpenAbout : KumoSettingsEffect
    data object OpenAdvancedSettings : KumoSettingsEffect
}
