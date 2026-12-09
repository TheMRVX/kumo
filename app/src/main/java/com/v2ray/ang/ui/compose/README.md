# ui/compose

## Overview
Shared Jetpack Compose Material 3 theme engine, semantic color tokens, top bars, dialogs, form inputs, dropdown menu builders, fading scrollbar modifiers, preference rows, reorderable item wrappers, and snackbar/toast compatibility bridge used across app screens.

## Interface
- `[Theme.kt:ThemeManager]` — singleton exposing `themeMode: StateFlow<String>`, `dynamicColorEnabled: StateFlow<Boolean>`, `setThemeMode(mode: String)`, `setDynamicColorEnabled(enabled: Boolean)`, and `refresh()`.
- `[Theme.kt:AppTheme]`, `[Theme.kt:resolveDarkTheme]`, `[Theme.kt:LocalDarkTheme]` — root Compose theme composable applying `MaterialTheme` (dynamic Material You on Android 12+ when enabled, otherwise `DarkColor`/`LightColor`), providing `LocalDarkTheme`, `LocalReducedMotion`, `LocalKumoTextStyles`, and `LocalAppSnackbar`, and overlaying `KumoToastHost()`.
- `[Theme.kt:colorPing]`, `[Theme.kt:colorPingRed]`, `[Theme.kt:colorConfigType]`, `[Theme.kt:colorFabActive]`, `[Theme.kt:colorFabInactiveLight]`, `[Theme.kt:colorFabInactiveDark]`, `[Theme.kt:dividerColorLight]`, `[Theme.kt:dividerColorDark]`, `[Theme.kt:toastNormalBgLight]`, `[Theme.kt:toastNormalBgDark]`, `[Theme.kt:toastSuccessBg]`, `[Theme.kt:toastErrorBg]`, `[Theme.kt:toastInfoBg]`, `[Theme.kt:toastIconCircleBg]`, `[Theme.kt:toastTextColor]` — shared semantic and toast color tokens.
- `[Components.kt:AppTopBar]` — Material 3 `TopAppBar` with animated `LinearProgressIndicator` loading bar and inline search mode (`SearchInputField`).
- `[Components.kt:AppListItem]` — clickable app selection row rendering an icon (via Coil `AsyncImage` and `AppIconFetcher`), app name, package name, and `Checkbox`.
- `[Components.kt:ItemDivider]`, `[Components.kt:AppDivider]` — light/dark-aware `HorizontalDivider` composables.
- `[Components.kt:NavigationBarsSpacer]`, `[Components.kt:NavigationBarsBottomPadding]` — navigation-bar window inset padding helpers.
- `[Components.kt:VersionInfoBlock]` — centered version text and optional app ID footer composable.
- `[Components.kt:reorderableDragHandle]`, `[Components.kt:ReorderableListItem]`, `[Components.kt:ReorderableGridItem]` — long-press drag handle modifier and elevation-animated wrappers for `sh.calvin.reorderable`.
- `[Dialog.kt:ConfirmDialog]`, `[Dialog.kt:DeleteConfirmDialog]`, `[Dialog.kt:InputField]`, `[Dialog.kt:InputDialog]`, `[Dialog.kt:QRCodeDialog]`, `[Dialog.kt:SelectListDialog]` — reusable Material 3 alert dialogs for confirmation, deletion, multi-field input, QR bitmap display, and single-choice/action list selection.
- `[FormFields.kt:FormTextField]`, `[FormFields.kt:FormDropdownField]` — reusable outlined text field and exposed dropdown menu field (supporting read-only and editable modes).
- `[Menu.kt:AppDropdownMenuItems]` — generic helper rendering localized `DropdownMenuItem` lists.
- `[Scrollbar.kt:ScrollbarConfig]`, `[Scrollbar.kt:verticalScrollbar]` (overloads for `ScrollState`, `LazyListState`, `LazyGridState`), `[Scrollbar.kt:horizontalScrollbar]` (`ScrollState`) — fading overlay scrollbar `Modifier` extensions.
- `[SettingsItem.kt:PreferenceGroupHeader]`, `[SettingsItem.kt:CollapsiblePreferenceGroupHeader]`, `[SettingsItem.kt:SettingsEditItem]`, `[SettingsItem.kt:SettingsListItem]`, `[SettingsItem.kt:SettingsMenuItem]`, `[SettingsItem.kt:SettingsSwitchItem]` — preference screen section headers and interactive setting rows.
- `[SnackBar.kt:ToastType]`, `[SnackBar.kt:AppSnackbarMessage]`, `[SnackBar.kt:AppSnackbarManager]`, `[SnackBar.kt:AppSnackbarController]`, `[SnackBar.kt:LocalAppSnackbar]`, `[SnackBar.kt:rememberAppSnackbarController]`, `[SnackBar.kt:AppSnackbarHost]` — compatibility facade forwarding snackbar requests to `KumoToastManager` and `KumoToastHost`.

