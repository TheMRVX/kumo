# Per-App Proxy (`com.v2ray.ang.ui.perappproxy`)

## Overview
Provides the Kumo-themed per-app proxy configuration screen and ViewModel for enabling per-app VPN routing, toggling bypass mode, searching and selecting installed network apps (with async icon loading via Coil), auto-selecting curated proxy apps, and importing/exporting selections via clipboard.

## Interface
- `[PerAppProxyActivity.kt:PerAppProxyActivity]` — `BaseComponentActivity` hosting `PerAppProxyScreen` inside `KumoTheme` and wiring clipboard import/export and auto-selection actions.
- `[PerAppProxyActivity.kt:PerAppProxyScreen]` — Top-level `@Composable` with responsive compact/expanded layout (`KumoLayout.ExpandedBreakpoint`), master enable/bypass controls, searchable app list, overflow menu (`SelectAll`, `InvertSelection`, `SelectProxyApps`, `ImportSelection`, `ExportSelection`), and info dialog.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel]` — `BaseViewModel` exposing `blacklist: StateFlow<Set<String>>`, `displayedApps: StateFlow<List<AppInfo>>`, `perAppProxyEnabled: StateFlow<Boolean>`, `bypassApps: StateFlow<Boolean>`, and operations `toggle(packageName)`, `setPerAppProxyEnabled(enabled)`, `setBypassAppsEnabled(enabled)`, `loadApps(context)`, `filterApps(query)`, `selectAll()`, `invertSelection()`, `selectProxyAppAuto(context)`, `importProxyApp(content, context)`, and `exportProxyApp(): String`.

## Invariants
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.loadApps]` loads the installed network app list at most once (`if (appsAll != null || isAppListLoading) return`) and rethrows `CancellationException`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.sortApps]` orders apps with selected packages first, then user apps before system apps, then locale `Collator` by `appName`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.selectAll]` toggles only currently `displayedApps`: if all displayed apps are already selected, it deselects them; otherwise it selects them while preserving selections outside the filter.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.invertSelection]` inverts selection strictly within currently `displayedApps` via `AppSelection.invert`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.applyProxyAppList]` requires `appsAll != null` before mutating the selection and falls back to the bundled asset `"proxy_package_name"` if `content` is empty.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.exportProxyApp]` formats the export string with `_bypassApps.value` on the first line followed by one selected package name per line (`System.lineSeparator()`).
- `[PerAppProxyActivity.kt:PerAppProxyScreen]` keys `LazyColumn` rows by `app.packageName`.

## Side Effects
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.replaceBlacklist]`, `setPerAppProxyEnabled`, and `setBypassAppsEnabled` persist `AppConfig.PREF_PER_APP_PROXY_SET`, `AppConfig.PREF_PER_APP_PROXY`, and `AppConfig.PREF_BYPASS_APPS` to MMKV via `MmkvManager.encodeSettings`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.toggle]` and `enablePerAppProxyAndRestart` (called by `selectAll`, `invertSelection`, `selectProxyAppAuto`, and `importProxyApp`) flag `SettingsChangeManager.makeRestartService()`, and bulk actions also enable `AppConfig.PREF_PER_APP_PROXY`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.loadApps]` queries installed network apps on `Dispatchers.IO` via `AppManagerUtil.loadNetworkAppList` and logs failures via `LogUtil.e`.
- `[PerAppProxyViewModel.kt:PerAppProxyViewModel.selectProxyAppAuto]` performs HTTP GET requests on `Dispatchers.IO` to `AppConfig.ANDROID_PACKAGE_NAME_LIST_URL` (direct first, then retrying via local HTTP proxy credentials/port from `SettingsManager`) and falls back to reading asset `"proxy_package_name"` via `Utils.readTextFromAssets`.
- `[PerAppProxyActivity.kt:PerAppProxyActivity.ScreenContent]` reads/writes the system clipboard via `Utils.getClipboard` / `Utils.setClipboard` and displays a success toast on export.
- `[PerAppProxyActivity.kt:KumoAppItem]` asynchronously fetches application icons through Coil `AsyncImage` and `AppIconFetcher.Factory`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
