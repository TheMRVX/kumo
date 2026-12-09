# enums

## Overview
Application-wide enumeration types defining proxy protocols, transports, load-balancer strategies, core config resolution categories, browser dialer modes, app languages, notification channels, runtime permissions, routing presets, and VPN TUN interface address pools.

## Interface
- `[BalancerStrategyType.kt:BalancerStrategyType]`: Xray balancer strategy enum (`LEAST_LOAD`, `RANDOM`, `ROUND_ROBIN`, `LEAST_PING`) carrying `policyGroupType`, `policyGroupTypeValue`, and observatory capability flags (`requiresBurstObservatory`, `requiresObservatory`, `supportsObservatory`), with `Companion.from(policyGroupType: String?)`.
- `[BrowserDialerMode.kt:BrowserDialerMode]`: Browser dialer implementation enum (`OKHTTP("OkHttp")`, `WEBVIEW("WebView")`) with `Companion.from(value: String?)`.
- `[CoreResolvedType.kt:CoreResolvedType]`: Runtime config-assembly classification enum (`NORMAL`, `POLICYGROUP`, `PROXYCHAIN`).
- `[EConfigType.kt:EConfigType]`: Proxy profile protocol enum (`VMESS`, `CUSTOM`, `SHADOWSOCKS`, `SOCKS`, `VLESS`, `TROJAN`, `WIREGUARD`, `HYSTERIA2`, `HYSTERIA`, `HTTP`, `POLICYGROUP`, `PROXYCHAIN`) mapping integer `value` and `protocolScheme`, with `Companion.fromInt(value: Int)`.
- `[Language.kt:Language]`: Supported app language enum (`AUTO`, `ENGLISH`, `PERSIAN`) exposing `code`, `languageTag`, `locale: Locale?`, `toLocaleList(): LocaleListCompat`, `Companion.fromCode(code: String)`, and `Companion.fromLanguageTag(languageTag: String?)`.
- `[NetworkType.kt:NetworkType]`: Transport protocol enum (`TCP`, `KCP`, `WS`, `HTTP_UPGRADE`, `XHTTP`, `HTTP`, `H2`, `GRPC`, `HYSTERIA`) with `Companion.fromString(type: String?)`.
- `[NotificationChannelType.kt:NotificationChannelType]`: Foreground/background notification channel enum (`SUBSCRIPTION_UPDATE`, `CORE_TEST`) specifying `channelId`, `@StringRes channelNameRes`, and `notificationId`.
- `[PermissionType.kt:PermissionType]`: Android permission enum (`CAMERA`, `POST_NOTIFICATIONS`, `ACCESS_LOCAL_NETWORK`) defining `getPermission(): String` and `@StringRes getLabelRes(): Int`.
- `[RoutingType.kt:RoutingType]`: Routing preset enum (`WHITE`, `BLACK`, `GLOBAL`, `WHITE_IRAN`) mapped to asset `fileName` identifiers.
- `[VpnInterfaceAddressConfig.kt:VpnInterfaceAddressConfig]`: Predefined IPv4/IPv6 client-router TUN address pairs (`OPTION_1`..`OPTION_7`) with `Companion.getConfigByIndex(index: Int)`.

## Invariants
- `[BalancerStrategyType.kt:BalancerStrategyType.Companion.from]`: Looks up by `policyGroupTypeValue` (not `policyGroupType`) and defaults to `LEAST_PING` on null/unknown values; `LEAST_LOAD` sets `requiresBurstObservatory = true`, `LEAST_PING` sets `requiresObservatory = true`, and `RANDOM`/`ROUND_ROBIN` set `supportsObservatory = true`.
- `[BrowserDialerMode.kt:BrowserDialerMode.Companion.from]`: Matches `value` exactly and returns `null` when unrecognized.
- `[EConfigType.kt:EConfigType]`: Uses fixed numeric `value` identifiers (`1..7`, `9`, `900`, `10`, `101`, `102`) with `fromInt` returning `null` for unmapped values; `POLICYGROUP` and `PROXYCHAIN` both use `AppConfig.CUSTOM` as `protocolScheme`.
- `[Language.kt:Language]`: `AUTO` has an empty `languageTag`, producing `locale == null` and `LocaleListCompat.getEmptyLocaleList()`; `fromCode` and `fromLanguageTag` fall back to `AUTO` for blank or unsupported inputs (`fromLanguageTag` matches `Locale.forLanguageTag(...).language` against `"en"` and `"fa"`).
- `[NetworkType.kt:NetworkType.Companion.fromString]`: Defaults to `NetworkType.TCP` when `type` is null or unrecognized.
- `[NotificationChannelType.kt:NotificationChannelType]`: Each channel defines a unique `channelId` and `notificationId` (`SUBSCRIPTION_UPDATE`: `"subscription_update_channel"` / `13`; `CORE_TEST`: `"core_test_channel"` / `12`).
- `[PermissionType.kt:PermissionType]`: `POST_NOTIFICATIONS.getPermission()` requires API 33 (`@RequiresApi(Build.VERSION_CODES.TIRAMISU)`) and `ACCESS_LOCAL_NETWORK.getPermission()` requires API 37 (`@RequiresApi(37)`).
- `[VpnInterfaceAddressConfig.kt:VpnInterfaceAddressConfig.Companion.getConfigByIndex]`: Indexes `entries` using 0-based indices and falls back to `OPTION_1` whenever `index` is out of bounds.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
