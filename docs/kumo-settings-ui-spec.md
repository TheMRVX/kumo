# KUMO Settings & Advanced Settings — AI Studio UI Handoff Specification

> **Purpose**: The full settings backend (state, persistence, cross-setting dependencies, validation, root/system-VPN availability, unit tests, and EN/FA string resources) is already implemented and tested in `com.v2ray.ang.ui.kumo.settings`.
> **Your task in AI Studio**: Build the visual Jetpack Compose UI in `KumoSettingsActivity.kt` and `KumoAdvancedSettingsActivity.kt` (plus reusable KUMO setting row/dialog/sheet components) wired strictly to `KumoSettingsViewModel`, `KumoSettingsUiState`, `KumoSettingsAction`, and `KumoSettingsEffect`.

---

## 1. Ready-to-Use Backend API (Do Not Duplicate Logic in Composables)

All files live under `app/src/main/java/com/v2ray/ang/ui/kumo/settings/`:

- **`KumoSettingsViewModel`** (`AndroidViewModel`):
  - `val uiState: StateFlow<KumoSettingsUiState>` — collect with `collectAsStateWithLifecycle()`.
  - `val effects: SharedFlow<KumoSettingsEffect>` — collect in `LaunchedEffect(Unit)` inside the Activity / Screen to launch target Activities or call `toastError(effect.messageRes)`.
  - `fun onAction(action: KumoSettingsAction)` — call for every toggle, picker choice, text/number save, and navigation row tap.
  - On `Lifecycle.State.RESUMED`, call `viewModel.onAction(KumoSettingsAction.Refresh)` so values changed in external screens (e.g., `RoutingSettingActivity`, `PerAppProxyActivity`) and `systemVpnSettingsAvailable` stay fresh.

### Strict Architecture Rules (from `app/src/main/java/com/v2ray/ang/ui/AGENTS.md`)
1. **Never** call `MmkvManager`, `SettingsManager`, `RootManager`, or `AppLocaleManager` directly from composables — dispatch a `KumoSettingsAction` instead.
2. **Never** hardcode visible or accessibility strings — use `stringResource(R.string.*)` and `stringArrayResource(R.array.*)` from the tables below. If adding any new string key, add it identically to BOTH `app/src/main/res/values/strings.xml` and `app/src/main/res/values-fa/strings.xml` (1:1 parity is enforced by CI).
3. **Never** add languages beyond `en` and `fa` (`Language.kt` and `localeFilters` are locked to EN/FA).
4. **Row semantics & accessibility**: Every clickable/toggleable row must merge descendants (`semantics(mergeDescendants = true) {}`), keep decorative icons `contentDescription = null`, and pass `onCheckedChange = null` to inner `Switch` (outer row uses `kumoToggleable`).
5. **Forms & IME**: Any dialog/sheet or screen with text input must be vertically scrollable and apply `imePadding()` so users can reach Save/Cancel with the keyboard open.
6. **Design system**: Use existing KUMO tokens — `KumoColor.PureBlack`, `KumoColor.ElevatedSurface`, `KumoColor.AkatsukiRed`, `KumoColor.TextPrimary`, `KumoColor.TextSecondary`, `KumoColor.WhiteHairline`, `KumoColor.WhiteHairlineSubtle`, `KumoRadius.cardShape`, `KumoRadius.controlShape`, `KumoSpacing`, `KumoLayout.SheetMaxWidth`, `kumoCard()`, `kumoToggleable()`, `appleClickable()`, `rememberLocalizedDigits()`, `.tabular()`.

---

## 2. Effect Handling Blueprint (In `KumoSettingsActivity` & `KumoAdvancedSettingsActivity`)

```kotlin
LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
        when (effect) {
            is KumoSettingsEffect.ShowError -> context.toastError(effect.messageRes)
            KumoSettingsEffect.OpenPerAppProxy ->
                context.startActivity(Intent(context, PerAppProxyActivity::class.java))
            KumoSettingsEffect.OpenRoutingSettings ->
                context.startActivity(Intent(context, RoutingSettingActivity::class.java))
            KumoSettingsEffect.OpenUserAssets ->
                context.startActivity(Intent(context, UserAssetActivity::class.java))
            KumoSettingsEffect.OpenBackup ->
                context.startActivity(Intent(context, BackupActivity::class.java))
            KumoSettingsEffect.OpenLogcat ->
                context.startActivity(Intent(context, LogcatActivity::class.java))
            KumoSettingsEffect.OpenSystemVpnSettings -> {
                try {
                    context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                } catch (_: Exception) {
                    context.toastError(R.string.toast_system_vpn_settings_unavailable)
                }
            }
            is KumoSettingsEffect.OpenModeHelp -> Utils.openUri(context, effect.url)
            KumoSettingsEffect.OpenCheckUpdate ->
                context.startActivity(Intent(context, CheckUpdateActivity::class.java))
            KumoSettingsEffect.OpenAbout ->
                context.startActivity(Intent(context, AboutActivity::class.java))
            KumoSettingsEffect.OpenAdvancedSettings ->
                context.startActivity(Intent(context, KumoAdvancedSettingsActivity::class.java))
        }
    }
}
```

