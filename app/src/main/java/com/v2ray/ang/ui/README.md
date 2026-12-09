# ui

## Overview
Jetpack Compose presentation layer for KUMO / v2rayNG. Hosts top-level standalone activities (`AboutActivity`, `ScannerActivity`, `UrlSchemeActivity`), shared app-selection helpers (`AppSelection`), and 15 feature and shared UI subpackages covering the KUMO main experience, classic server list, protocol editors, settings, routing, subscriptions, backups, user assets, shortcuts, and shared Compose primitives.

## Interface
- `[AboutActivity.kt:AboutActivity]`: Activity extending `BaseComponentActivity` displaying app/core version info, links, and embedded OSS licenses (`[AboutActivity.kt:AboutScreen]`).
- `[AppSelection.kt:AppSelection]`: Internal pure app-selection helper exposing `invert(currentSelection, packageNames)` and `fromProxyList(packageNames, proxyAppList, bypassApps, forceGoogleApps)`.
- `[ScannerActivity.kt:ScannerActivity]`: CameraX + ZXing QR scanner activity extending `HelperBaseComponentActivity`, with `[ScannerActivity.kt:ScannerUiState]`, `[ScannerActivity.kt:ScannerScreen]`, `[ScannerActivity.kt:ScannerOverlay]`, `[ScannerActivity.kt:CameraXPreview]`, and internal `[ScannerActivity.kt:createYPlaneLuminanceSource]`.
- `[UrlSchemeActivity.kt:UrlSchemeActivity]`: Deep-link and share-intent trampoline activity handling `ACTION_SEND` (`text/plain`) and `ACTION_VIEW` (`install-config`, `install-sub`) imports before launching `MainActivity`.
- [apppicker](./apppicker/README.md): Searchable multi-select Android app picker returning selected package names (including `AppConfig.UNIDENTIFIED_PACKAGE`).
- [backup](./backup/README.md): MMKV configuration backup/restore via ZIP share, local SAF export/import, WebDAV sync, and orphan profile cleanup.
- [base](./base/README.md): Shared `BaseComponentActivity`, `HelperBaseComponentActivity`, `BaseViewModel`, and `ViewModelEvent` contracts.
- [checkupdate](./checkupdate/README.md): Update checker UI and ViewModel managing pre-release toggle, remote release checks, and download links.
- [compose](./compose/README.md): Shared Material 3 theme engine (`ThemeManager`, `AppTheme`), dialogs, form fields, preference rows, fading scrollbars, and snackbar-to-KumoToast facade.
- [kumo](./kumo/README.md): Primary KUMO Compose UI (`KumoMainActivity`, `KumoMainScreen`, `KumoSettingsActivity`, `KumoAdvancedSettingsActivity`) and its `components`, `modifiers`, `sheets`, and `theme` subpackages.
- [logcat](./logcat/README.md): Runtime logcat capture, substring filtering, clipboard copy, file sharing, and buffer clearing.
- [main](./main/README.md): Classic server-list `MainActivity`, `MainViewModel`, `MainRepository`, group tabs, reorderable pager, Smart Connect probing, and import/share menus.
- [perappproxy](./perappproxy/README.md): Per-app proxy selection screen supporting bypass mode, curated auto-selection, and clipboard import/export.
- [routing](./routing/README.md): Domain strategy selector, reorderable Xray routing ruleset list, preset/clipboard/QR import-export, and rule editor.
- [server](./server/README.md): Protocol-specific profile editor activities for all `EConfigType` protocols plus custom JSON, policy group, and proxy chain editors.
- [settings](./settings/README.md): Collapsible application preferences screen covering UI, VPN, Core, Mux, Fragment, Observatory, Advanced, and run-mode settings.
- [shortcut](./shortcut/README.md): Launcher shortcut activities (`ScScannerActivity`, `ScStartActivity`, `ScStopActivity`, `ScSwitchActivity`) and Tasker automation plugin configuration (`TaskerActivity`).
- [subscription](./subscription/README.md): Subscription list, drag-to-reorder, create/edit/delete form, QR/clipboard sharing, and foreground/background updates.
- [userasset](./userasset/README.md): Geo-file source selection and custom/built-in user asset import, URL editing, deletion, and downloads.

## Invariants
- `[AboutActivity.kt:AboutScreen]`: Formats version text as `"v${BuildConfig.VERSION_NAME} ($libVersion)"` from `CoreNativeManager.getLibVersion()` and loads OSS licenses from `"file:///android_asset/open_source_licenses.html"`.
- `[AppSelection.kt:AppSelection.invert]`: Does not mutate `currentSelection`; returns a new set toggling membership for each package in `packageNames`.
- `[AppSelection.kt:AppSelection.fromProxyList]`: Matches packages via substring check (`proxyAppList.contains(packageName)`), inverts when `bypassApps` is `true`, and under `forceGoogleApps` excludes `"com.google.android.webview"` while including other `"com.google"` prefixes (`[AppSelection.kt:AppSelection.shouldProxy]`).
- `[ScannerActivity.kt:ScannerActivity.startScan]`: Transitions `uiState` to `ScannerUiState.ACTIVE` only after `PermissionType.CAMERA` is granted; `[ScannerActivity.kt:ScannerActivity.finished]` returns scanned text via Intent extra `"SCAN_RESULT"` with `Activity.RESULT_OK`.
- `[ScannerActivity.kt:ScannerScreen]` / `[ScannerActivity.kt:ScannerOverlay]`: Renders torch control only when `isScanning && hasTorch`, disables torch on stop, clamps `scanBoxSize` to `200.dp..290.dp`, and disables laser animation when `LocalReducedMotion.current` is `true`.
- `[ScannerActivity.kt:CameraXPreview]` / `[ScannerActivity.kt:processImageProxy]` / `[ScannerActivity.kt:createYPlaneLuminanceSource]`: Binds `DEFAULT_BACK_CAMERA` at `1280x720` (`STRATEGY_KEEP_ONLY_LATEST`), invokes `onResult` at most once per session via `AtomicBoolean.compareAndSet(false, true)`, always closes `ImageProxy`, and duplicates the Y-plane `ByteBuffer` with `rowStride` as `dataWidth`.
- `[UrlSchemeActivity.kt:UrlSchemeActivity.onCreate]` / `[UrlSchemeActivity.kt:UrlSchemeActivity.parseUri]`: Accepts `ACTION_SEND` only for `"text/plain"` and `ACTION_VIEW` only for hosts `"install-config"` or `"install-sub"`, URL-decodes UTF-8 strings, and appends `"#$fragment"` only when the decoded URI has no fragment.

## Side Effects
- `[AboutActivity.kt:AboutScreen]`: Invokes `CoreNativeManager.getLibVersion()`, launches external URIs via `Utils.openUri`, and instantiates a `WebView` loading `"file:///android_asset/open_source_licenses.html"`.
- `[ScannerActivity.kt:ScannerActivity]` / `[ScannerActivity.kt:CameraXPreview]`: Requests `PermissionType.CAMERA`, opens `"image/*"` chooser and decodes bitmaps from `contentResolver`, toggles camera torch via `CameraControl.enableTorch`, allocates/shuts down a single-thread `ExecutorService`, binds/unbinds `ProcessCameraProvider`, logs errors via `LogUtil.e`, and finishes with `RESULT_OK`.
- `[UrlSchemeActivity.kt:UrlSchemeActivity]`: Logs incoming/decoded URIs via `LogUtil.i`, runs `AngConfigManager.importBatchConfig` on `Dispatchers.IO`, emits success/error toasts on `Dispatchers.Main`, starts `MainActivity`, and calls `finish()`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
