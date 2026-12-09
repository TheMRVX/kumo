# KUMO UI Components

## Overview
Reusable Jetpack Compose UI components, formatting helpers, and the process-wide in-app toast host/manager for the KUMO experience. Covers connection controls, status/telemetry capsules, server drawer peek headers, active subscription cards, first-run onboarding/splash screens, and bidirectional/localized metric formatters.

## Interface
- `[ActiveServerCard.kt:ActiveServerCard]`: Displays the selected server card with server count or selection prompt.
- `[ActiveServerCard.kt:PingLatencyBadge]`: Renders a pill-shaped latency badge with semantic dot color and millisecond or unavailable label.
- `[ActiveSubscriptionCard.kt:ActiveSubscriptionCard]`: Renders subscription status, traffic/validity usage, compact URL, sync timestamp, action bar (use/update/copy), overflow menu, and remove confirmation dialog.
- `[ActiveSubscriptionCard.kt:formatCompactSubscriptionUrl]` (`internal`): Middle-ellipsizes long subscription URLs for compact display.
- `[ActiveSubscriptionCard.kt:ServiceUsageProgressBar]` (`internal`): Horizontal usage progress bar supporting capped and unlimited plans.
- `[AkatsukiCloudButton.kt:AkatsukiCloudButton]`: Primary circular hero toggle button with state-driven radial aura, cloud saturation, `ConnectionStatusIndicator`, and action hint.
- `[AkatsukiCloudButton.kt:resolveCloudActionHintRes]` (`internal`): Maps `ConnectionStatus` to connect/disconnect hint string resources.
- `[ConnectionStatusIndicator.kt:ConnectionStatusIndicator]`: Status pill displaying live connection state, pulsing dot or spinner, and an animated `HH:MM:SS` session timer when connected.
- `[ConnectionStatusIndicator.kt:formatConnectionDuration]` (`internal`): Formats elapsed seconds as `HH:MM:SS`.
- `[ConnectionStatusIndicator.kt:shouldShowConnectionTimer]` (`internal`): Predicate controlling timer visibility by `ConnectionStatus`.
- `[FirstRunGuideBanner.kt:FirstRunGuideBanner]`: Dismissible 3-step onboarding checklist banner (add service, select server, connect).
- `[FirstRunGuideBanner.kt:resolveFirstRunActiveStep]` (`internal`): Resolves the active onboarding step index (`0..2`).
- `[KumoLanguageOnboardingScreen.kt:KumoLanguageOnboardingScreen]`: Full-screen initial language selection screen for English and Persian with bilingual preview cards and confirm CTA.
- `[KumoLanguageOnboardingScreen.kt:resolveInitialOnboardingLanguageCode]` (`internal`): Picks initial onboarding language code from device locale.
- `[KumoLanguageOnboardingScreen.kt:resolveLanguageOnboardingContinueLabelRes]` (`internal`): Picks localized continue button label resource for the selected language.
- `[KumoSplashScreen.kt:KumoSplashScreen]`: Brief brand splash overlay that scales and fades out before invoking `onFinished`.
- `[KumoToastHost.kt:ToastType]`: Severity-ordered enum (`INFO(0)`, `SUCCESS(1)`, `WARNING(2)`, `ERROR(3)`).
- `[KumoToastHost.kt:KumoToastItem]`: Immutable toast state model (`id`, `message`, `type`, `isVisible`, `isPaused`, `durationMs`).
- `[KumoToastHost.kt:KumoToastManager]`: Singleton toast queue manager exposing `toasts: StateFlow<List<KumoToastItem>>`, `hasActiveHostOrForegroundUi()`, `tryShow()`, `show()`, `pause()`, `resume()`, `togglePause()`, and `dismiss()` (plus internal host/activity lifecycle hooks `registerHost()`, `unregisterHost()`, `onForegroundActivityEntered()`, `onForegroundActivityExited()`, and `resetForTest()`).
- `[KumoToastHost.kt:KumoToastHost]`: Top-anchored Compose overlay host collecting `KumoToastManager.toasts` and rendering dismissible/pausable toast capsules.
- `[KumoToastHost.kt:KumoToastDefaults]`, `[KumoToastHost.kt:ToastEnqueueResult]`, `[KumoToastHost.kt:resolveToastDurationMs]`, `[KumoToastHost.kt:enqueueToastWithSeverityEviction]` (`internal`): Toast duration constants and pure severity-aware queue eviction reducer.
- `[ServerDrawerPeekHeader.kt:ServerDrawerPeekHeader]`: Two-row persistent bottom-drawer peek header combining selected server status, floating add-subscription tooltip overlay, and subscription summary row.
- `[ServerDrawerPeekHeader.kt:ServiceInfoSummaryTile]`: Card wrapper around the subscription summary row for expanded (tablet/desktop) layouts.
- `[ServerDrawerPeekHeader.kt:ServerDrawerPeekContentHeight]` (`internal`): Minimum peek header height token (`160.dp`).
- `[ServiceUsageFormatter.kt:ServiceUsageDisplay]` (`internal`): Sealed usage model (`Unavailable`, `Unlimited`, `UsedOnly`, `Limited`).
- `[ServiceUsageFormatter.kt:ServiceExpiryDisplay]` (`internal`): Sealed expiry model (`Unavailable`, `Unlimited`, `Expired`, `RemainingDays`).
- `[ServiceUsageFormatter.kt:resolveServiceUsageDisplay]` (`internal`): Computes `ServiceUsageDisplay` from subscription byte counts.
- `[ServiceUsageFormatter.kt:resolveServiceExpiryDisplay]` (`internal`): Computes `ServiceExpiryDisplay` from epoch expiry seconds.
- `[ServiceUsageFormatter.kt:formatLtrIsolatedMetric]` (`internal`): Localizes digits and wraps LTR metrics in Unicode `LRI`/`PDI` markers.
- `[ServiceUsageFormatter.kt:formatBidiIsolatedName]` (`internal`): Wraps non-empty provider names in Unicode `FSI`/`PDI` markers.
- `[SubscriptionHoverTooltip.kt:SubscriptionHoverTooltip]`: Floating pill callout with downward caret pointing to the Subscription entry row.
- `[SubscriptionHoverTooltip.kt:shouldShowAddSubscriptionHoverHint]` (`internal`): Determines when to show the add-subscription hover hint.
- `[TelemetryCapsule.kt:TelemetryCapsule]`: Three-segment telemetry bar showing interactive ping/test progress, tunnel connection status, and encryption posture.
- `[TelemetryCapsule.kt:PingSegmentContent]`, `[TelemetryCapsule.kt:resolvePingSegmentContent]`, `[TelemetryCapsule.kt:resolveTelemetryConnectionLabelRes]`, `[TelemetryCapsule.kt:resolveTelemetrySecurityLabelRes]` (`internal`): Telemetry display state resolvers.
- `[TestConnectionButton.kt:TestConnectionButton]`: Animated pill button shown while connected to trigger or cancel a live latency test.
- `[TestConnectionButton.kt:resolveTestConnectionButtonLabelRes]` (`internal`): Maps `isTesting` to test/cancel label resources.