---

## 3. Screen 1 — `KumoSettingsActivity` (Primary Settings)

Keep the clean, scannable KUMO top-level card layout, refactored to bind to `KumoSettingsViewModel`:

| Order | Control Type | Title (`R.string.*`) | Summary (`R.string.*`) | State Field | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 1 | Switch | `kumo_bypass_iran` | `kumo_bypass_iran_summary` | `state.bypassIran` | `SetBypassIran(it)` | `kumo_bypass_iran_row` |
| 2 | Action | `kumo_split_tunneling` | `kumo_split_tunneling_summary` | — | `OpenPerAppProxy` | `kumo_split_tunneling_row` |
| 3 | Switch | `kumo_auto_connect` | `kumo_auto_connect_summary` | `state.autoConnectOnBoot` | `SetAutoConnectOnBoot(it)` | `kumo_auto_connect_row` |
| 4 | Switch | `kumo_allow_http_subscriptions` | `kumo_allow_http_subscriptions_summary` | `state.allowHttpSubscriptions` | `SetAllowHttpSubscriptions(it)` | `kumo_allow_http_subscriptions_row` |
| 5 | Switch | `title_pref_speed_enabled` | `summary_pref_speed_enabled` | `state.speedEnabled` | `SetSpeedEnabled(it)` | `kumo_speed_enabled_row` |
| 6 | Language Pill | `kumo_language` | `resolveActiveLanguageSubtitleRes(isFa)` | `state.languageCode` | `SetLanguage(target)` | `kumo_language_row` |
| 7 | Action | `kumo_advanced_settings` | `kumo_advanced_settings_summary` | — | `OpenAdvancedSettings` | `kumo_advanced_settings_row` |
| 8 *(optional card)* | Action | `update_check_for_update` / `title_about` | — | — | `OpenCheckUpdate` / `OpenAbout` | `kumo_check_update_row` / `kumo_about_row` |

Footer: localized version label `R.string.kumo_version_label` with `BuildConfig.VERSION_NAME`.

---

## 4. Screen 2 — `KumoAdvancedSettingsActivity` (Complete Phase 1 + Phase 2 Settings)

Organize into **9 collapsible KUMO cards** (`rememberSaveable { mutableStateOf(...) }` for expansion state). Show a subtle loading indicator in the top bar when `state.isLoading` is `true` (e.g., while probing root access).

### Section A — Routing & Diagnostics (`R.string.kumo_settings_section_routing_tools`) · *Expanded by default*

| # | Type | Title (`R.string.*`) | Summary (`R.string.*`) | Visibility / Enabled | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 1 | Action | `routing_settings_title` | — | Always | `OpenRoutingSettings` | `kumo_adv_routing_row` |
| 2 | Action | `title_user_asset_setting` | — | Always | `OpenUserAssets` | `kumo_adv_user_assets_row` |
| 3 | Action | `title_system_vpn_settings` | `summary_system_vpn_settings` | Show only if `state.systemVpnSettingsAvailable` | `OpenSystemVpnSettings` | `kumo_adv_system_vpn_row` |
| 4 | Action | `title_configuration_backup_restore` | — | Always | `OpenBackup` | `kumo_adv_backup_row` |
| 5 | Action | `title_logcat` | — | Always | `OpenLogcat` | `kumo_adv_logcat_row` |
| 6 | Switch | `title_pref_confirm_remove` | `summary_pref_confirm_remove` | `state.confirmRemove` | `SetConfirmRemove(it)` | `kumo_adv_confirm_remove_row` |

### Section B — Fragment / DPI Bypass (`R.string.title_fragment_settings`) · *Expanded by default*

