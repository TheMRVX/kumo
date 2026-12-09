# Routing Settings (`com.v2ray.ang.ui.routing`)

## Overview
Manages custom Xray routing rulesets and domain strategy configuration, including drag-to-reorder ruleset prioritization, predefined preset/clipboard/QR-code import and JSON export, and individual rule creation/editing with optional per-process app picking.

## Interface
- `[RoutingSettingActivity.kt:RoutingSettingActivity]` — `HelperBaseComponentActivity` hosting the routing ruleset list, domain strategy selector, and preset/clipboard/QR import and clipboard JSON export actions.
- `[RoutingSettingActivity.kt:RoutingSettingScreen]` — Top-level `@Composable` rendering the domain strategy picker, drag-reorderable ruleset list, overflow menu, and predefined preset dialog.
- `[RoutingEditActivity.kt:RoutingEditActivity]` — `BaseComponentActivity` for creating, editing, or deleting a `RulesetItem` specified by the `"position"` intent extra (`-1` for a new rule).
- `[RoutingEditActivity.kt:RoutingEditScreen]` — Top-level `@Composable` form for editing `RulesetItem` fields (`remarks`, `locked`, `domain`, `ip`, `process`, `port`, `protocol`, `network`, `outboundTag`), launching `AppPickerActivity` for process selection, and confirming rule deletion.
- `[RoutingSettingsViewModel.kt:RoutingSettingsViewModel]` — `BaseViewModel` exposing `rulesetsFlow: StateFlow<List<RulesetItem>>` and operations `getAll(): List<RulesetItem>`, `reload()`, `update(position, item)`, and `move(fromPosition, toPosition)`.

## Invariants
- `[RoutingSettingsViewModel.kt:RoutingSettingsViewModel.reload]` backfills a random UUID (`UUID.randomUUID().toString()`) and persists any `RulesetItem` whose `id` is empty so every row has a stable key for `LazyColumn` and drag-to-reorder.
- `[RoutingSettingActivity.kt:RoutingSettingScreen]` maps drag-and-drop endpoints by matching `ruleset.id` against `from.key` / `to.key` rather than raw `LazyColumn` positions because non-rule header items precede the ruleset items.
- `[RoutingEditActivity.kt:RoutingEditActivity.saveServer]` and `[RoutingEditActivity.kt:RoutingEditScreen]` require non-blank `remarks` before saving; newly created rules (`position < 0` with empty `id`) receive a generated UUID, blank `outboundTag` defaults to `AppConfig.TAG_PROXY`, and comma-separated fields (`domain`, `ip`, `process`, `protocol`) are trimmed, filtered for non-empty tokens, and stored as `null` when empty.
- `[RoutingEditActivity.kt:RoutingEditScreen]` exposes the delete action only when `position >= 0` and enables the process input and `AppPickerActivity` launcher only when `canUseProcess` (`SettingsManager.canUseProcessRouting()`) is `true`.
- `[RoutingSettingsViewModel.kt:RoutingSettingsViewModel.update]` ignores out-of-bounds positions (`position in rulesets.indices`).

## Side Effects
- `[RoutingSettingActivity.kt:RoutingSettingActivity]` persists `AppConfig.PREF_ROUTING_DOMAIN_STRATEGY` to MMKV via `MmkvManager.encodeSettings`, resets rulesets on `Dispatchers.IO` via `SettingsManager.resetRoutingRulesetsFromPresets` / `SettingsManager.resetRoutingRulesets` (from clipboard or QR scanner), exports JSON to the system clipboard via `Utils.setClipboard` / `JsonUtil.toJson`, logs preset import errors via `LogUtil.e`, and reloads on `onResume()`.
- `[RoutingSettingsViewModel.kt:RoutingSettingsViewModel]` reads and writes routing rulesets in MMKV via `MmkvManager.decodeRoutingRulesets`, `MmkvManager.encodeRoutingRulesets`, and `SettingsManager.saveRoutingRuleset`.
- `[RoutingEditActivity.kt:RoutingEditActivity]` persists rulesets via `SettingsManager.saveRoutingRuleset`, deletes rulesets on `Dispatchers.IO` via `SettingsManager.removeRoutingRuleset`, launches `AppPickerActivity` for process selection, and displays success toasts.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
