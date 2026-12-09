# Logcat Viewer (`com.v2ray.ang.ui.logcat`)

## Overview
Captures, filters, displays, copies, shares, and clears application and core runtime logcat output (`GoLog`, `AppConfig.ANG_PACKAGE`, `AndroidRuntime`, and `System.err`).

## Interface
- `[LogcatActivity.kt:LogcatActivity]` — `BaseComponentActivity` hosting the logcat viewer and exporting filtered logs as a temporary UTF-8 text file shared via `FileProvider`.
- `[LogcatActivity.kt:LogcatScreen]` — Top-level `@Composable` providing top-bar search, copy, share, clear, refresh FAB, and long-press-to-copy log rows.
- `[LogcatViewModel.kt:LogcatViewModel]` — `BaseViewModel` exposing `filteredLogs: StateFlow<List<String>>`, `logEntries: StateFlow<List<LogcatEntry>>`, and operations `loadLogcat()`, `copyLogcat()`, `clearLogcat()`, and `filter(content)`.
- `[LogcatViewModel.kt:LogcatEntry]` — Data class `(val key: String, val text: String)` representing a uniquely keyed log line for Compose lists.

## Invariants
- `[LogcatViewModel.kt:createLogcatEntries]` assigns occurrence-based keys (`"$occurrence:$line"`) counting oldest-first so duplicate lines remain valid and prepending newer entries or filtering other lines preserves existing `LazyColumn` keys.
- `[LogcatViewModel.kt:LogcatViewModel.loadLogcat]` reads output from `logcat -d -v time -s GoLog,${AppConfig.ANG_PACKAGE},AndroidRuntime,System.err` and reverses the line order so newest entries appear first.
- `[LogcatViewModel.kt:LogcatViewModel.filter]` trims the filter query (`content?.trim() ?: ""`) and performs case-sensitive substring matching (`it.contains(currentFilter)`) over `logsetsAll`.
- `[LogcatViewModel.kt:LogcatViewModel.logEntries]` maps `filteredLogs` to `LogcatEntry` off the main thread on `Dispatchers.Default` using `SharingStarted.WhileSubscribed(5_000)`.

## Side Effects
- `[LogcatViewModel.kt:LogcatViewModel.loadLogcat]` and `[LogcatViewModel.kt:LogcatViewModel.clearLogcat]` execute external `logcat` subprocesses (`-d` to dump, `-c` to clear the Android logcat ring buffer) via `Runtime.getRuntime().exec` and log `IOException` via `LogUtil.e`.
- `[LogcatViewModel.kt:LogcatViewModel.copyLogcat]` and `[LogcatActivity.kt:LogcatScreen]` (long-clicking a `LogcatItem`) write log text to the system clipboard via `Utils.setClipboard`; `copyLogcat` also displays a success toast.
- `[LogcatActivity.kt:LogcatActivity.shareLogcat]` deletes prior files in `cacheDir/shared_logs`, writes a timestamped `v2rayNG_logcat_<timestamp>.txt` file on `Dispatchers.IO`, creates a `FileProvider` URI (`"${packageName}.cache"`), and launches an `Intent.ACTION_SEND` chooser (or logs via `LogUtil.e` and shows `toastError` on failure).

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