| # | Type | Title (`R.string.*`) | Value / Options | Enabled Condition | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 7 | Switch | `title_pref_fragment_enabled` | `state.fragmentEnabled` | Always | `SetFragmentEnabled(it)` | `kumo_adv_fragment_enabled_row` |
| 8 | List Picker | `title_pref_fragment_packets` | `state.fragmentPackets` · `R.array.fragment_packets` (entries & values) | `state.fragmentEnabled` | `SetFragmentPackets(it)` | `kumo_adv_fragment_packets_row` |
| 9 | Text Input | `title_pref_fragment_length` | `state.fragmentLength` (e.g. `50-100`) | `state.fragmentEnabled` | `SetFragmentLength(it)` | `kumo_adv_fragment_length_row` |
| 10 | Text Input | `title_pref_fragment_interval` | `state.fragmentInterval` (e.g. `10-20`) | `state.fragmentEnabled` | `SetFragmentInterval(it)` | `kumo_adv_fragment_interval_row` |
| 11 | Number Input | `title_pref_fragment_maxsplit` | `state.fragmentMaxSplit` (e.g. `10`) | `state.fragmentEnabled` | `SetFragmentMaxSplit(it)` | `kumo_adv_fragment_maxsplit_row` |

### Section C — VPN & Tunnel (`R.string.title_vpn_settings`) · *Expanded by default*

| # | Type | Title (`R.string.*`) | Summary / Arrays | State / Enabled | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 12 | Switch | `title_pref_ipv6_enabled` | `summary_pref_ipv6_enabled` | `state.ipv6Enabled` · Always | `SetIpv6Enabled(it)` | `kumo_adv_ipv6_enabled_row` |
| 13 | Switch | `title_pref_prefer_ipv6` | `summary_pref_prefer_ipv6` | `state.preferIpv6` · Always | `SetPreferIpv6(it)` | `kumo_adv_prefer_ipv6_row` |
| 14 | Switch | `title_pref_local_dns_enabled` | `summary_pref_local_dns_enabled` | `state.localDnsEnabled` · `state.isVpnMode` | `SetLocalDnsEnabled(it)` | `kumo_adv_local_dns_row` |
| 15 | Switch | `title_pref_fake_dns_enabled` | `summary_pref_fake_dns_enabled` | `state.fakeDnsEnabled` · `state.isFakeDnsEnabled` | `SetFakeDnsEnabled(it)` | `kumo_adv_fake_dns_row` |
| 16 | Text Input | `title_pref_vpn_dns` | — | `state.vpnDns` · `state.isVpnDnsEditable` | `SetVpnDns(it)` | `kumo_adv_vpn_dns_row` |
| 17 | Switch | `title_pref_append_http_proxy` | `summary_pref_append_http_proxy` | `state.appendHttpProxy` · `state.isEffectiveLocalProxy` | `SetAppendHttpProxy(it)` | `kumo_adv_append_http_proxy_row` |
| 18 | List Picker | `title_pref_vpn_bypass_lan` | `R.array.vpn_bypass_lan` / `R.array.vpn_bypass_lan_value` | `state.vpnBypassLan` · `state.isVpnMode` | `SetVpnBypassLan(it)` | `kumo_adv_bypass_lan_row` |
| 19 | List Picker | `title_pref_vpn_interface_address` | `R.array.vpn_interface_address` / `R.array.vpn_interface_address_value` | `state.vpnInterfaceAddressIndex` · `state.isVpnMode` | `SetVpnInterfaceAddressIndex(it)` | `kumo_adv_vpn_interface_row` |
| 20 | Number Input | `title_pref_vpn_mtu` | — | `state.vpnMtu` · `state.isVpnMode` | `SetVpnMtu(it)` | `kumo_adv_vpn_mtu_row` |
| 21 | Switch | `title_pref_use_hev_tunnel` | `summary_pref_use_hev_tunnel` | `state.useHevTunnel` · `state.isVpnMode` | `SetUseHevTunnel(it)` | `kumo_adv_use_hev_row` |
| 22 | List Picker | `title_pref_hev_tunnel_loglevel` | `R.array.hev_tunnel_loglevel` (entries & values) | `state.hevTunnelLogLevel` · `state.isHevTunnelActive` | `SetHevTunnelLogLevel(it)` | `kumo_adv_hev_loglevel_row` |
| 23 | Number Input | `title_pref_hev_tunnel_rw_timeout` | — | `state.hevTunnelRwTimeout` · `state.isHevTunnelActive` | `SetHevTunnelRwTimeout(it)` | `kumo_adv_hev_timeout_row` |