## Invariants
- `[ActiveServerCard.kt:ActiveServerCard]`: Merges descendant semantics into one `Role.Button` target (`min = 68.dp`), resolving subtitle copy from `(serverName, serverCount)` and setting decorative icon descriptions to `null`.
- `[ActiveServerCard.kt:PingLatencyBadge]`: Formats millisecond labels only for `pingMillis > 0L`, falls back to `R.string.kumo_ping_unavailable` for `<= 0L`, and highlights negative values with `KumoColor.PingBad`.
- `[ActiveSubscriptionCard.kt:formatCompactSubscriptionUrl]`: Leaves trimmed URLs untouched when `trimmed.length <= maxLength || maxLength < 12`; otherwise middle-ellipsizes with head `>= 8` and tail `>= 4`.
- `[ActiveSubscriptionCard.kt:ActiveSubscriptionCard]`: Disables overflow, select, and refresh actions while `isSyncing` is `true`, and requires confirmation via `AlertDialog` before invoking `onRemove`.
- `[ActiveSubscriptionCard.kt:ServiceUsageProgressBar]`: Clamps `progress` to `0f..1f`, enforces a minimum `0.03f` fill fraction for positive progress, highlights `>= 0.85f` capped usage in `KumoColor.PingBad`, and renders a full-width subtle indicator when `isUnlimited` is `true`.
- `[AkatsukiCloudButton.kt:resolveCloudActionHintRes]`: Maps `CONNECTED`, `CONNECTING`, and `UNREACHABLE` to disconnect hints and `DISCONNECTED` to connect hints; `[AkatsukiCloudButton.kt:AkatsukiCloudButton]` uses `snap()` specs when `LocalReducedMotion.current` is `true` and centers the cloud image via RTL-safe `absoluteOffset`.
- `[ConnectionStatusIndicator.kt:formatConnectionDuration]` and `[ConnectionStatusIndicator.kt:shouldShowConnectionTimer]`: Clamp durations to `>= 0L`, format `HH:MM:SS` in `Locale.US` inside an explicit `LayoutDirection.Ltr` scope, show the timer only when `ConnectionStatus.CONNECTED`, preserve the last active duration during exit animation, and disable pulsing/spinner/expand animations when `LocalReducedMotion.current` is `true`.
- `[FirstRunGuideBanner.kt:resolveFirstRunActiveStep]`: Strictly maps state to step `0` (`!hasServiceOrServers`), `1` (`!hasSelectedServer`), or `2` (otherwise); `[FirstRunGuideBanner.kt:FirstRunGuideBanner]` makes step 2 non-clickable in `isExpandedLayout` and step 3 non-clickable always.
- `[KumoLanguageOnboardingScreen.kt:KumoLanguageOnboardingScreen]`: Persists `selectedLanguageCode` via `rememberSaveable`, forces `LayoutDirection.Ltr` on the English card and `LayoutDirection.Rtl` on the Persian card, and bypasses `AnimatedContent` under `LocalReducedMotion.current`.
- `[KumoSplashScreen.kt:KumoSplashScreen]`: Skips splash rendering and invokes `onFinished()` immediately when `LocalReducedMotion.current` is `true`.
- `[KumoToastHost.kt:enqueueToastWithSeverityEviction]` and `[KumoToastHost.kt:KumoToastManager]`: Enforce a cap of `MAX_VISIBLE_TOASTS` (3), evict only the oldest lowest-severity visible toast with `severity <= incoming.type.severity` (never evicting higher-severity toasts for lower-severity ones), use `LONG_DURATION_MS` (5,500 ms) for `ToastType.ERROR` or `long = true`, ignore blank messages, synchronize all mutable state under `lock`, pause timers when `activeHostCount == 0` with at least `MIN_RESUME_DURATION_MS` (1,500 ms) remaining, and set `LiveRegionMode.Assertive` for `ERROR` vs `LiveRegionMode.Polite` for other types.
- `[ServerDrawerPeekHeader.kt:ServerDrawerPeekHeader]` and `[SubscriptionHoverTooltip.kt:shouldShowAddSubscriptionHoverHint]`: Display the hover tooltip only when `!hasActiveSubscription && !isDrawerExpanded`, dimming the server row to `0.30f` alpha while shown and disabling the tooltip's vertical float animation under `LocalReducedMotion.current`.
- `[ServiceUsageFormatter.kt:resolveServiceUsageDisplay]` and `[ServiceUsageFormatter.kt:resolveServiceExpiryDisplay]`: Clamp negative upload/download bytes to `0L`, treat `totalBytes <= 0L` or `expireEpochSeconds <= 0L` as unlimited, clamp capped `progress` to `0f..1f`, round positive remaining expiry up to whole days (`>= 1L`), and wrap metrics/names with `LRI`/`PDI` and `FSI`/`PDI` bidi isolates.
- `[TelemetryCapsule.kt:resolvePingSegmentContent]` and `[TelemetryCapsule.kt:resolveTelemetrySecurityLabelRes]`: Prioritize active testing over cached latency, show `Placeholder` when `!isRunning`, report encrypted status only for `ConnectionStatus.CONNECTED`, and replace spinners/fade durations when `LocalReducedMotion.current` is `true`.
- `[TestConnectionButton.kt:TestConnectionButton]`: Disables enter/exit/color animations when `LocalReducedMotion.current` is `true` and preserves `KumoLayout.MinTouchTarget` height.

## Side Effects
- `[KumoSplashScreen.kt:KumoSplashScreen]`: Launches a `LaunchedEffect(reducedMotion)` coroutine that delays `KumoMotion.SplashMs` before invoking `onFinished()`.
- `[KumoToastHost.kt:KumoToastManager]`: Mutates process-wide `MutableStateFlow` state (`_toasts`), launches and cancels coroutine jobs on `CoroutineScope(Dispatchers.Default + SupervisorJob())` for auto-dismiss and post-exit removal (`KumoMotion.StandardMs + 40L`), and reads `System.currentTimeMillis()`.
- `[KumoToastHost.kt:KumoToastHost]`: Registers and unregisters an active toast host in `KumoToastManager` via `DisposableEffect(Unit)`.
- `[ServiceUsageFormatter.kt:resolveServiceExpiryDisplay]`: Reads `System.currentTimeMillis()` when called with its default `nowEpochSeconds` parameter.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
