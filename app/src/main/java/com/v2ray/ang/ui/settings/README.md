# Application Settings (`com.v2ray.ang.ui.settings`)

## Overview
Implements the main application settings screen and ViewModel across eight collapsible preference sections (UI, VPN, Core, Mux, Fragment, Observatory, Advanced, and Mode), backed directly by MMKV preference delegates with cross-setting enablement guards, root verification, observatory input validation, and system VPN settings integration.

## Interface
- `[SettingsActivity.kt:SettingsActivity]` — `BaseComponentActivity` hosting `SettingsScreen`, refreshing system VPN settings availability on `Lifecycle.State.RESUMED`, launching `Settings.ACTION_VPN_SETTINGS`, and opening mode documentation (`AppConfig.APP_WIKI_MODE`).
- `[SettingsActivity.kt:SettingsScreen]` — Top-level `@Composable` rendering all eight collapsible preference sections and coordinating dependent preference states.
- `[SettingsViewModel.kt:SettingsViewModel]` — `BaseViewModel` exposing `systemVpnSettingsAvailable: StateFlow<Boolean>` and operations `refreshSystemVpnSettingsAvailability()`, `checkAndRequestRoot(onSuccess)`, `validateObservatoryDuration(value): String?`, and `validateObservatorySampling(value): String?`.

## Invariants
- `[SettingsActivity.kt:SettingsScreen]` disables dynamic color below Android 12 (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`) and forces `dynamicColor = false` plus `ThemeManager.setDynamicColorEnabled(false)` via `LaunchedEffect` on unsupported versions.
- `[SettingsActivity.kt:SettingsScreen]` enforces cross-preference dependencies:
  - VPN-only settings (`localDns`, `vpnBypassLan`, `vpnInterfaceAddress`, `vpnMtu`, `useHevTun`) require `mode == AppConfig.VPN`; `fakeDns` requires `isVpn && localDns`; `vpnDns` requires `isVpn && !localDns`.
  - When `isVpn && useHevTun` is active, local proxy is forced on (`localProxyForced = true`), enabling `useHevTun` automatically enables `enableLocalProxy`, and disabling `enableLocalProxy` automatically clears `appendHttpProxy`.
  - `socksPort` requires `effectiveLocalProxy && !dynamicSocksPort`; `hevTunLogLevel` and `hevTunRwTimeout` require `hevTunEnabled`; `muxXudpQuic` requires `mux && muxXudpConcurrencyInt >= 0`; mux and fragment sub-settings require their respective master toggle.
- `[SettingsActivity.kt:SettingsScreen]` gates enabling `enableRootMode` and `lanSharing` behind `RootManager.cachedRoot()` or an asynchronous `SettingsViewModel.checkAndRequestRoot` verification.
- `[SettingsViewModel.kt:SettingsViewModel.validateObservatoryDuration]` accepts only trimmed strings matching `AppConfig.OBSERVATORY_DURATION_PATTERN`, and `[SettingsViewModel.kt:SettingsViewModel.validateObservatorySampling]` accepts only trimmed positive integers (`> 0`); invalid values return `null` and trigger an error toast.

## Side Effects
- `[SettingsActivity.kt:SettingsScreen]` reads and writes preference keys directly in MMKV via `MmkvManager.rememberMmkvBool` / `rememberMmkvString`, applies locale changes via `AppLocaleManager.setApplicationLanguage`, applies theme/dynamic-color changes via `ThemeManager`, and triggers `SettingsChangeManager.makeSetupGroupTab()` when `doubleColumnDisplay` or `groupAllDisplay` changes.
- `[SettingsViewModel.kt:SettingsViewModel.refreshSystemVpnSettingsAvailability]` queries Android `PackageManager.resolveActivity` on `Dispatchers.IO` for `Settings.ACTION_VPN_SETTINGS`.
- `[SettingsViewModel.kt:SettingsViewModel.checkAndRequestRoot]` executes `RootManager.refresh()` on `Dispatchers.IO` and displays `toastError(R.string.toast_root_required)` when root access is unavailable.
- `[SettingsActivity.kt:SettingsActivity.openSystemVpnSettings]` launches `Settings.ACTION_VPN_SETTINGS` (catching `ActivityNotFoundException` and `SecurityException`, logging via `LogUtil.e`, and displaying `toastError`), and `onModeHelpClicked` opens `AppConfig.APP_WIKI_MODE` via `Utils.openUri`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