### Section D — Core & DNS (`R.string.title_core_settings`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Summary / Arrays | State | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 24 | Switch | `title_pref_sniffing_enabled` | `summary_pref_sniffing_enabled` | `state.sniffingEnabled` | `SetSniffingEnabled(it)` | `kumo_adv_sniffing_row` |
| 25 | Switch | `title_pref_route_only_enabled` | `summary_pref_route_only_enabled` | `state.routeOnlyEnabled` | `SetRouteOnlyEnabled(it)` | `kumo_adv_route_only_row` |
| 26 | Text Input | `title_pref_remote_dns` | — | `state.remoteDns` | `SetRemoteDns(it)` | `kumo_adv_remote_dns_row` |
| 27 | Text Input | `title_pref_domestic_dns` | — | `state.domesticDns` | `SetDomesticDns(it)` | `kumo_adv_domestic_dns_row` |
| 28 | Switch | `title_dns_parallel_query` | `summary_dns_parallel_query` | `state.dnsParallelQuery` | `SetDnsParallelQuery(it)` | `kumo_adv_dns_parallel_row` |
| 29 | Switch | `title_dns_serve_stale` | `summary_dns_serve_stale` | `state.dnsServeStale` | `SetDnsServeStale(it)` | `kumo_adv_dns_stale_row` |
| 30 | Switch | `title_pref_dns_validate_region` | `summary_pref_dns_validate_region` | `state.dnsValidateRegion` | `SetDnsValidateRegion(it)` | `kumo_adv_dns_region_row` |
| 31 | Text Input | `title_pref_dns_hosts` | — | `state.dnsHosts` | `SetDnsHosts(it)` | `kumo_adv_dns_hosts_row` |
| 32 | List Picker | `title_core_loglevel` | `R.array.core_loglevel` (entries & values) | `state.coreLogLevel` | `SetCoreLogLevel(it)` | `kumo_adv_core_loglevel_row` |
| 33 | List Picker | `title_outbound_domain_resolve_method` | `R.array.outbound_domain_resolve_method` / `R.array.outbound_domain_resolve_method_value` | `state.outboundDomainResolveMethod` | `SetOutboundDomainResolveMethod(it)` | `kumo_adv_outbound_resolve_row` |
| 34 | Text Input | `title_pref_hysteria_port_hopping_interval` | — | `state.hysteriaPortHoppingInterval` | `SetHysteriaPortHoppingInterval(it)` | `kumo_adv_hysteria_hopping_row` |

### Section E — Local Proxy & Sharing (`R.string.kumo_settings_section_local_proxy`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Summary | State / Enabled | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 35 | Switch | `title_pref_enable_local_proxy` | `summary_pref_enable_local_proxy` | `state.enableLocalProxy` · `!state.isLocalProxyForced` | `SetEnableLocalProxy(it)` | `kumo_adv_local_proxy_row` |
| 36 | Switch | `title_pref_proxy_sharing_enabled` | `summary_pref_proxy_sharing_enabled` | `state.proxySharingEnabled` · `state.isEffectiveLocalProxy` | `SetProxySharingEnabled(it)` | `kumo_adv_proxy_sharing_row` |
| 37 | Switch | `title_pref_dynamic_socks_port` | `summary_pref_dynamic_socks_port` | `state.dynamicSocksPort` · `state.isEffectiveLocalProxy` | `SetDynamicSocksPort(it)` | `kumo_adv_dynamic_socks_row` |
| 38 | Number Input | `title_pref_socks_port` | — | `state.socksPort` · `state.isSocksPortEditable` | `SetSocksPort(it)` | `kumo_adv_socks_port_row` |
| 39 | Text Input | `title_pref_socks_username` | — | `state.socksUsername` · `state.isEffectiveLocalProxy` | `SetSocksUsername(it)` | `kumo_adv_socks_user_row` |
| 40 | Password Input | `title_pref_socks_password` | Mask value in row & dialog | `state.socksPassword` · `state.isEffectiveLocalProxy` | `SetSocksPassword(it)` | `kumo_adv_socks_pass_row` |
| 41 | Switch | `title_pref_socks_enable_udp` | `summary_pref_socks_enable_udp` | `state.socksEnableUdp` · `state.isEffectiveLocalProxy` | `SetSocksEnableUdp(it)` | `kumo_adv_socks_udp_row` |

### Section F — Mux (`R.string.title_mux_settings`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Summary / Arrays | State / Enabled | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 42 | Switch | `title_pref_mux_enabled` | `summary_pref_mux_enabled` | `state.muxEnabled` · Always | `SetMuxEnabled(it)` | `kumo_adv_mux_enabled_row` |
| 43 | Number Input | `title_pref_mux_concurrency` | — | `state.muxConcurrency` · `state.muxEnabled` | `SetMuxConcurrency(it)` | `kumo_adv_mux_concurrency_row` |
| 44 | Number Input | `title_pref_mux_xudp_concurrency` | — | `state.muxXudpConcurrency` · `state.muxEnabled` | `SetMuxXudpConcurrency(it)` | `kumo_adv_mux_xudp_row` |
| 45 | List Picker | `title_pref_mux_xudp_quic` | `R.array.mux_xudp_quic_entries` / `R.array.mux_xudp_quic_value` | `state.muxXudpQuic` · `state.isMuxXudpQuicEnabled` | `SetMuxXudpQuic(it)` | `kumo_adv_mux_quic_row` |

