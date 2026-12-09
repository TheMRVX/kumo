# Backup & Restore (`com.v2ray.ang.ui.backup`)

## Overview
Implements full MMKV configuration backup, ZIP sharing, local Storage Access Framework (SAF) export/import, WebDAV backup/restore, WebDAV credential configuration, and orphaned server-profile storage cleanup.

## Interface
- `[BackupActivity.kt:BackupLocation]` — Enum (`Local`, `WebDav`) identifying supported backup and restore destinations with `@StringRes val labelRes`.
- `[BackupActivity.kt:BackupActivity]` — `HelperBaseComponentActivity` coordinating SAF document creation/selection, `FileProvider` ZIP sharing, lifecycle-scoped event observation, and post-restore app re-initialization.
- `[BackupActivity.kt:BackupScreen]` — Top-level `@Composable` presenting backup, share, restore, profile cleanup, and WebDAV configuration items along with selection, confirmation, and input dialogs.
- `[BackupViewModel.kt:BackupViewModel]` — `BaseViewModel` exposing `webDavConfig: StateFlow<WebDavConfig?>`, sealed `BackupViewModelEvent` (`ShareFile`, `ExportLocal`, `RestoreSuccess`), and operations `saveWebDavConfig(config)`, `cleanupProfileStorage()`, `shareBackup(cacheDir, appName)`, `prepareBackupForUri(cacheDir, appName, targetUri)`, `restoreConfiguration(cacheDir, zipFile)`, `backupViaWebDav(cacheDir, appName)`, and `restoreViaWebDav(cacheDir)`.

## Invariants
- `[BackupViewModel.kt:BackupViewModel.backupViaWebDav]` and `[BackupViewModel.kt:BackupViewModel.restoreViaWebDav]` require a non-null `webDavConfig` with non-empty `baseUrl`; otherwise they abort early and emit `toastError(R.string.title_webdav_config_setting_unknown)`.
- `[BackupActivity.kt:WebDavInputDialog]` trims `baseUrl`, `username` (converting empty to `null`), and `remoteBasePath` (defaulting empty to `AppConfig.WEBDAV_BACKUP_DIR`), while preserving `password` verbatim.
- `[BackupViewModel.kt:BackupViewModel.backupConfigurationToCache]` reports failure (`Pair(false, "")`) whenever `MMKV.backupAllToDirectory` returns `<= 0` or `ZipUtil.zipFromFolder` returns `false`.
- `[BackupViewModel.kt:BackupViewModel.performRestore]` deletes its temporary `restore_<nanoTime>` extraction directory in a `finally` block; `[BackupViewModel.kt:BackupViewModel.backupViaWebDav]` and `[BackupViewModel.kt:BackupViewModel.restoreViaWebDav]` delete temporary cache ZIP files in `finally` blocks.
- `[BackupActivity.kt:BackupActivity.observeViewModel]` collects `viewModel.viewModelEvent` inside `repeatOnLifecycle(Lifecycle.State.STARTED)`.

## Side Effects
- `[BackupViewModel.kt:BackupViewModel.saveWebDavConfig]` persists `WebDavConfig` to MMKV via `MmkvManager.encodeWebDavConfig` and shows a success toast.
- `[BackupViewModel.kt:BackupViewModel.cleanupProfileStorage]` deletes orphaned profiles on `Dispatchers.IO` via `MmkvManager.removeOrphanedServerProfiles()`, logs exceptions via `LogUtil.e`, and displays status toasts.
- `[BackupViewModel.kt:BackupViewModel.backupConfigurationToCache]` dumps all MMKV stores into `cacheDir` via `MMKV.backupAllToDirectory` and archives them via `ZipUtil.zipFromFolder`.
- `[BackupViewModel.kt:BackupViewModel.performRestore]` extracts a ZIP into `cacheDir`, restores all MMKV stores on `Dispatchers.IO` via `MMKV.restoreAllFromDirectory`, sets `SettingsChangeManager.makeSetupGroupTab()` and `SettingsChangeManager.makeRestartService()`, and triggers `SettingsManager.initApp` upon `RestoreSuccess` in `[BackupActivity.kt:BackupActivity.observeViewModel]`.
- `[BackupViewModel.kt:BackupViewModel.backupViaWebDav]` and `[BackupViewModel.kt:BackupViewModel.restoreViaWebDav]` initialize `WebDavManager` and perform network upload/download of `AppConfig.WEBDAV_BACKUP_FILE_NAME`, logging errors via `LogUtil.e`.
- `[BackupActivity.kt:BackupActivity.handleShareFile]` creates a `FileProvider` URI (`BuildConfig.APPLICATION_ID + ".cache"`) and launches an `Intent.ACTION_SEND` chooser.
- `[BackupActivity.kt:BackupActivity.handleExportLocal]` and `[BackupActivity.kt:BackupActivity.restoreViaLocal]` read/write SAF `Uri` streams through `contentResolver` and copy/delete temporary files in `cacheDir`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
