# App Shortcuts & Tasker Plugin (`com.v2ray.ang.ui.shortcut`)

## Overview
Provides Android launcher shortcut activities for one-tap QR scanning and service start/stop/toggle actions, along with the Tasker automation plugin configuration activity for selecting a start/stop action and target server GUID.

## Interface
- `[ScScannerActivity.kt:ScScannerActivity]` — `HelperBaseComponentActivity` shortcut that immediately launches the QR code scanner to batch-import server/subscription configs.
- `[ScStartActivity.kt:ScStartActivity]` — Headless `BaseComponentActivity` shortcut that backgrounds its task, starts the core service if stopped, and finishes.
- `[ScStopActivity.kt:ScStopActivity]` — Headless `BaseComponentActivity` shortcut that backgrounds its task, stops the core service if running, and finishes.
- `[ScSwitchActivity.kt:ScSwitchActivity]` — Headless `BaseComponentActivity` shortcut that backgrounds its task, toggles the core service running state, and finishes.
- `[TaskerActivity.kt:TaskerItem]` — Data class `(val label: String, val guid: String)` representing a selectable server profile or default entry.
- `[TaskerActivity.kt:TaskerActivity]` — `BaseComponentActivity` configuring a Tasker plugin action (`TASKER_EXTRA_BUNDLE`, `TASKER_EXTRA_BUNDLE_SWITCH`, `TASKER_EXTRA_BUNDLE_GUID`, and `TASKER_EXTRA_STRING_BLURB`).
- `[TaskerActivity.kt:TaskerScreen]` — Top-level `@Composable` displaying the start-service toggle and radio-button server list.

## Invariants
- `[ScStartActivity.kt:ScStartActivity]`, `[ScStopActivity.kt:ScStopActivity]`, and `[ScSwitchActivity.kt:ScSwitchActivity]` always call `moveTaskToBack(true)` before invoking service controls and always call `finish()` inside `LaunchedEffect(Unit)`.
- `[ScStartActivity.kt:ScStartActivity]` invokes `LauncherManager.startServiceFromToggle` only when `!CoreServiceManager.isRunning()`; `[ScStopActivity.kt:ScStopActivity]` invokes `LauncherManager.stopService` only when `CoreServiceManager.isRunning()`.
- `[TaskerActivity.kt:TaskerActivity.onCreate]` always inserts `TaskerItem(label = "Default", guid = AppConfig.TASKER_DEFAULT_GUID)` as the first item ahead of all decoded MMKV server configs.
- `[TaskerActivity.kt:TaskerActivity.confirmFinish]` aborts without setting a result when `selectedPosition.value < 0`; otherwise it returns `RESULT_OK` with `AppConfig.TASKER_EXTRA_BUNDLE` and `AppConfig.TASKER_EXTRA_STRING_BLURB`.
- `[TaskerActivity.kt:TaskerScreen]` keys `LazyColumn` rows by `item.guid`.

## Side Effects
- `[ScScannerActivity.kt:ScScannerActivity.importQRcode]` launches the QR code scanner, writes imported configurations via `AngConfigManager.importBatchConfig(scanResult, "", false)`, shows success/error toasts, launches `MainActivity` when a scan result is present, and finishes.
- `[ScStartActivity.kt:ScStartActivity]`, `[ScStopActivity.kt:ScStopActivity]`, and `[ScSwitchActivity.kt:ScSwitchActivity]` read `CoreServiceManager.isRunning()` and start/stop the VPN/proxy service through `LauncherManager`.
- `[TaskerActivity.kt:TaskerActivity]` reads server GUIDs and configs from MMKV (`MmkvManager.decodeAllServerList`, `MmkvManager.decodeServerConfig`), logs initialization errors via `LogUtil.e`, and writes the Tasker result bundle via `setResult(RESULT_OK, intent)`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