### Section G — Connection Testing (`R.string.kumo_settings_section_testing`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Summary | State | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 46 | Text Input | `title_pref_delay_test_url` | — | `state.delayTestUrl` | `SetDelayTestUrl(it)` | `kumo_adv_delay_url_row` |
| 47 | Number Input | `title_pref_real_ping_concurrency` | — | `state.realPingConcurrency` | `SetRealPingConcurrency(it)` | `kumo_adv_ping_concurrency_row` |
| 48 | Text Input | `title_pref_ip_api_url` | — | `state.ipApiUrl` | `SetIpApiUrl(it)` | `kumo_adv_ip_api_url_row` |
| 49 | Switch | `title_pref_auto_remove_invalid_after_test` | `summary_pref_auto_remove_invalid_after_test` | `state.autoRemoveInvalidAfterTest` | `SetAutoRemoveInvalidAfterTest(it)` | `kumo_adv_auto_remove_invalid_row` |
| 50 | Switch | `title_pref_auto_sort_after_test` | `summary_pref_auto_sort_after_test` | `state.autoSortAfterTest` | `SetAutoSortAfterTest(it)` | `kumo_adv_auto_sort_row` |

### Section H — Observatory (`R.string.title_observatory_settings`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Arrays / Format | State | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 51 | Text Input | `title_pref_observatory_least_ping_interval` | Duration (`3m`, `30s`) | `state.observatoryLeastPingInterval` | `SetObservatoryLeastPingInterval(it)` | `kumo_adv_obs_ping_interval_row` |
| 52 | Text Input | `title_pref_observatory_least_load_interval` | Duration (`5m`) | `state.observatoryLeastLoadInterval` | `SetObservatoryLeastLoadInterval(it)` | `kumo_adv_obs_load_interval_row` |
| 53 | List Picker | `title_pref_observatory_least_load_method` | `R.array.observatory_least_load_method` (entries & values) | `state.observatoryLeastLoadMethod` | `SetObservatoryLeastLoadMethod(it)` | `kumo_adv_obs_load_method_row` |
| 54 | Number Input | `title_pref_observatory_least_load_sampling` | Positive int (`2`) | `state.observatoryLeastLoadSampling` | `SetObservatoryLeastLoadSampling(it)` | `kumo_adv_obs_load_sampling_row` |
| 55 | Text Input | `title_pref_observatory_least_load_timeout` | Duration (`30s`) | `state.observatoryLeastLoadTimeout` | `SetObservatoryLeastLoadTimeout(it)` | `kumo_adv_obs_load_timeout_row` |

### Section I — Run Mode & Root (`R.string.title_mode_settings`) · *Collapsed by default*

| # | Type | Title (`R.string.*`) | Summary / Arrays | State | Action | `testTag` |
| -: | --- | --- | --- | --- | --- | --- |
| 56 | List Picker | `title_mode` | `R.array.mode_entries` / `R.array.mode_value` | `state.mode` | `SetMode(it)` | `kumo_adv_mode_row` |
| 57 | Action | `title_mode_help` | — | — | `OpenModeHelp` | `kumo_adv_mode_help_row` |
| 58 | Switch | `title_root_mode_enabled` | `summary_root_mode_enabled` | `state.rootModeEnabled` | `SetRootModeEnabled(it)` | `kumo_adv_root_mode_row` |
| 59 | Switch | `title_root_lan_sharing` | `summary_root_lan_sharing` | `state.rootLanSharing` | `SetRootLanSharing(it)` | `kumo_adv_root_lan_row` |

---

## 5. Verification Checklist for AI Studio Changes

After building the UI components in AI Studio:
1. Run `python3 .github/scripts/verify_invariants.py` (must report 1:1 EN/FA string parity and EN/FA-only locales).
2. Run `./gradlew :app:testPlaystoreDebugUnitTest :app:compilePlaystoreDebugKotlin :app:assemblePlaystoreDebug`.
3. Verify in both **English (LTR)** and **Persian (RTL)** that:
   - Disabled rows clearly reduce opacity (e.g. `0.42f`) and block interaction.
   - Numeric/text edit dialogs apply `imePadding()` and remain scrollable with the soft keyboard open.
   - Password rows (`socksPassword`) mask their value when closed and provide a visibility toggle in the dialog.
   - Every collapsible section survives activity recreation via `rememberSaveable`.
