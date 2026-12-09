package com.v2ray.ang.ui.kumo.settings

import android.app.Application
import android.content.Intent
import android.provider.Settings
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.Language
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.root.RootManager

/**
 * Storage and platform bridge for [KumoSettingsViewModel].
 *
 * Isolating MMKV, routing preset application, locale updates, root probing, and system VPN
 * availability behind this interface keeps ViewModel logic 100% deterministic under JVM unit tests.
 */
interface KumoSettingsStore {
    fun decodeBool(key: String, defaultValue: Boolean): Boolean
    fun decodeString(key: String, defaultValue: String): String
    fun encodeBool(key: String, value: Boolean)
    fun encodeString(key: String, value: String)
    fun applyBypassIranPreset(bypassIran: Boolean)
    fun applyLanguage(language: Language)
    fun isSystemVpnSettingsAvailable(): Boolean
    fun hasCachedRoot(): Boolean
    suspend fun refreshRootAccess(): Boolean
}

class MmkvKumoSettingsStore(
    private val application: Application
) : KumoSettingsStore {

    override fun decodeBool(key: String, defaultValue: Boolean): Boolean =
        MmkvManager.decodeSettingsBool(key, defaultValue)

    override fun decodeString(key: String, defaultValue: String): String =
        MmkvManager.decodeSettingsString(key, defaultValue) ?: defaultValue

    override fun encodeBool(key: String, value: Boolean) {
        MmkvManager.encodeSettings(key, value)
    }

    override fun encodeString(key: String, value: String) {
        MmkvManager.encodeSettings(key, value)
    }

    override fun applyBypassIranPreset(bypassIran: Boolean) {
        val targetPreset = if (bypassIran) RoutingType.WHITE_IRAN else RoutingType.GLOBAL
        SettingsManager.resetRoutingRulesetsFromPresets(application, targetPreset)
    }

    override fun applyLanguage(language: Language) {
        MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE_ONBOARDING_COMPLETED, true)
        AppLocaleManager.setApplicationLanguage(language.code)
    }

    override fun isSystemVpnSettingsAvailable(): Boolean =
        Intent(Settings.ACTION_VPN_SETTINGS).resolveActivity(application.packageManager) != null

    override fun hasCachedRoot(): Boolean = RootManager.cachedRoot()

    override suspend fun refreshRootAccess(): Boolean = RootManager.refresh()
}
