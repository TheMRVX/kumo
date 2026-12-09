package com.v2ray.ang.ui.kumo.settings

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared ViewModel for KUMO's Settings & Advanced Settings screens.
 *
 * Delegates all persistence, validation, and async work to [KumoSettingsController] so the
 * core state machine can be exercised directly in fast JVM unit tests without Android Robolectric.
 */
class KumoSettingsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val controller = KumoSettingsController(
        store = MmkvKumoSettingsStore(application),
        scope = viewModelScope,
        ioDispatcher = Dispatchers.IO
    )

    val uiState: StateFlow<KumoSettingsUiState> = controller.uiState
    val effects: SharedFlow<KumoSettingsEffect> = controller.effects

    fun onAction(action: KumoSettingsAction) {
        controller.onAction(action)
    }
}

/**
 * Pure, testable controller owning durable settings state, cross-setting invariants, and validation.
 */
class KumoSettingsController(
    private val store: KumoSettingsStore,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<KumoSettingsUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<KumoSettingsEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<KumoSettingsEffect> = _effects.asSharedFlow()

    init {
        refreshSystemAvailability()
    }

    fun onAction(action: KumoSettingsAction) {
        when (action) {
            KumoSettingsAction.Refresh -> {
                _uiState.value = loadInitialState().copy(
                    systemVpnSettingsAvailable = _uiState.value.systemVpnSettingsAvailable
                )
                refreshSystemAvailability()
            }

            // General / Primary
            is KumoSettingsAction.SetBypassIran -> handleBypassIran(action.enabled)
            is KumoSettingsAction.SetAutoConnectOnBoot -> updateBool(
                AppConfig.PREF_IS_BOOTED, action.enabled
            ) { copy(autoConnectOnBoot = it) }

            is KumoSettingsAction.SetAllowHttpSubscriptions -> updateBool(
                AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, action.enabled
            ) { copy(allowHttpSubscriptions = it) }

            is KumoSettingsAction.SetLanguage -> handleLanguageChange(action.languageCode)
            is KumoSettingsAction.SetSpeedEnabled -> updateBool(
                AppConfig.PREF_SPEED_ENABLED, action.enabled
            ) { copy(speedEnabled = it) }

            is KumoSettingsAction.SetConfirmRemove -> updateBool(
                AppConfig.PREF_CONFIRM_REMOVE, action.enabled
            ) { copy(confirmRemove = it) }

            // VPN & Tunnel
            is KumoSettingsAction.SetIpv6Enabled -> updateBool(
                AppConfig.PREF_IPV6_ENABLED, action.enabled
            ) { copy(ipv6Enabled = it) }

            is KumoSettingsAction.SetPreferIpv6 -> updateBool(
                AppConfig.PREF_PREFER_IPV6, action.enabled
            ) { copy(preferIpv6 = it) }

            is KumoSettingsAction.SetLocalDnsEnabled -> updateBool(
                AppConfig.PREF_LOCAL_DNS_ENABLED, action.enabled
            ) { copy(localDnsEnabled = it) }

            is KumoSettingsAction.SetFakeDnsEnabled -> updateBool(
                AppConfig.PREF_FAKE_DNS_ENABLED, action.enabled
            ) { copy(fakeDnsEnabled = it) }

            is KumoSettingsAction.SetVpnDns -> updateString(
                AppConfig.PREF_VPN_DNS, action.value.trim()
            ) { copy(vpnDns = it) }

            is KumoSettingsAction.SetAppendHttpProxy -> updateBool(
                AppConfig.PREF_APPEND_HTTP_PROXY, action.enabled
            ) { copy(appendHttpProxy = it) }

            is KumoSettingsAction.SetVpnBypassLan -> updateString(
                AppConfig.PREF_VPN_BYPASS_LAN, action.value
            ) { copy(vpnBypassLan = it) }

            is KumoSettingsAction.SetVpnInterfaceAddressIndex -> updateString(
                AppConfig.PREF_VPN_INTERFACE_ADDRESS_CONFIG_INDEX, action.value
            ) { copy(vpnInterfaceAddressIndex = it) }

            is KumoSettingsAction.SetVpnMtu -> validateOptionalIntRange(
                raw = action.value,
                min = 1280,
                max = 65535,
                errorRes = R.string.kumo_settings_invalid_mtu
            )?.let { valid ->
                updateString(AppConfig.PREF_VPN_MTU, valid) { copy(vpnMtu = it) }
            }

            is KumoSettingsAction.SetUseHevTunnel -> handleUseHevTunnel(action.enabled)
            is KumoSettingsAction.SetHevTunnelLogLevel -> updateString(
                AppConfig.PREF_HEV_TUNNEL_LOGLEVEL, action.value
            ) { copy(hevTunnelLogLevel = it) }

            is KumoSettingsAction.SetHevTunnelRwTimeout -> validateOptionalPositiveInt(
                raw = action.value,
                errorRes = R.string.kumo_settings_invalid_number
            )?.let { valid ->
                updateString(AppConfig.PREF_HEV_TUNNEL_RW_TIMEOUT, valid) {
                    copy(hevTunnelRwTimeout = it)
                }
            }

            // Core, Local Proxy & DNS
            is KumoSettingsAction.SetSniffingEnabled -> updateBool(
                AppConfig.PREF_SNIFFING_ENABLED, action.enabled
            ) { copy(sniffingEnabled = it) }

            is KumoSettingsAction.SetRouteOnlyEnabled -> updateBool(
                AppConfig.PREF_ROUTE_ONLY_ENABLED, action.enabled
            ) { copy(routeOnlyEnabled = it) }

            is KumoSettingsAction.SetEnableLocalProxy -> handleEnableLocalProxy(action.enabled)
            is KumoSettingsAction.SetProxySharingEnabled -> updateBool(
                AppConfig.PREF_PROXY_SHARING, action.enabled
            ) { copy(proxySharingEnabled = it) }

            is KumoSettingsAction.SetDynamicSocksPort -> updateBool(
                AppConfig.PREF_DYNAMIC_SOCKS_PORT, action.enabled
            ) { copy(dynamicSocksPort = it) }

            is KumoSettingsAction.SetSocksPort -> validateOptionalIntRange(
                raw = action.value,
                min = 1,
                max = 65535,
                errorRes = R.string.kumo_settings_invalid_port
            )?.let { valid ->
                updateString(AppConfig.PREF_SOCKS_PORT, valid) { copy(socksPort = it) }
            }

            is KumoSettingsAction.SetSocksUsername -> updateString(
                AppConfig.PREF_SOCKS_USERNAME, action.value.trim()
            ) { copy(socksUsername = it) }

            is KumoSettingsAction.SetSocksPassword -> updateString(
                AppConfig.PREF_SOCKS_PASSWORD, action.value
            ) { copy(socksPassword = it) }

            is KumoSettingsAction.SetSocksEnableUdp -> updateBool(
                AppConfig.PREF_SOCKS_ENABLE_UDP, action.enabled
            ) { copy(socksEnableUdp = it) }

            is KumoSettingsAction.SetRemoteDns -> updateString(
                AppConfig.PREF_REMOTE_DNS, action.value.trim()
            ) { copy(remoteDns = it) }

            is KumoSettingsAction.SetDomesticDns -> updateString(
                AppConfig.PREF_DOMESTIC_DNS, action.value.trim()
            ) { copy(domesticDns = it) }

            is KumoSettingsAction.SetDnsParallelQuery -> updateBool(
                AppConfig.PREF_DNS_PARALLEL_QUERY, action.enabled
            ) { copy(dnsParallelQuery = it) }

            is KumoSettingsAction.SetDnsServeStale -> updateBool(
                AppConfig.PREF_DNS_SERVE_STALE, action.enabled
            ) { copy(dnsServeStale = it) }

            is KumoSettingsAction.SetDnsValidateRegion -> updateBool(
                AppConfig.PREF_DNS_VALIDATE_REGION, action.enabled
            ) { copy(dnsValidateRegion = it) }

            is KumoSettingsAction.SetDnsHosts -> updateString(
                AppConfig.PREF_DNS_HOSTS, action.value.trim()
            ) { copy(dnsHosts = it) }

            is KumoSettingsAction.SetCoreLogLevel -> updateString(
                AppConfig.PREF_LOGLEVEL, action.value
            ) { copy(coreLogLevel = it) }

            is KumoSettingsAction.SetOutboundDomainResolveMethod -> updateString(
                AppConfig.PREF_OUTBOUND_DOMAIN_RESOLVE_METHOD, action.value
            ) { copy(outboundDomainResolveMethod = it) }

            is KumoSettingsAction.SetHysteriaPortHoppingInterval -> validateOptionalPositiveOrRange(
                raw = action.value,
                errorRes = R.string.kumo_settings_invalid_range
            )?.let { valid ->
                updateString(AppConfig.PREF_HYSTERIA_PORT_HOPPING_INTERVAL, valid) {
                    copy(hysteriaPortHoppingInterval = it)
                }
            }

            // Mux
            is KumoSettingsAction.SetMuxEnabled -> updateBool(
                AppConfig.PREF_MUX_ENABLED, action.enabled
            ) { copy(muxEnabled = it) }

            is KumoSettingsAction.SetMuxConcurrency -> validateRequiredInt(
                raw = action.value,
                predicate = { it == -1 || it in 1..1024 },
                errorRes = R.string.kumo_settings_invalid_number
            )?.let { valid ->
                updateString(AppConfig.PREF_MUX_CONCURRENCY, valid) { copy(muxConcurrency = it) }
            }

            is KumoSettingsAction.SetMuxXudpConcurrency -> validateRequiredInt(
                raw = action.value,
                predicate = { it in -1..1024 },
                errorRes = R.string.kumo_settings_invalid_number
            )?.let { valid ->
                updateString(AppConfig.PREF_MUX_XUDP_CONCURRENCY, valid) {
                    copy(muxXudpConcurrency = it)
                }
            }

            is KumoSettingsAction.SetMuxXudpQuic -> updateString(
                AppConfig.PREF_MUX_XUDP_QUIC, action.value
            ) { copy(muxXudpQuic = it) }

            // Fragment
            is KumoSettingsAction.SetFragmentEnabled -> updateBool(
                AppConfig.PREF_FRAGMENT_ENABLED, action.enabled
            ) { copy(fragmentEnabled = it) }

            is KumoSettingsAction.SetFragmentPackets -> updateString(
                AppConfig.PREF_FRAGMENT_PACKETS, action.value
            ) { copy(fragmentPackets = it) }

            is KumoSettingsAction.SetFragmentLength -> validateOptionalPositiveOrRange(
                raw = action.value,
                errorRes = R.string.kumo_settings_invalid_range,
                allowBlank = false
            )?.let { valid ->
                updateString(AppConfig.PREF_FRAGMENT_LENGTH, valid) { copy(fragmentLength = it) }
            }

            is KumoSettingsAction.SetFragmentInterval -> validateOptionalPositiveOrRange(
                raw = action.value,
                errorRes = R.string.kumo_settings_invalid_range,
                allowBlank = false
            )?.let { valid ->
                updateString(AppConfig.PREF_FRAGMENT_INTERVAL, valid) {
                    copy(fragmentInterval = it)
                }
            }

            is KumoSettingsAction.SetFragmentMaxSplit -> validateRequiredInt(
                raw = action.value,
                predicate = { it >= 1 },
                errorRes = R.string.kumo_settings_invalid_number
            )?.let { valid ->
                updateString(AppConfig.PREF_FRAGMENT_MAXSPLIT, valid) {
                    copy(fragmentMaxSplit = it)
                }
            }

            // Observatory
            is KumoSettingsAction.SetObservatoryLeastPingInterval -> validateObservatoryDuration(
                action.value
            )?.let { valid ->
                updateString(AppConfig.PREF_OBSERVATORY_LEAST_PING_INTERVAL, valid) {
                    copy(observatoryLeastPingInterval = it)
                }
            }

            is KumoSettingsAction.SetObservatoryLeastLoadInterval -> validateObservatoryDuration(
                action.value
            )?.let { valid ->
                updateString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_INTERVAL, valid) {
                    copy(observatoryLeastLoadInterval = it)
                }
            }

            is KumoSettingsAction.SetObservatoryLeastLoadMethod -> updateString(
                AppConfig.PREF_OBSERVATORY_LEAST_LOAD_METHOD, action.value
            ) { copy(observatoryLeastLoadMethod = it) }

            is KumoSettingsAction.SetObservatoryLeastLoadSampling -> validateRequiredInt(
                raw = action.value,
                predicate = { it > 0 },
                errorRes = R.string.toast_invalid_observatory_sampling
            )?.let { valid ->
                updateString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_SAMPLING, valid) {
                    copy(observatoryLeastLoadSampling = it)
                }
            }

            is KumoSettingsAction.SetObservatoryLeastLoadTimeout -> validateObservatoryDuration(
                action.value
            )?.let { valid ->
                updateString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_TIMEOUT, valid) {
                    copy(observatoryLeastLoadTimeout = it)
                }
            }

            // Connection Testing
            is KumoSettingsAction.SetDelayTestUrl -> updateString(
                AppConfig.PREF_DELAY_TEST_URL, action.value.trim()
            ) { copy(delayTestUrl = it) }

            is KumoSettingsAction.SetRealPingConcurrency -> validateRequiredInt(
                raw = action.value,
                predicate = { it in 1..128 },
                errorRes = R.string.kumo_settings_invalid_number
            )?.let { valid ->
                updateString(AppConfig.PREF_REAL_PING_CONCURRENCY, valid) {
                    copy(realPingConcurrency = it)
                }
            }

            is KumoSettingsAction.SetIpApiUrl -> updateString(
                AppConfig.PREF_IP_API_URL, action.value.trim()
            ) { copy(ipApiUrl = it) }

            is KumoSettingsAction.SetAutoRemoveInvalidAfterTest -> updateBool(
                AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST, action.enabled
            ) { copy(autoRemoveInvalidAfterTest = it) }

            is KumoSettingsAction.SetAutoSortAfterTest -> updateBool(
                AppConfig.PREF_AUTO_SORT_AFTER_TEST, action.enabled
            ) { copy(autoSortAfterTest = it) }

            // Mode & Root
            is KumoSettingsAction.SetMode -> updateString(
                AppConfig.PREF_MODE, action.value
            ) { copy(mode = it) }

            is KumoSettingsAction.SetRootModeEnabled -> handleRootToggle(
                enabled = action.enabled,
                key = AppConfig.PREF_ROOT_MODE_ENABLE
            ) { copy(rootModeEnabled = it) }

            is KumoSettingsAction.SetRootLanSharing -> handleRootToggle(
                enabled = action.enabled,
                key = AppConfig.PREF_ROOT_LAN_SHARING
            ) { copy(rootLanSharing = it) }

            // Navigation / External Effects
            KumoSettingsAction.OpenPerAppProxy -> _effects.tryEmit(KumoSettingsEffect.OpenPerAppProxy)
            KumoSettingsAction.OpenRoutingSettings -> _effects.tryEmit(KumoSettingsEffect.OpenRoutingSettings)
            KumoSettingsAction.OpenUserAssets -> _effects.tryEmit(KumoSettingsEffect.OpenUserAssets)
            KumoSettingsAction.OpenBackup -> _effects.tryEmit(KumoSettingsEffect.OpenBackup)
            KumoSettingsAction.OpenLogcat -> _effects.tryEmit(KumoSettingsEffect.OpenLogcat)
            KumoSettingsAction.OpenSystemVpnSettings -> _effects.tryEmit(KumoSettingsEffect.OpenSystemVpnSettings)
            KumoSettingsAction.OpenModeHelp -> _effects.tryEmit(KumoSettingsEffect.OpenModeHelp(AppConfig.APP_WIKI_MODE))
            KumoSettingsAction.OpenCheckUpdate -> _effects.tryEmit(KumoSettingsEffect.OpenCheckUpdate)
            KumoSettingsAction.OpenAbout -> _effects.tryEmit(KumoSettingsEffect.OpenAbout)
            KumoSettingsAction.OpenAdvancedSettings -> _effects.tryEmit(KumoSettingsEffect.OpenAdvancedSettings)
        }
    }

    private fun refreshSystemAvailability() {
        scope.launch {
            val available = withContext(ioDispatcher) {
                runCatching { store.isSystemVpnSettingsAvailable() }.getOrDefault(false)
            }
            _uiState.update { it.copy(systemVpnSettingsAvailable = available) }
        }
    }

    private fun handleBypassIran(enabled: Boolean) {
        store.encodeBool(KumoSettingsUiState.KUMO_BYPASS_IRAN_PREF, enabled)
        _uiState.update { it.copy(bypassIran = enabled) }
        scope.launch {
            withContext(ioDispatcher) {
                try {
                    store.applyBypassIranPreset(enabled)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "KumoSettings: failed to apply bypass-Iran preset ($enabled)", e)
                }
            }
        }
    }

    private fun handleLanguageChange(languageCode: String) {
        val resolved = when (Language.fromCode(languageCode)) {
            Language.PERSIAN -> Language.PERSIAN
            else -> Language.ENGLISH
        }
        _uiState.update { it.copy(languageCode = resolved.code) }
        store.applyLanguage(resolved)
    }

    private fun handleUseHevTunnel(enabled: Boolean) {
        store.encodeBool(AppConfig.PREF_USE_HEV_TUNNEL, enabled)
        if (enabled && !_uiState.value.enableLocalProxy) {
            store.encodeBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true)
            _uiState.update { it.copy(useHevTunnel = true, enableLocalProxy = true) }
        } else {
            _uiState.update { it.copy(useHevTunnel = enabled) }
        }
    }

    private fun handleEnableLocalProxy(enabled: Boolean) {
        if (_uiState.value.isLocalProxyForced) return
        store.encodeBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, enabled)
        if (!enabled && _uiState.value.appendHttpProxy) {
            store.encodeBool(AppConfig.PREF_APPEND_HTTP_PROXY, false)
            _uiState.update { it.copy(enableLocalProxy = false, appendHttpProxy = false) }
        } else {
            _uiState.update { it.copy(enableLocalProxy = enabled) }
        }
    }

    private fun handleRootToggle(
        enabled: Boolean,
        key: String,
        reducer: KumoSettingsUiState.(Boolean) -> KumoSettingsUiState
    ) {
        if (!enabled || store.hasCachedRoot()) {
            updateBool(key, enabled, reducer)
            return
        }
        scope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val hasRoot = withContext(ioDispatcher) { store.refreshRootAccess() }
                if (hasRoot) {
                    updateBool(key, true, reducer)
                } else {
                    _effects.tryEmit(KumoSettingsEffect.ShowError(R.string.toast_root_required))
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun updateBool(
        key: String,
        value: Boolean,
        reducer: KumoSettingsUiState.(Boolean) -> KumoSettingsUiState
    ) {
        store.encodeBool(key, value)
        _uiState.update { it.reducer(value) }
    }

    private fun updateString(
        key: String,
        value: String,
        reducer: KumoSettingsUiState.(String) -> KumoSettingsUiState
    ) {
        store.encodeString(key, value)
        _uiState.update { it.reducer(value) }
    }

    private fun validateObservatoryDuration(raw: String): String? {
        val duration = raw.trim()
        return if (AppConfig.OBSERVATORY_DURATION_PATTERN.matches(duration)) {
            duration
        } else {
            _effects.tryEmit(KumoSettingsEffect.ShowError(R.string.toast_invalid_observatory_duration))
            null
        }
    }

    private fun validateOptionalIntRange(
        raw: String,
        min: Int,
        max: Int,
        @StringRes errorRes: Int
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val parsed = trimmed.toIntOrNull()
        return if (parsed != null && parsed in min..max) {
            parsed.toString()
        } else {
            _effects.tryEmit(KumoSettingsEffect.ShowError(errorRes))
            null
        }
    }

    private fun validateOptionalPositiveInt(
        raw: String,
        @StringRes errorRes: Int
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val parsed = trimmed.toIntOrNull()
        return if (parsed != null && parsed > 0) {
            parsed.toString()
        } else {
            _effects.tryEmit(KumoSettingsEffect.ShowError(errorRes))
            null
        }
    }

    private fun validateRequiredInt(
        raw: String,
        predicate: (Int) -> Boolean,
        @StringRes errorRes: Int
    ): String? {
        val parsed = raw.trim().toIntOrNull()
        return if (parsed != null && predicate(parsed)) {
            parsed.toString()
        } else {
            _effects.tryEmit(KumoSettingsEffect.ShowError(errorRes))
            null
        }
    }

    private fun validateOptionalPositiveOrRange(
        raw: String,
        @StringRes errorRes: Int,
        allowBlank: Boolean = true
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (allowBlank) "" else {
                _effects.tryEmit(KumoSettingsEffect.ShowError(errorRes))
                null
            }
        }
        val single = trimmed.toIntOrNull()
        if (single != null && single > 0) return single.toString()
        val parts = trimmed.split("-")
        if (parts.size == 2) {
            val start = parts[0].trim().toIntOrNull()
            val end = parts[1].trim().toIntOrNull()
            if (start != null && end != null && start > 0 && end >= start) {
                return "$start-$end"
            }
        }
        _effects.tryEmit(KumoSettingsEffect.ShowError(errorRes))
        return null
    }

    private fun loadInitialState(): KumoSettingsUiState {
        val storedLang = store.decodeString(AppConfig.PREF_LANGUAGE, Language.ENGLISH.code)
        val resolvedLang = when (Language.fromCode(storedLang)) {
            Language.PERSIAN -> Language.PERSIAN.code
            else -> Language.ENGLISH.code
        }
        return KumoSettingsUiState(
            bypassIran = store.decodeBool(KumoSettingsUiState.KUMO_BYPASS_IRAN_PREF, true),
            autoConnectOnBoot = store.decodeBool(AppConfig.PREF_IS_BOOTED, false),
            allowHttpSubscriptions = store.decodeBool(AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, false),
            languageCode = resolvedLang,
            speedEnabled = store.decodeBool(AppConfig.PREF_SPEED_ENABLED, false),
            confirmRemove = store.decodeBool(AppConfig.PREF_CONFIRM_REMOVE, false),
            ipv6Enabled = store.decodeBool(AppConfig.PREF_IPV6_ENABLED, false),
            preferIpv6 = store.decodeBool(AppConfig.PREF_PREFER_IPV6, false),
            localDnsEnabled = store.decodeBool(AppConfig.PREF_LOCAL_DNS_ENABLED, false),
            fakeDnsEnabled = store.decodeBool(AppConfig.PREF_FAKE_DNS_ENABLED, false),
            vpnDns = store.decodeString(AppConfig.PREF_VPN_DNS, ""),
            appendHttpProxy = store.decodeBool(AppConfig.PREF_APPEND_HTTP_PROXY, false),
            vpnBypassLan = store.decodeString(AppConfig.PREF_VPN_BYPASS_LAN, AppConfig.DEFAULT_VPN_BYPASS_LAN),
            vpnInterfaceAddressIndex = store.decodeString(AppConfig.PREF_VPN_INTERFACE_ADDRESS_CONFIG_INDEX, "0"),
            vpnMtu = store.decodeString(AppConfig.PREF_VPN_MTU, ""),
            useHevTunnel = store.decodeBool(AppConfig.PREF_USE_HEV_TUNNEL, true),
            hevTunnelLogLevel = store.decodeString(AppConfig.PREF_HEV_TUNNEL_LOGLEVEL, AppConfig.DEFAULT_HEV_TUNNEL_LOGLEVEL),
            hevTunnelRwTimeout = store.decodeString(AppConfig.PREF_HEV_TUNNEL_RW_TIMEOUT, ""),
            sniffingEnabled = store.decodeBool(AppConfig.PREF_SNIFFING_ENABLED, true),
            routeOnlyEnabled = store.decodeBool(AppConfig.PREF_ROUTE_ONLY_ENABLED, false),
            enableLocalProxy = store.decodeBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true),
            proxySharingEnabled = store.decodeBool(AppConfig.PREF_PROXY_SHARING, false),
            dynamicSocksPort = store.decodeBool(AppConfig.PREF_DYNAMIC_SOCKS_PORT, false),
            socksPort = store.decodeString(AppConfig.PREF_SOCKS_PORT, ""),
            socksUsername = store.decodeString(AppConfig.PREF_SOCKS_USERNAME, ""),
            socksPassword = store.decodeString(AppConfig.PREF_SOCKS_PASSWORD, ""),
            socksEnableUdp = store.decodeBool(AppConfig.PREF_SOCKS_ENABLE_UDP, AppConfig.DEFAULT_SOCKS_ENABLE_UDP),
            remoteDns = store.decodeString(AppConfig.PREF_REMOTE_DNS, ""),
            domesticDns = store.decodeString(AppConfig.PREF_DOMESTIC_DNS, ""),
            dnsParallelQuery = store.decodeBool(AppConfig.PREF_DNS_PARALLEL_QUERY, false),
            dnsServeStale = store.decodeBool(AppConfig.PREF_DNS_SERVE_STALE, false),
            dnsValidateRegion = store.decodeBool(AppConfig.PREF_DNS_VALIDATE_REGION, false),
            dnsHosts = store.decodeString(AppConfig.PREF_DNS_HOSTS, ""),
            coreLogLevel = store.decodeString(AppConfig.PREF_LOGLEVEL, "warning"),
            outboundDomainResolveMethod = store.decodeString(
                AppConfig.PREF_OUTBOUND_DOMAIN_RESOLVE_METHOD,
                AppConfig.DEFAULT_OUTBOUND_DOMAIN_RESOLVE_METHOD
            ),
            hysteriaPortHoppingInterval = store.decodeString(
                AppConfig.PREF_HYSTERIA_PORT_HOPPING_INTERVAL,
                KumoSettingsUiState.DEFAULT_HYSTERIA_PORT_HOPPING_INTERVAL
            ),
            muxEnabled = store.decodeBool(AppConfig.PREF_MUX_ENABLED, false),
            muxConcurrency = store.decodeString(AppConfig.PREF_MUX_CONCURRENCY, KumoSettingsUiState.DEFAULT_MUX_CONCURRENCY),
            muxXudpConcurrency = store.decodeString(AppConfig.PREF_MUX_XUDP_CONCURRENCY, AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY),
            muxXudpQuic = store.decodeString(AppConfig.PREF_MUX_XUDP_QUIC, KumoSettingsUiState.DEFAULT_MUX_XUDP_QUIC),
            fragmentEnabled = store.decodeBool(AppConfig.PREF_FRAGMENT_ENABLED, false),
            fragmentPackets = store.decodeString(AppConfig.PREF_FRAGMENT_PACKETS, KumoSettingsUiState.DEFAULT_FRAGMENT_PACKETS),
            fragmentLength = store.decodeString(AppConfig.PREF_FRAGMENT_LENGTH, KumoSettingsUiState.DEFAULT_FRAGMENT_LENGTH),
            fragmentInterval = store.decodeString(AppConfig.PREF_FRAGMENT_INTERVAL, KumoSettingsUiState.DEFAULT_FRAGMENT_INTERVAL),
            fragmentMaxSplit = store.decodeString(AppConfig.PREF_FRAGMENT_MAXSPLIT, KumoSettingsUiState.DEFAULT_FRAGMENT_MAX_SPLIT),
            observatoryLeastPingInterval = store.decodeString(
                AppConfig.PREF_OBSERVATORY_LEAST_PING_INTERVAL,
                AppConfig.OBSERVATORY_LEAST_PING_INTERVAL
            ),
            observatoryLeastLoadInterval = store.decodeString(
                AppConfig.PREF_OBSERVATORY_LEAST_LOAD_INTERVAL,
                AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL
            ),
            observatoryLeastLoadMethod = store.decodeString(
                AppConfig.PREF_OBSERVATORY_LEAST_LOAD_METHOD,
                AppConfig.OBSERVATORY_LEAST_LOAD_METHOD
            ),
            observatoryLeastLoadSampling = store.decodeString(
                AppConfig.PREF_OBSERVATORY_LEAST_LOAD_SAMPLING,
                AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING
            ),
            observatoryLeastLoadTimeout = store.decodeString(
                AppConfig.PREF_OBSERVATORY_LEAST_LOAD_TIMEOUT,
                AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT
            ),
            delayTestUrl = store.decodeString(AppConfig.PREF_DELAY_TEST_URL, ""),
            realPingConcurrency = store.decodeString(
                AppConfig.PREF_REAL_PING_CONCURRENCY,
                KumoSettingsUiState.DEFAULT_REAL_PING_CONCURRENCY
            ),
            ipApiUrl = store.decodeString(AppConfig.PREF_IP_API_URL, ""),
            autoRemoveInvalidAfterTest = store.decodeBool(AppConfig.PREF_AUTO_REMOVE_INVALID_AFTER_TEST, false),
            autoSortAfterTest = store.decodeBool(AppConfig.PREF_AUTO_SORT_AFTER_TEST, false),
            mode = store.decodeString(AppConfig.PREF_MODE, AppConfig.VPN),
            rootModeEnabled = store.decodeBool(AppConfig.PREF_ROOT_MODE_ENABLE, false),
            rootLanSharing = store.decodeBool(AppConfig.PREF_ROOT_LAN_SHARING, false),
        )
    }
}
