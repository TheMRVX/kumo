# ui/server

## Overview
Jetpack Compose server/profile editor activities, shared form state (`ServerUiState`), activity-result contract (`ProfileEditorResult`), and proxy-chain draft helpers for creating, editing, validating, and deleting every supported `EConfigType` profile (`VMESS`, `VLESS`, `SHADOWSOCKS`, `SOCKS`, `HTTP`, `TROJAN`, `WIREGUARD`, `HYSTERIA2`, `CUSTOM`, `POLICYGROUP`, and `PROXYCHAIN`).

## Interface
- `[ProfileEditorResult.kt:ProfileEditorResult]` — activity-result contract constants (`EXTRA_ACTION`, `EXTRA_GUID`, `EXTRA_RESTART_SERVICE`, `ACTION_SAVED`, `ACTION_DELETED`) and `Activity` extension helpers `finishSaved(guid: String, restartService: Boolean)` and `finishDeleted(guid: String)`.
- `[ServerUiState.kt:ServerUiState]` — Compose-observable mutable state holder for standard protocol editors providing `toProfileItem(initialConfig: ProfileItem): ProfileItem`, `ServerUiState.fromProfileItem(initialConfig: ProfileItem)`, `ServerUiState.from(initialConfig: ProfileItem)`, and `ServerUiState.Saver: Saver<ServerUiState, String>`.
- `[BaseServerActivity.kt:BaseServerActivity]` — abstract `BaseComponentActivity` base class for protocol editors exposing `serverConfigType: EConfigType`, `editGuid`, `isRunning`, `subscriptionId`, `initialConfig`, `FieldOptions`, `rememberFieldOptions()`, `CommonBasicFields`, `CommonNetworkFields`, `CommonStreamSecurityFields`, `ServerEditorScaffold`, `validateBasicConfig`, `validateCommonConfig`, `validateProtocolConfig`, and `saveServer`.
- `[ServerVmessActivity.kt:ServerVmessActivity]` — `BaseServerActivity` editor for `EConfigType.VMESS` (ID, security method, transport network, stream security).
- `[ServerVlessActivity.kt:ServerVlessActivity]` — `BaseServerActivity` editor for `EConfigType.VLESS` (ID, encryption, flow, transport network, stream security).
- `[ServerShadowsocksActivity.kt:ServerShadowsocksActivity]` — `BaseServerActivity` editor for `EConfigType.SHADOWSOCKS` (password, cipher method, transport network, stream security).
- `[ServerTrojanActivity.kt:ServerTrojanActivity]` — `BaseServerActivity` editor for `EConfigType.TROJAN` (password, transport network, stream security).
- `[ServerSocksActivity.kt:ServerSocksActivity]` — `BaseServerActivity` editor for `EConfigType.SOCKS` (username, password).
- `[ServerHttpActivity.kt:ServerHttpActivity]` — `BaseServerActivity` editor for `EConfigType.HTTP` (username, password).
- `[ServerWireguardActivity.kt:ServerWireguardActivity]` — `BaseServerActivity` editor for `EConfigType.WIREGUARD` (secret key, public key, pre-shared key, reserved, local address, MTU, final mask, remote DNS).
- `[ServerHysteria2Activity.kt:ServerHysteria2Activity]` — `BaseServerActivity` editor for `EConfigType.HYSTERIA2` (password, obfs password, port hopping/interval, bandwidth down/up, TLS/SNI/ECH/pinnedCA256, final mask).
- `[ServerCustomConfigActivity.kt:ServerCustomConfigActivity]` & `[ServerCustomConfigActivity.kt:ServerCustomConfigScreen]` — `BaseComponentActivity` and line-numbered monospace raw JSON editor for `EConfigType.CUSTOM`.
- `[ServerGroupActivity.kt:ServerGroupActivity]` & `[ServerGroupActivity.kt:ServerGroupScreen]` — `BaseComponentActivity` and form editor for `EConfigType.POLICYGROUP` (strategy type, subscription source, regex filter, observatory testing, fallback tag).
- `[ServerProxyChainActivity.kt:ServerProxyChainActivity]` & `[ServerProxyChainActivity.kt:ProxyChainScreen]` — `BaseComponentActivity` and drag-reorderable chain member editor for `EConfigType.PROXYCHAIN`.
- `[ProxyChainMembers.kt:withoutProxyChainMember]` — internal pure helper removing one draft proxy-chain member and its paired row key by stable key lookup.

