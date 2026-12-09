# entities

## Overview
Persistent and cached domain entity data classes for server profiles, subscriptions, asset URLs, routing rulesets, latency affiliation metadata, and WebDAV synchronization configuration.

## Interface
- `[AssetUrlCache.kt:AssetUrlCache]`: Data class pairing a `guid: String` with an `AssetUrlItem`.
- `[AssetUrlItem.kt:AssetUrlItem]`: Data class representing a downloadable asset entry (`remarks`, `url`, `addedTime`, `lastUpdated`, `locked`).
- `[ProfileItem.kt:ProfileItem]`: Data class representing a proxy profile across supported protocols (`configVersion`, `configType: EConfigType`, credentials, transport, TLS/Reality/ECH, WireGuard, Hysteria, policy group, proxy chain, and browser dialer settings).
- `[ProfileItem.kt:ProfileItem.Companion.create]`: Factory returning a `ProfileItem` initialized with the given `EConfigType`.
- `[ProfileItem.kt:ProfileItem.getServerAddressAndPort]`: Returns formatted `host:port` (or `${AppConfig.LOOPBACK}:${AppConfig.PORT_SOCKS}` when `server` is null/empty and `configType == EConfigType.CUSTOM`).
- `[ProfileItem.kt:ProfileItem.duplicateIdentity]`: Returns a copy normalized for duplicate detection by clearing `configVersion`, `subscriptionId`, `addedTime`, `remarks`, and `description`.
- `[RulesetItem.kt:RulesetItem]`: Data class defining a routing rule (`id`, `remarks`, `ip`, `domain`, `process`, `outboundTag`, `port`, `network`, `protocol`, `enabled`, `locked`).
- `[ServerAffiliationInfo.kt:ServerAffiliationInfo]`: Data class holding `testDelayMillis: Long` for a server.
- `[ServersCache.kt:ServersCache]`: Data class pairing `guid: String`, `profile: ProfileItem`, and `testDelayMillis: Long`.
- `[SubscriptionCache.kt:SubscriptionCache]`: Data class pairing `guid: String` with `subscription: SubscriptionItem`.
- `[SubscriptionItem.kt:SubscriptionItem]`: Data class holding subscription source settings, update schedule, chaining/filtering options, and optional usage/expiry counters (`uploadBytes`, `downloadBytes`, `totalBytes`, `expireEpochSeconds`).
- `[WebDavConfig.kt:WebDavConfig]`: Data class holding WebDAV endpoint settings (`baseUrl`, `username`, `password`, `remoteBasePath`, `timeoutSeconds`).

## Invariants
- `[ProfileItem.kt:ProfileItem.configVersion]`: New instances default `configVersion` to `4`.
- `[ProfileItem.kt:ProfileItem.duplicateIdentity]`: Comparison excludes only `configVersion`, `subscriptionId`, `addedTime`, `remarks`, and `description`; all other fields including `configType` participate in equality, and callers must not mutate the returned copy.
- `[ProfileItem.kt:ProfileItem.getServerAddressAndPort]`: Uses loopback SOCKS fallback only when `server.isNullOrEmpty() && configType == EConfigType.CUSTOM`; otherwise formats `server` via `Utils.getIpv6Address(server)`.
- `[ProfileItem.kt:ProfileItem.pinSHA256]`: Deprecated (`@Deprecated("Use pinnedCA256")`); new callers must use `pinnedCA256`.
- `[AssetUrlItem.kt:AssetUrlItem.lastUpdated]` / `[SubscriptionItem.kt:SubscriptionItem.lastUpdated]`: Uninitialized update timestamps default to `-1`, and `addedTime` defaults to `System.currentTimeMillis()`.
- `[SubscriptionItem.kt:SubscriptionItem.updateInterval]`: Expressed in minutes and defaults to `AppConfig.SUBSCRIPTION_DEFAULT_INTERVAL_MINUTES`.
- `[WebDavConfig.kt:WebDavConfig]`: `remoteBasePath` defaults to `"/"` and `timeoutSeconds` defaults to `30`.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