## Invariants
- `[SnackBar.kt:LocalAppSnackbar]` — accessing `LocalAppSnackbar.current` throws `IllegalStateException` unless composed inside `AppTheme` (or an explicit provider).
- `[Theme.kt:AppTheme]` — dynamic color schemes (`dynamicDarkColorScheme` / `dynamicLightColorScheme`) are only invoked when `dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`.
- `[Theme.kt:resolveDarkTheme]` — `themeMode == "1"` resolves to light, `"2"` resolves to dark, and all other values (default `"0"`) follow `isSystemInDarkTheme()`.
- `[Dialog.kt:QRCodeDialog]` — returns early without showing a dialog when `bitmap == null`.
- `[Dialog.kt:ConfirmDialog]` — requests initial focus on the dismiss button when `dismissText != null`, otherwise on the confirm button; confirming invokes both `onConfirm()` and `onDismiss()`.
- `[FormFields.kt:FormDropdownField]` — ignores expansion changes when `enabled == false`; non-editable dropdowns keep `readOnly = true`, hide the software keyboard on focus/expansion, and clear focus on option selection.
- `[Scrollbar.kt:rememberScrollbarAlpha]` / `[Scrollbar.kt:calculateThumb]` — scrollbar alpha is forced to `0f` whenever the lifecycle state is not `Lifecycle.State.RESUMED`, and no thumb is drawn when `viewport <= 0f || contentLength <= viewport`.
- `[SettingsItem.kt:SettingsEditItem]` — masks non-empty row summaries as `"******"` when `isPassword = true` (while editing inside `InputDialog` uses `VisualTransformation.None`).
- `[SettingsItem.kt:SettingsListItem]` — pairs `entries` and `values` via `zip` and falls back to `options.firstOrNull()` if `selectedValue` is not found.

## Side Effects
- `[Theme.kt:ThemeManager]` — reads `PREF_UI_MODE_NIGHT` and `PREF_DYNAMIC_COLOR` from `MmkvManager` on initialization and `refresh()`, and persists updates to `MmkvManager` in `setThemeMode` and `setDynamicColorEnabled`.
- `[Theme.kt:AppTheme]` — runs a Compose `SideEffect` (outside edit mode) mutating `WindowCompat.getInsetsController(window, view)` to set `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars`.
- `[Components.kt:AppTopBar]` (`SearchInputField`) — requests focus via `LaunchedEffect` when entering search mode.
- `[Components.kt:AppListItem]` — asynchronously fetches app icons through Coil (`AppIconFetcher`) when `icon == null`.
- `[Components.kt:reorderableDragHandle]` — triggers `HapticFeedbackType.GestureThresholdActivate` when drag starts.
- `[FormFields.kt:FormDropdownField]` — hides the software keyboard via `LocalSoftwareKeyboardController` and clears focus via `LocalFocusManager`.
- `[SnackBar.kt:AppSnackbarManager]` / `[SnackBar.kt:AppSnackbarController]` — mutates global toast queue state by forwarding calls to `KumoToastManager.tryShow` / `KumoToastManager.show`.
- `[Scrollbar.kt:rememberScrollbarAlpha]` — launches a coroutine observing scroll position with `snapshotFlow`, delaying `fadeOutDurationMs` and animating scrollbar alpha back to `0f`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
