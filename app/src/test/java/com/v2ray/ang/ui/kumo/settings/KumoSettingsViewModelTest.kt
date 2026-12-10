package com.v2ray.ang.ui.kumo.settings

import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class KumoSettingsViewModelTest {

    private lateinit var store: FakeKumoSettingsStore
    private lateinit var scope: CoroutineScope
    private lateinit var controller: KumoSettingsController
    private val collectedEffects = mutableListOf<KumoSettingsEffect>()

    @BeforeEach
    fun setUp() {
        store = FakeKumoSettingsStore()
        collectedEffects.clear()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        controller = KumoSettingsController(store, scope, Dispatchers.Unconfined)
        controller.effects.onEach { collectedEffects += it }.launchIn(scope)
    }

    @AfterEach
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun initialStateLoadsDefaultsAndDerivedFlags() {
        val state = controller.uiState.value
        assertTrue(state.bypassIran)
        assertTrue(state.isVpnMode)
        assertTrue(state.isHevTunnelActive)
        assertTrue(state.isLocalProxyForced)
        assertTrue(state.isEffectiveLocalProxy)
        assertFalse(state.isFakeDnsEnabled)
        assertTrue(state.isVpnDnsEditable)
        assertTrue(state.isSocksPortEditable)
        assertFalse(state.isMuxXudpQuicEnabled)
        assertTrue(state.systemVpnSettingsAvailable)
    }

    @Test
    fun localDnsTogglesFakeDnsAndVpnDnsEditability() {
        controller.onAction(KumoSettingsAction.SetLocalDnsEnabled(true))
        assertTrue(controller.uiState.value.isFakeDnsEnabled)
        assertFalse(controller.uiState.value.isVpnDnsEditable)

        controller.onAction(KumoSettingsAction.SetLocalDnsEnabled(false))
        assertFalse(controller.uiState.value.isFakeDnsEnabled)
        assertTrue(controller.uiState.value.isVpnDnsEditable)
    }

    @Test
    fun disablingHevAllowsDisablingLocalProxyAndClearsAppendHttpProxy() {
        // Forced while HEV tunnel is active in VPN mode
        controller.onAction(KumoSettingsAction.SetEnableLocalProxy(false))
        assertTrue(controller.uiState.value.enableLocalProxy)

        controller.onAction(KumoSettingsAction.SetAppendHttpProxy(true))
        controller.onAction(KumoSettingsAction.SetUseHevTunnel(false))
        assertFalse(controller.uiState.value.isLocalProxyForced)

        controller.onAction(KumoSettingsAction.SetEnableLocalProxy(false))
        assertFalse(controller.uiState.value.enableLocalProxy)
        assertFalse(controller.uiState.value.appendHttpProxy)

        // Re-enabling HEV forces local proxy back on
        controller.onAction(KumoSettingsAction.SetUseHevTunnel(true))
        assertTrue(controller.uiState.value.enableLocalProxy)
    }

    @Test
    fun numericAndRangeValidationRejectsInvalidValuesAndEmitsErrors() {
        controller.onAction(KumoSettingsAction.SetVpnMtu("500"))
        assertEquals("", controller.uiState.value.vpnMtu)
        assertEquals(KumoSettingsEffect.ShowError(R.string.kumo_settings_invalid_mtu), collectedEffects.last())

        controller.onAction(KumoSettingsAction.SetVpnMtu("1400"))
        assertEquals("1400", controller.uiState.value.vpnMtu)

        controller.onAction(KumoSettingsAction.SetSocksPort("70000"))
        assertEquals("", controller.uiState.value.socksPort)
        assertEquals(KumoSettingsEffect.ShowError(R.string.kumo_settings_invalid_port), collectedEffects.last())

        controller.onAction(KumoSettingsAction.SetSocksPort("10808"))
        assertEquals("10808", controller.uiState.value.socksPort)

        controller.onAction(KumoSettingsAction.SetFragmentLength("100-50"))
        assertEquals(KumoSettingsUiState.DEFAULT_FRAGMENT_LENGTH, controller.uiState.value.fragmentLength)
        assertEquals(KumoSettingsEffect.ShowError(R.string.kumo_settings_invalid_range), collectedEffects.last())

        controller.onAction(KumoSettingsAction.SetFragmentLength("20-60"))
        assertEquals("20-60", controller.uiState.value.fragmentLength)
    }

    @Test
    fun observatoryValidationEnforcesPatternAndPositiveSampling() {
        controller.onAction(KumoSettingsAction.SetObservatoryLeastPingInterval("invalid"))
        assertEquals(AppConfig.OBSERVATORY_LEAST_PING_INTERVAL, controller.uiState.value.observatoryLeastPingInterval)
        assertEquals(
            KumoSettingsEffect.ShowError(R.string.toast_invalid_observatory_duration),
            collectedEffects.last()
        )

        controller.onAction(KumoSettingsAction.SetObservatoryLeastPingInterval("45s"))
        assertEquals("45s", controller.uiState.value.observatoryLeastPingInterval)

        controller.onAction(KumoSettingsAction.SetObservatoryLeastLoadSampling("0"))
        assertEquals(AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING, controller.uiState.value.observatoryLeastLoadSampling)
        assertEquals(
            KumoSettingsEffect.ShowError(R.string.toast_invalid_observatory_sampling),
            collectedEffects.last()
        )

        controller.onAction(KumoSettingsAction.SetObservatoryLeastLoadSampling("4"))
        assertEquals("4", controller.uiState.value.observatoryLeastLoadSampling)
    }

    @Test
    fun rootToggleChecksAccessAndEmitsErrorWhenDenied() {
        store.rootRefreshResult = false
        controller.onAction(KumoSettingsAction.SetRootModeEnabled(true))
        assertFalse(controller.uiState.value.rootModeEnabled)
        assertEquals(KumoSettingsEffect.ShowError(R.string.toast_root_required), collectedEffects.last())

        store.rootRefreshResult = true
        controller.onAction(KumoSettingsAction.SetRootModeEnabled(true))
        assertTrue(controller.uiState.value.rootModeEnabled)
    }

    @Test
    fun bypassIranAndNewUpstreamPrefsPersistToStore() {
        controller.onAction(KumoSettingsAction.SetBypassIran(false))
        assertFalse(controller.uiState.value.bypassIran)
        assertEquals(listOf(false), store.appliedBypassPresets)

        controller.onAction(KumoSettingsAction.SetDnsParallelQuery(true))
        controller.onAction(KumoSettingsAction.SetDnsServeStale(true))
        controller.onAction(KumoSettingsAction.SetDnsValidateRegion(true))
        controller.onAction(KumoSettingsAction.SetAutoRemoveInvalidAfterTest(true))
        controller.onAction(KumoSettingsAction.SetAutoSortAfterTest(true))
        controller.onAction(KumoSettingsAction.SetHysteriaPortHoppingInterval("15-45"))

        val state = controller.uiState.value
        assertTrue(state.dnsParallelQuery)
        assertTrue(state.dnsServeStale)
        assertTrue(state.dnsValidateRegion)
        assertTrue(state.autoRemoveInvalidAfterTest)
        assertTrue(state.autoSortAfterTest)
        assertEquals("15-45", state.hysteriaPortHoppingInterval)
    }

    @Test
    fun resolveListEntryLabelMapsKnownValueAndFallsBackCleanly() {
        val entries = listOf("VPN", "Proxy only")
        val values = listOf("VPN", "proxy_only")

        assertEquals("VPN", resolveListEntryLabel("VPN", entries, values))
        assertEquals("Proxy only", resolveListEntryLabel("proxy_only", entries, values))
        assertEquals("unknown_mode", resolveListEntryLabel("unknown_mode", entries, values))
        assertEquals("proxy_only", resolveListEntryLabel("proxy_only", listOf("VPN"), values))
    }

    @Test
    fun formatPasswordPreviewMasksNonEmptySecretsAndKeepsEmptyBlank() {
        assertEquals("", formatPasswordPreview(""))
        assertEquals("••••••••", formatPasswordPreview("s3cr3t"))
        assertEquals("••••••••", formatPasswordPreview("a"))
    }

    private class FakeKumoSettingsStore : KumoSettingsStore {
        private val bools = mutableMapOf<String, Boolean>()
        private val strings = mutableMapOf<String, String>()
        val appliedBypassPresets = mutableListOf<Boolean>()
        var appliedLanguage: Language? = null
        var systemVpnAvailable: Boolean = true
        var cachedRoot: Boolean = false
        var rootRefreshResult: Boolean = false

        override fun decodeBool(key: String, defaultValue: Boolean): Boolean =
            bools[key] ?: defaultValue

        override fun decodeString(key: String, defaultValue: String): String =
            strings[key] ?: defaultValue

        override fun encodeBool(key: String, value: Boolean) {
            bools[key] = value
        }

        override fun encodeString(key: String, value: String) {
            strings[key] = value
        }

        override fun applyBypassIranPreset(bypassIran: Boolean) {
            appliedBypassPresets += bypassIran
        }

        override fun applyLanguage(language: Language) {
            appliedLanguage = language
        }

        override fun isSystemVpnSettingsAvailable(): Boolean = systemVpnAvailable

        override fun hasCachedRoot(): Boolean = cachedRoot

        override suspend fun refreshRootAccess(): Boolean = rootRefreshResult
    }
}
