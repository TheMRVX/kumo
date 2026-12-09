# KUMO UI Sheets

## Overview
Modal bottom sheets and full-screen management overlays for the KUMO UI, covering application settings (`AccountSettingsSheet`), server selection and latency testing (`ServerSelectorSheet` / `ServerSelectorContent`), and single-subscription management (`KumoSubscriptionScreen`).

## Interface
- `[AccountSettingsSheet.kt:AccountSettingsSheet]`: `@OptIn(ExperimentalMaterial3Api::class)` modal bottom sheet presenting Bypass Iran routing toggle, split tunneling launcher, auto-connect on boot toggle, HTTP subscription toggle, language switcher, advanced settings launcher, and app version footer.
- `[AccountSettingsSheet.kt:resolveActiveLanguageSubtitleRes]` (`internal`): Maps `isPersian` to the localized active language subtitle string resource.
- `[ServerSelectorSheet.kt:ServerSelectorSheet]`: `@OptIn(ExperimentalMaterial3Api::class)` modal bottom sheet wrapping `ServerSelectorContent` with auto-dismiss on server selection or add-subscription navigation.
- `[ServerSelectorSheet.kt:ServerSelectorContent]`: Reusable server list workspace (used in mobile pull-up drawer and expanded tablet/desktop side panel) featuring server update, ping-all/cancel, Smart Connect card, empty state CTA, and `LazyColumn` server rows.
- `[ServerSelectorSheet.kt:ServerRowTrailingState]` (`internal`): Enum (`TESTING`, `LATENCY`, `NONE`) representing per-row status slot state.
- `[ServerSelectorSheet.kt:resolveServerRowTrailingState]` (`internal`): Resolves `ServerRowTrailingState` from `(isServerTesting, pingMillis)`.
- `[ServiceAccountSheet.kt:KumoSubscriptionScreen]`: Full-screen `Scaffold` for viewing, refreshing, copying, removing, or replacing the single active subscription via manual URL input, clipboard paste, or QR scan.
- `[ServiceAccountSheet.kt:shouldShowSubscriptionSaveButton]` (`internal`): Returns `true` when `inputToken` is non-blank.

## Invariants
- `[AccountSettingsSheet.kt:AccountSettingsSheet]`: Constrains modal sheet width to `KumoLayout.SheetMaxWidth`, wraps content in a vertically scrollable `Column` with `imePadding()` and `navigationBarsPadding()`, switches language strictly between `Language.ENGLISH.code` and `Language.PERSIAN.code`, and uses row-level `kumoToggleable` with `Switch(onCheckedChange = null)` and `semantics(mergeDescendants = true)` so each switch row exposes one semantic node.
- `[ServerSelectorSheet.kt:ServerSelectorContent]`: Keys `LazyColumn` items strictly by `server.guid`, disables Smart Connect when `servers.isEmpty()`, disables the update button while `isSubscriptionSyncing` is `true`, and isolates server names (`formatBidiIsolatedName`) and positive ping metrics (`formatLtrIsolatedMetric`).
- `[ServerSelectorSheet.kt:resolveServerRowTrailingState]`: Maps `isServerTesting == true` to `TESTING`, `pingMillis != 0L` to `LATENCY`, and `0L` to `NONE`; each server row keeps a fixed `54.dp` height and `14.dp` status slot, replaces spinners with a static dot under `LocalReducedMotion.current`, and exposes `Role.RadioButton` with `selected` semantics.
- `[ServerSelectorSheet.kt:ServerSelectorSheet]`: Invokes `onDismissRequest()` immediately after `onSelectServer(guid)` and before invoking `onAddSubscriptionClick()`.
- `[ServiceAccountSheet.kt:KumoSubscriptionScreen]`: Intercepts system Back via `BackHandler(onBack = onNavigateBack)`, preserves `inputToken` and `inputError` across recreation with `rememberSaveable`, renders at most one `ActiveSubscriptionCard`, disables submit/paste/QR actions while `isSyncing` is `true`, and applies `padding(innerPadding)`, `consumeWindowInsets(innerPadding)`, `imePadding()`, and `navigationBarsPadding()` around its scrollable form.
- `[ServiceAccountSheet.kt:KumoSubscriptionScreen]`: Rejects trimmed subscription inputs shorter than 4 chars, space-containing non-URI strings, unsafe URI schemes (`javascript:`, `file:`, `data:`), and plaintext HTTP subscription URLs (`Utils.isHttpSubscriptionUrl`) unless `AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION` is enabled in `MmkvManager`.

## Side Effects
- `[AccountSettingsSheet.kt:AccountSettingsSheet]`: Reads and writes MMKV preferences via `MmkvManager.decodeSettingsBool` / `MmkvManager.encodeSettings` (`AppConfig.PREF_IS_BOOTED`, `"kumo_bypass_iran_pref"`, `AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION`), resets routing rulesets via `SettingsManager.resetRoutingRulesetsFromPresets(context, targetPreset)`, and launches `PerAppProxyActivity` and `KumoAdvancedSettingsActivity` via `context.startActivity(...)`.
- `[ServiceAccountSheet.kt:KumoSubscriptionScreen]`: Reads `AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION` from `MmkvManager.decodeSettingsBool`, reads/writes Android `ClipboardManager` (`Context.CLIPBOARD_SERVICE`) for paste and copy-link actions, and emits in-app toast notifications via `KumoToastManager.show(...)`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
