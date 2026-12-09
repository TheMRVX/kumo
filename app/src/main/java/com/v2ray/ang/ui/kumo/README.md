# KUMO UI

## Overview
Primary Jetpack Compose UI package for the KUMO experience, hosting the main VPN activity (`KumoMainActivity`), responsive main workspace (`KumoMainScreen`), dedicated settings (`KumoSettingsActivity`), and advanced settings placeholder (`KumoAdvancedSettingsActivity`), backed by modular child packages for components, modifiers, sheets, and theme tokens.

## Interface
- `[KumoMainActivity.kt:KumoMainActivity]`: Main `HelperBaseComponentActivity` hosting `MainViewModel`, splash/language onboarding gating, VPN/notification/local-network permission orchestration, QR code import, and `LauncherManager` service control.
- `[KumoMainScreen.kt:KumoMainScreen]`: `@OptIn(ExperimentalMaterial3Api::class)` adaptive main workspace switching between a two-column expanded layout (`>= 720.dp`) and a compact `BottomSheetScaffold` with persistent pull-up server drawer and full-screen subscription view.
- `[KumoMainScreen.kt:ClipboardImportResult]` (`internal`): Sealed classification (`Empty`, `InvalidContent`, `Valid`) for clipboard import payloads.
- `[KumoMainScreen.kt:classifyClipboardContent]` (`internal`): Validates clipboard text against supported URI schemes, JSON payloads, or base64 batch tokens.
- `[KumoMainScreen.kt:resolveLanguageSwitchLabelRes]` (`internal`): Maps `isPersian` to the target alternate language switch label resource.
- `[KumoSettingsActivity.kt:KumoSettingsActivity]`: `HelperBaseComponentActivity` hosting `KumoSettingsScreen` and applying English/Persian locale selection.
- `[KumoSettingsActivity.kt:KumoSettingsScreen]`: Full-screen settings `Scaffold` with Bypass Iran routing, split tunneling, auto-connect on boot, HTTP subscription toggle, language switcher, advanced settings navigation, and localized version footer.
- `[KumoAdvancedSettingsActivity.kt:KumoAdvancedSettingsActivity]`: `HelperBaseComponentActivity` hosting `KumoAdvancedSettingsScreen`.
- `[KumoAdvancedSettingsActivity.kt:KumoAdvancedSettingsScreen]`: Full-screen advanced settings `Scaffold` displaying the current empty-state card.
- **Subdirectories**:
  - [components](./components/README.md): Reusable KUMO Compose components, telemetry/status indicators, onboarding/splash screens, bidi/usage formatters, and `KumoToastManager` / `KumoToastHost`.
  - [modifiers](./modifiers/README.md): Multi-modal interactive feedback (`appleClickable`, `kumoToggleable`) and obsidian surface (`kumoCard`) modifiers.
  - [sheets](./sheets/README.md): Settings modal sheet (`AccountSettingsSheet`), server selector sheet/workspace (`ServerSelectorSheet`, `ServerSelectorContent`), and single-subscription management screen (`KumoSubscriptionScreen`).
  - [theme](./theme/README.md): OLED obsidian color/spacing/radius/motion/layout tokens, `KumoTheme` / `LocalReducedMotion`, and bilingual English/Persian typography and digit localization utilities.

## Invariants
- `[KumoMainActivity.kt:KumoMainActivity]`: Minimizes to background via `moveTaskToBack(false)` on Back (`BackHandler` and `KeyEvent.KEYCODE_BACK`); gates `KumoMainScreen` behind `KumoLanguageOnboardingScreen` while `uiState.requiresLanguageSelection` is `true`; requests `POST_NOTIFICATIONS` once after onboarding and `ACCESS_LOCAL_NETWORK` only on `Build.VERSION.SDK_INT >= 37`.
- `[KumoMainActivity.kt:KumoMainActivity]`: Preserves non-VPN mode via `SettingsManager.isVpnMode()`, validates `resolveConnectReadiness(...)` before calling `LauncherManager.startService(this)`, suppresses background refresh after returning from VPN permission or QR scanner (`suppressNextBackgroundRefresh`), and ignores configuration changes when setting `wasBackgrounded`.
- `[KumoMainScreen.kt:KumoMainScreen]`: Switches between expanded two-column and compact pull-up drawer layouts at `KumoLayout.ExpandedBreakpoint` (`720.dp`), resolves the active server strictly by `selectedGuid`, enforces `skipHiddenState = true` on the compact bottom sheet, and collapses the expanded drawer on Back, scrim tap, top-bar tap, server selection, or `MainViewModelEvent.SmartConnectReady`.
- `[KumoMainScreen.kt:classifyClipboardContent]`: Accepts only trimmed inputs containing one of the 17 supported proxy/HTTP schemes, JSON object/array delimiters, or whitespace-stripped base64 matching `^[A-Za-z0-9+/_-]{16,}={0,2}$`.
- `[KumoSettingsActivity.kt:KumoSettingsActivity]` and `[KumoSettingsActivity.kt:KumoSettingsScreen]`: Restrict language changes to `Language.PERSIAN` or `Language.ENGLISH`, cap layout width at `KumoLayout.SheetMaxWidth`, and use single-node `kumoToggleable` rows with `Switch(onCheckedChange = null)` and `semantics(mergeDescendants = true)`.
- `[KumoAdvancedSettingsActivity.kt:KumoAdvancedSettingsScreen]`: Caps content width at `KumoLayout.SheetMaxWidth` and applies status/navigation bar insets.

## Side Effects
- `[KumoMainActivity.kt:KumoMainActivity]`: Dispatches `MainAction` commands and ping tests on `MainViewModel`, starts/stops/restarts the tunnel service through `LauncherManager`, launches VPN consent (`VpnService.prepare`), runtime permission dialogs, and QR scanner intents, and posts toasts via `KumoToastManager.show(...)`.
- `[KumoMainScreen.kt:KumoMainScreen]`: Collects lifecycle-aware `MainViewModel` state and `viewModelEvent` flows, dispatches `MainAction` mutations (including `MarkFirstRunGuideSeen` and `ConnectSelectedServer`), starts `KumoSettingsActivity`, and emits connection-readiness toasts via `KumoToastManager.show(...)`.
- `[KumoSettingsActivity.kt:KumoSettingsActivity]` and `[KumoSettingsActivity.kt:KumoSettingsScreen]`: Read/write MMKV settings (`AppConfig.PREF_LANGUAGE_ONBOARDING_COMPLETED`, `AppConfig.PREF_IS_BOOTED`, `"kumo_bypass_iran_pref"`, `AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION`), update app locale via `AppLocaleManager.setApplicationLanguage(...)`, reset routing presets via `SettingsManager.resetRoutingRulesetsFromPresets(...)`, launch `PerAppProxyActivity` and `KumoAdvancedSettingsActivity`, and finish the activity on back navigation.
- `[KumoAdvancedSettingsActivity.kt:KumoAdvancedSettingsActivity]`: Calls `finish()` on back navigation.
- Child subsystem side effects include `KumoToastManager` background coroutine timers (`./components/README.md`), `AccountSettingsSheet` / `KumoSubscriptionScreen` MMKV, routing preset, and `ClipboardManager` operations (`./sheets/README.md`), and `KumoTheme` system bar appearance and font-cache initialization (`./theme/README.md`).

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
