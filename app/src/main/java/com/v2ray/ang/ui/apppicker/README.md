# App Picker (`com.v2ray.ang.ui.apppicker`)

## Overview
Provides a standalone, searchable, multi-select Android application picker activity and ViewModel used to select installed network applications (plus a synthetic entry for unidentified packages) and return the selected package names to callers such as per-process routing rules.

## Interface
- `[AppPickerActivity.kt:AppPickerActivity]` — `BaseComponentActivity` hosting the app-selection screen and returning selected package names in `RESULT_OK` on `finish()`.
- `[AppPickerActivity.kt:AppPickerActivity.Companion.createIntent]` — Builds a launch `Intent` accepting optional `selectedPackages: Collection<String>` and `title: String?`.
- `[AppPickerActivity.kt:AppPickerActivity.Companion.getSelectedPackages]` — Extracts the selected `List<String>` of package names from a result `Intent`.
- `[AppPickerActivity.kt:AppPickerScreen]` — Top-level `@Composable` rendering the searchable app list, top bar actions, and overflow menu (`SelectAll`, `InvertSelection`).
- `[AppPickerViewModel.kt:AppPickerViewModel]` — `BaseViewModel` exposing `selectedPackages: StateFlow<Set<String>>`, `displayedApps: StateFlow<List<AppInfo>>`, and operations `initialize(initialSelected)`, `loadApps(context)`, `filterApps(query)`, `toggleApp(packageName)`, `selectAll()`, `invertSelection()`, and `getSelectedPackages(): List<String>`.

## Invariants
- `[AppPickerViewModel.kt:AppPickerViewModel.initialize]` runs only once (`if (initialized) return`), preventing activity recreation from overwriting in-progress selections.
- `[AppPickerViewModel.kt:AppPickerViewModel.loadApps]` prevents overlapping loads with `isAppListLoading`, reuses cached `allApps` on subsequent calls (updating only the localized label for `AppConfig.UNIDENTIFIED_PACKAGE` and re-sorting), and rethrows `CancellationException`.
- `[AppPickerViewModel.kt:AppPickerViewModel.loadApps]` always includes a synthetic `AppInfo` entry for `AppConfig.UNIDENTIFIED_PACKAGE` (`isSystemApp = false`).
- `[AppPickerViewModel.kt:AppPickerViewModel.sortApps]` sorts against `selectedSnapshot` captured at load time (initially selected apps first, then non-system apps before system apps, then locale `Collator` by `appName`), keeping list order stable while toggling items.
- `[AppPickerViewModel.kt:AppPickerViewModel.selectAll]` and `[AppPickerViewModel.kt:AppPickerViewModel.invertSelection]` apply only to currently `displayedApps`, preserving selection state of apps filtered out by search.
- `[AppPickerActivity.kt:AppPickerActivity.finish]` always calls `setResult(RESULT_OK, ...)` with `EXTRA_SELECTED_PACKAGES` sorted lexicographically via `[AppPickerViewModel.kt:AppPickerViewModel.getSelectedPackages]`.
- `[AppPickerActivity.kt:AppPickerScreen]` keys `LazyColumn` rows by `app.packageName`.

## Side Effects
- `[AppPickerViewModel.kt:AppPickerViewModel.loadApps]` queries installed network apps on `Dispatchers.IO` via `AppManagerUtil.loadNetworkAppList`, logs failures via `LogUtil.e`, and emits `toastError(R.string.toast_failure)` on error.
- `[AppPickerActivity.kt:AppPickerActivity.finish]` writes `EXTRA_SELECTED_PACKAGES` to the Activity result `Intent`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