## Invariants
- `[BaseServerActivity.kt:isRunning]` / `[ServerCustomConfigActivity.kt:isRunning]` / `[ServerGroupActivity.kt:isRunning]` / `[ServerProxyChainActivity.kt:isRunning]` — `isRunning` is true only when intent extra `"isRunning"` is true, `editGuid` is non-empty, and `editGuid == MmkvManager.getSelectServer()`.
- `[BaseServerActivity.kt:deleteServer]` / `[ServerCustomConfigActivity.kt:deleteServer]` / `[ServerGroupActivity.kt:deleteServer]` / `[ServerProxyChainActivity.kt:deleteServer]` — deletion is rejected with `toast_action_not_allowed` whenever `editGuid` is empty or matches `MmkvManager.getSelectServer()`; the delete action icon is hidden when `editGuid.isEmpty() || isRunning`.
- `[BaseServerActivity.kt:validateBasicConfig]` — requires non-blank `remarks`, non-blank `address`, and positive integer `port`, except for `EConfigType.HYSTERIA2` where numeric `port` validation is bypassed to support port hopping.
- `[BaseServerActivity.kt:validateCommonConfig]` — requires non-blank `password` for `VMESS`, `VLESS`, `TROJAN`, `SHADOWSOCKS`, and `HYSTERIA2`; requires non-blank `security` for `TROJAN`; validates non-blank `xhttpExtra` and `finalMask` as parseable JSON via `JsonUtil.parseString`.
- `[ServerHysteria2Activity.kt:validateProtocolConfig]` — defaults blank `config.security` to `AppConfig.TLS` on save.
- `[ServerUiState.kt:toProfileItem]` — scopes protocol-specific fields to their owning `EConfigType` (nulling unrelated protocol fields), maps `encryption` to `ProfileItem.method` for `VLESS`, maps `publicKeyReality` to `ProfileItem.publicKey` only when `streamSecurity == REALITY`, and preserves `browserDialerMode` only for `WS` and `XHTTP`.
- `[ServerUiState.kt:Saver]` — serializes and restores `ServerUiState` across process/configuration changes via `JsonUtil.toJson` / `JsonUtil.fromJsonSafe` of a `ProfileItem`.
- `[ServerCustomConfigActivity.kt:saveServer]` — requires non-blank `remarks` and valid JSON accepted by `CustomFmt.parse(content)` before persisting metadata and raw content.
- `[ServerProxyChainActivity.kt:saveServer]` — requires non-blank `remarks`, no unselected/blank members, at least 2 members, and every member remark to resolve via `SettingsManager.getServerViaRemarks` to an existing non-complex profile (`!profile.configType.isComplexType()`).
- `[ProxyChainMembers.kt:withoutProxyChainMember]` — preserves 1:1 index alignment between `members` and `memberKeys`, resolving the removal index by `memberKey` at confirmation time.
- `[ServerGroupActivity.kt:onCreate]` / `[ServerGroupActivity.kt:ServerGroupScreen]` — observatory settings (`testOutbounds`, `fallbackTag`) are shown only when `BalancerStrategyType.from(selectedType).supportsObservatory` is true, and `fallbackSuggestions` excludes `TAG_PROXY`, `CUSTOM`, and `POLICYGROUP`.

## Side Effects
- `[BaseServerActivity.kt:onCreate]` / `[ServerCustomConfigActivity.kt:onCreate]` / `[ServerGroupActivity.kt:onCreate]` / `[ServerProxyChainActivity.kt:onCreate]` — reads existing `ProfileItem` records, raw custom configs, subscriptions, or profile remark lists from `MmkvManager` and `SettingsManager`.
- `[BaseServerActivity.kt:CommonStreamSecurityFields]` — tapping the certificate SHA-256 fetch button launches a `Dispatchers.IO` coroutine performing a live network TLS fetch via `CertificateFingerprintManager.fetchForManualFill(temp)`, updates `state.pinnedCA256`, and displays a toast.
- `[BaseServerActivity.kt:saveServer]` / `[ServerCustomConfigActivity.kt:saveServer]` / `[ServerGroupActivity.kt:saveServer]` / `[ServerProxyChainActivity.kt:saveServer]` — writes the profile to `MmkvManager.encodeServerConfig` (and raw JSON via `MmkvManager.encodeServerRaw` for `CUSTOM`), emits a success toast, sets `Activity.RESULT_OK` with `ProfileEditorResult` extras, and finishes the activity.
- `[BaseServerActivity.kt:deleteServer]` / `[ServerCustomConfigActivity.kt:deleteServer]` / `[ServerGroupActivity.kt:deleteServer]` / `[ServerProxyChainActivity.kt:deleteServer]` — removes the profile from `MmkvManager.removeServer`, sets `Activity.RESULT_OK` with `ACTION_DELETED`, and finishes the activity.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
