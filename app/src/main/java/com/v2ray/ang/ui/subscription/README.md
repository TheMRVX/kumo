# Subscription Management (`com.v2ray.ang.ui.subscription`)

## Overview
Manages subscription groups: listing, drag-to-reorder prioritization, enabling/disabling, creating/editing/deleting subscription entries, sharing subscription URLs via QR code or clipboard, and triggering foreground or background-service subscription updates.

## Interface
- `[SubSettingActivity.kt:SubSettingActivity]` — `BaseComponentActivity` hosting the reorderable subscription list, share/edit/delete actions, and batch update dialog.
- `[SubSettingActivity.kt:SubSettingScreen]` — Top-level `@Composable` rendering subscription cards, share action selector, QR code dialog, delete confirmation dialog, and update preferences dialog.
- `[SubEditActivity.kt:SubEditActivity]` — `BaseComponentActivity` for creating, editing, or deleting a `SubscriptionItem` identified by the `"subId"` intent extra.
- `[SubEditActivity.kt:SubEditScreen]` — Top-level `@Composable` form for editing subscription settings (`remarks`, `url`, `userAgent`, `requestHeaders`, `filter`, `enabled`, `autoUpdate`, `updateInterval`, `allowInsecureUrl`, `prevProfile`, `nextProfile`) with validation and delete confirmation.
- `[SubscriptionsViewModel.kt:SubscriptionsViewModel]` — `BaseViewModel` exposing `subsFlow: StateFlow<List<SubscriptionCache>>` and operations `getAll(): List<SubscriptionCache>`, `reload()`, `remove(subId): Boolean`, `update(subId, item)`, `move(fromPosition, toPosition)`, `updateSubscriptions()`, `updateSubscriptionsOnly()`, and `updateSubscriptionsMore()` (plus internal QR helpers `qrCode`, `shareQRCode(url)`, and `dismissQRCode()`).

## Invariants
- `[SubEditActivity.kt:SubEditActivity.saveServer]` and `[SubEditActivity.kt:SubEditScreen]` enforce validation before persisting: `remarks` must be non-blank; non-empty `url` must satisfy `Utils.isValidUrl(url)` and either `Utils.isValidSubUrl(url)` or `allowInsecureUrl == true`; if `autoUpdate` is enabled, `updateInterval` must be `>= AppConfig.SUBSCRIPTION_MIN_INTERVAL_MINUTES`.
- `[SubEditActivity.kt:SubEditActivity.onCreate]` excludes `EConfigType.CUSTOM`, `EConfigType.POLICYGROUP`, and `EConfigType.PROXYCHAIN` when building `prevProfile`/`nextProfile` dropdown suggestions.
- `[SubSettingActivity.kt:SubSettingScreen]` renders the share button only when `subCache.subscription.url.isNotEmpty()`, keys `LazyColumn` items by `item.guid`, and enables `autoRemoveInvalidAfterTest` / `autoSortAfterTest` switches only when `autoTestAfterUpdateSubscription` is `true`.
- `[SubscriptionsViewModel.kt:SubscriptionsViewModel.shareQRCode]` cancels any prior `qrCodeJob` via `dismissQRCode()` before generating a new QR bitmap on `Dispatchers.Default`.
- `[SubscriptionsViewModel.kt:SubscriptionsViewModel.updateSubscriptions]` dispatches to `updateSubscriptionsMore()` when `PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION` is `true`, otherwise to `updateSubscriptionsOnly()` when `PREF_UPDATE_SUBSCRIPTION` is `true`, and performs no update if both are `false`.
- `[SubscriptionsViewModel.kt:SubscriptionsViewModel.updateSubscriptionsOnly]` rethrows `CancellationException`.

## Side Effects
- `[SubEditActivity.kt:SubEditActivity]` saves subscriptions via `MmkvManager.encodeSubscription`, reschedules periodic updates via `SubscriptionUpdater.syncOne`, deletes subscriptions on `Dispatchers.IO` via `SettingsManager.removeSubscriptionWithDefault`, sets `SettingsChangeManager.makeSetupGroupTab()`, and shows a success toast.
- `[SubscriptionsViewModel.kt:SubscriptionsViewModel]` reads and writes subscription data/ordering in MMKV (`decodeSubscriptions`, `encodeSubscription`, `encodeSubsList`), deletes via `SettingsManager.removeSubscriptionWithDefault`, signals `SettingsChangeManager.makeSetupGroupTab()`, fetches/updates configs on `Dispatchers.IO` via `AngConfigManager.updateConfigViaSubAll()`, or sends IPC `SubscriptionUpdateMessage(AppConfig.MSG_SUB_UPDATE_START, false, subIds)` via `MessageHelper.sendMsg2SubscriptionService` for enabled subscriptions with non-empty URLs, logging errors via `LogUtil.e` and emitting status toasts.
- `[SubSettingActivity.kt:SubSettingActivity]` reloads data on `onResume()`, writes shared URLs to clipboard via `Utils.setClipboard`, and `[SubSettingActivity.kt:SubSettingScreen]` persists update-dialog switches (`PREF_UPDATE_SUBSCRIPTION`, `PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION`, `PREF_AUTO_REMOVE_INVALID_AFTER_TEST`, `PREF_AUTO_SORT_AFTER_TEST`) to MMKV via `rememberMmkvBool`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
