# dto

## Overview
Data transfer objects, IPC message payloads, configuration schemas (Xray/V2Ray, v2rayN share, VMess QR), update/import result models, and domain entity types shared across UI, handlers, and background services.

## Interface
- `[AppInfo.kt:AppInfo]`: Data class describing an installed Android app (`appName`, `packageName`, `isSystemApp`, `isSelected`).
- `[CertSha256.kt:CertSha256Request]` / `[CertSha256.kt:CertSha256Result]`: Request (`address`, `port`, `serverName`, `timeoutMs`) and response (`sha256`, `error`) models for TLS certificate SHA-256 queries.
- `[CheckUpdateResult.kt:CheckUpdateResult]`: Result of an application update check (`hasUpdate`, `latestVersion`, `releaseNotes`, `downloadUrl`, `error`, `isPreRelease`).
- `[ConfigResult.kt:ConfigResult]`: Result of config generation (`status`, `guid`, `content`, `errorMessage`).
- `[ConnectionTestResult.kt:ConnectionTestResult]`: `Serializable` locale-neutral daemon-to-UI connection test result (`delayMillis`, `errorMessage`, `country`, `ipAddress`).
- `[CoreConfigContext.kt:CoreConfigContext]`: Context for assembling core configuration (`context`, `guid`, `isCustom`, `resolvedOutbounds`, `routingDomainRules`), with nested `[CoreConfigContext.kt:CoreConfigContext.ResolvedOutbound]` and `[CoreConfigContext.kt:CoreConfigContext.RoutingDomainRule]`.
- `[GitHubRelease.kt:GitHubRelease]` / `[GitHubRelease.kt:GitHubRelease.Asset]`: Gson-annotated GitHub release API DTO (`tagName`, `body`, `assets`, `prerelease`, `publishedAt`, asset `name`, `browserDownloadUrl`).
- `[GroupMapItem.kt:GroupMapItem]`: Data class mapping a group `id` to its display `remarks`.
- `[IPAPIInfo.kt:IPAPIInfo]` / `[IPAPIInfo.kt:IPAPIInfo.LocationBean]`: Flexible IP geolocation JSON response DTO covering multiple provider field names (`ip`, `clientIp`, `ip_addr`, `query`, `country`, `country_name`, `country_code`, `countryCode`, `location`).
- `[LocateTarget.kt:LocateTarget]`: Navigation target identifying a server by `(groupId, serverGuid)`.
- `[OutboundTrafficStat.kt:OutboundTrafficStat]`: Per-outbound traffic counter (`tag`, `direction`, `value`).
- `[RealPingEvent.kt:RealPingEvent]`: Sealed event hierarchy for batch ping updates (`Progress`, `Result`, `Finish`).
- `[RealPingResult.kt:RealPingResult]`: `Serializable` single delay-test result (`guid`, `delayMillis`) sent from the task process to the UI.
- `[SubscriptionUpdateMessage.kt:SubscriptionUpdateMessage]`: `Serializable` IPC payload requesting subscription updates (`key`, `forcedUpdate`, `subIds`).
- `[SubscriptionUpdateResult.kt:SubscriptionImportError]`: Enum of subscription/batch import error codes (`NONE`, `EMPTY_INPUT`, `INVALID_INPUT`, `HTTP_NOT_ALLOWED`, `FETCH_FAILED`, `NO_CONFIGS_FOUND`, `STORAGE_ERROR`).
- `[SubscriptionUpdateResult.kt:BatchImportResult]`: Structured batch import outcome with computed properties `totalImportedConfigs` and `isSuccess`.
- `[SubscriptionUpdateResult.kt:SubscriptionUpdateResult]`: Aggregate subscription refresh counters (`configCount`, `successCount`, `failureCount`, `skipCount`, `lastError`) supporting combination via `operator fun plus`.
- `[TestServiceMessage.kt:TestServiceMessage]`: `Serializable` IPC payload for delay-test service requests (`key`, `subscriptionId`, `serverGuids`, `onlyTcp`).
- `[UrlContentRequest.kt:UrlContentRequest]`: HTTP fetch request options (`url`, `timeout`, `httpPort`, `proxyUsername`, `proxyPassword`, `userAgent`, `requestHeaders`).
- `[V2rayConfig.kt:V2rayConfig]`: Full Xray/V2Ray JSON configuration schema (`LogBean`, `InboundBean`, `OutboundBean`, `DnsBean`, `RoutingBean`, `PolicyBean`, `ObservatoryObject`, `BurstObservatoryObject`, `FakednsBean`, and nested transport/security/finalmask/routing beans), with helpers `getProxyOutbound`, `getAllProxyOutbound`, `OutboundBean.getServerAddress`, `OutboundBean.getServerPort`, and `OutboundBean.ensureSockopt`.
- `[V2rayNShareItem.kt:V2rayNShareItem]`: v2rayN share format DTO (with nested `V2rayNProtocolExtraShareItem` and `V2rayNTransportExtraShareItem`) and converter `toProfileItem(): ProfileItem`.
- `[VmessQRCode.kt:VmessQRCode]`: VMess QR/URI JSON payload (`v`, `ps`, `add`, `port`, `id`, `aid`, `scy`, `net`, `type`, `host`, `path`, `tls`, `sni`, `alpn`, `fp`, `insecure`, `vcn`, `pcs`).
- [entities](./entities/README.md): Persistent and cached domain entity models (`AssetUrlCache`, `AssetUrlItem`, `ProfileItem`, `RulesetItem`, `ServerAffiliationInfo`, `ServersCache`, `SubscriptionCache`, `SubscriptionItem`, `WebDavConfig`).

