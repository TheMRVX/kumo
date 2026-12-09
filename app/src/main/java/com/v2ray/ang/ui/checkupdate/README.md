# Check Update (`com.v2ray.ang.ui.checkupdate`)

## Overview
Provides the update-checking UI and ViewModel allowing users to toggle pre-release update checks, view the current application and native core library versions, trigger remote update checks, and open release download URLs.

## Interface
- `[CheckUpdateActivity.kt:CheckUpdateActivity]` — `BaseComponentActivity` hosting the update screen and initiating an automatic update check on initial creation.
- `[CheckUpdateActivity.kt:CheckUpdateScreen]` — Top-level `@Composable` displaying the pre-release switch, manual check action, `VersionInfoBlock` (`BuildConfig.VERSION_NAME` + `CoreNativeManager.getLibVersion()`), and update confirmation `AlertDialog`.
- `[CheckUpdateViewModel.kt:CheckUpdateViewModel]` — `BaseViewModel` exposing `checkPreRelease: StateFlow<Boolean>`, `updateResult: StateFlow<CheckUpdateResult?>`, `showUpdateDialog: StateFlow<Boolean>`, and operations `toggleCheckPreRelease(enabled)`, `checkForUpdates()`, and `dismissUpdateDialog()`.

## Invariants
- `[CheckUpdateActivity.kt:CheckUpdateActivity.onCreate]` automatically invokes `viewModel.checkForUpdates()` only when `savedInstanceState == null` to avoid duplicate checks across configuration changes.
- `[CheckUpdateViewModel.kt:CheckUpdateViewModel.checkForUpdates]` sets `_updateResult` and opens `_showUpdateDialog` only when `result.hasUpdate` is `true`; otherwise it emits `toastSuccess(R.string.update_already_latest_version)`.
- `[CheckUpdateActivity.kt:CheckUpdateScreen]` displays the update `AlertDialog` only when both `showUpdateDialog` is `true` and `updateResult != null`.

## Side Effects
- `[CheckUpdateViewModel.kt:CheckUpdateViewModel.toggleCheckPreRelease]` persists `AppConfig.PREF_CHECK_UPDATE_PRE_RELEASE` to MMKV via `MmkvManager.encodeSettings`.
- `[CheckUpdateViewModel.kt:CheckUpdateViewModel.checkForUpdates]` performs a remote update lookup via `UpdateCheckerManager.checkForUpdate`, logs failures via `LogUtil.e`, and emits success/error toasts.
- `[CheckUpdateActivity.kt:CheckUpdateScreen]` queries the native core version via `CoreNativeManager.getLibVersion()` and opens external download links via `Utils.openUri(context, it)` when the user confirms the update dialog.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