## Invariants
- `[ConnectionTestResult.kt:ConnectionTestResult]`, `[RealPingResult.kt:RealPingResult]`, `[SubscriptionUpdateMessage.kt:SubscriptionUpdateMessage]`, `[TestServiceMessage.kt:TestServiceMessage]`: Implement `java.io.Serializable` for cross-process IPC transport.
- `[GitHubRelease.kt:GitHubRelease]` / `[V2rayConfig.kt:V2rayConfig.OutboundBean.StreamSettingsBean.TcpSettingsBean.HeaderBean.RequestBean.HeadersBean]`: External JSON wire names are bound via Gson `@SerializedName` annotations (`tag_name`, `browser_download_url`, `published_at`, `User-Agent`, `Accept-Encoding`).
- `[SubscriptionUpdateResult.kt:BatchImportResult]`: `totalImportedConfigs == directConfigCount + subscriptionConfigCount`; `isSuccess` is `true` only when `error == SubscriptionImportError.NONE` and at least one direct or subscription config was imported.
- `[SubscriptionUpdateResult.kt:SubscriptionUpdateResult.plus]`: Sums all count fields and replaces `lastError` with `other.lastError` only when `other.lastError != SubscriptionImportError.NONE`.
- `[V2rayConfig.kt:V2rayConfig.getProxyOutbound]` / `[V2rayConfig.kt:V2rayConfig.getAllProxyOutbound]`: Matches proxy outbounds by case-insensitive comparison of `OutboundBean.protocol` against `EConfigType.entries` names.
- `[V2rayConfig.kt:V2rayConfig.OutboundBean.getServerAddress]` / `[V2rayConfig.kt:V2rayConfig.OutboundBean.getServerPort]`: When `protocol` matches `EConfigType.WIREGUARD` (case-insensitive), parses host and port from the first peer's `endpoint` around the last `":"`; otherwise reads `settings?.address as? String` and `settings?.port`.
- `[V2rayConfig.kt:V2rayConfig.FakednsBean]`: Defaults `ipPool` to `"198.18.0.0/15"` and `poolSize` to `10000`.
- `[V2rayNShareItem.kt:V2rayNShareItem.toProfileItem]`: Accepts `ConfigType` codes `1..7`, `9`, `10`, `101`, and `102`, throwing `IllegalStateException` (`error(...)`) for unknown codes; forces `network = "hysteria"` for `HYSTERIA2`, maps `"raw"` to `"tcp"`, preserves `policyGroupSubscriptionId` only when `SubChildItems == "self"`, and does not populate `proxyChainProfiles`.

## Side Effects
- `[V2rayConfig.kt:V2rayConfig.OutboundBean.ensureSockopt]`: Mutates the `OutboundBean` instance in place by allocating and assigning `streamSettings` and/or `streamSettings.sockopt` when null.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
