# Utilities (`util`)

## Overview

Package `com.v2ray.ang.util` contains cross-cutting utilities for HTTP/TLS-fallback networking, Gson JSON serialization, log-level-filtered Android logging, ZIP archive creation and hardened extraction, Base64/URI/IP/CIDR/clipboard helpers, QR code encoding/decoding, `Subscription-Userinfo` header parsing, installed-app enumeration, package-to-UID caching, and Coil app-icon loading.

## Interface

- `[AppIconFetcher.kt:AppIconFetcher]` & `[AppIconFetcher.kt:AppIconFetcher.Factory]`: Coil `Fetcher` and `Fetcher.Factory<Any>` resolving `"appicon:<packageName>"` URIs to app drawables.
- `[AppManagerUtil.kt:AppManagerUtil]`: Singleton exposing `loadNetworkAppList(context: Context): ArrayList<AppInfo>` and `getLastUpdateTime(context: Context): Long`.
- `[HttpUtil.kt:HttpUtil]` & `[HttpUtil.kt:HttpUtil.SubscriptionFetchResponse]`: IDN and DNS helpers (`toIdnUrl`, `toIdnDomain`, `resolveHostToIP`), loopback proxy probe (`isLocalProxyAvailable`), HTTP fetchers and file downloader (`getUrlContent`, `getUrlContentWithUserAgent`, `getUrlContentWithUserAgentAndMetadata`, `downloadToFile`), and internal TLS-fallback/timeout/streaming helpers (`TlsFallbackCacheKey`, `TlsAttemptEventListener`, `shouldPreferTls12`, `markTls12Preferred`, `clearTls12Preference`, `clearTlsFallbackCacheForTesting`, `computeInitialAttemptTimeoutMs`, `computeRetryTimeoutMs`, `isRetryableTlsOrTimeout`, `readBoundedResponseBody`).
- `[JsonUtil.kt:JsonUtil]`: Gson helpers (`toJson`, `fromJson`, `fromJsonSafe`, `toJsonPretty`, `parseString`, `parseHeadersToMap`).
- `[LogUtil.kt:LogUtil]`: Level-filtered Android logger exposing `refreshLogLevel` and overloaded `d`, `i`, `w`, `e` methods.
- `[PackageUidResolver.kt:PackageUidResolver]`: Process-cached package-to-UID resolver exposing `packageUidMap`, `packageNamesToUids`, `uidsToPackageNames`, and `uidToPackageName`.
- `[QRCodeDecoder.kt:QRCodeDecoder]`: ZXing QR utilities exposing `HINTS`, `createQRCode`, and overloaded `syncDecodeQRCode(picturePath)` / `syncDecodeQRCode(bitmap)`.
- `[SubscriptionUserinfoParser.kt:SubscriptionUserinfoParser]` & `[SubscriptionUserinfoParser.kt:SubscriptionUserinfo]`: Parser (`parse`) and data model for `Subscription-Userinfo` response headers.
- `[Utils.kt:Utils]`: General utilities for integer parsing (`parseInt`), clipboard (`getClipboard`, `setClipboard`), Base64 (`decode`, `encode`), IP/CIDR/domain/URL validation (`isIpAddress`, `isPureIpAddress`, `isDomainName`, `isCoreDNSAddress`, `isValidUrl`, `isValidSubUrl`, `isHttpSubscriptionUrl`, `isIpInCidr`, `getIpv6Address`, `fixIllegalUrl`), URI encoding (`decodeURIComponent`, `encodeURIComponent`), assets/system (`readTextFromAssets`, `userAssetPath`, `openUri`, `getUuid`, `getDeviceIdForXUDPBaseKey`, `getSysLocale`, `findRandomFreePort`, `receiverFlags`, `isXray`, `formatTimestamp`).
- `[ZipUtil.kt:ZipUtil]`: Archive creation and hardened extraction exposing `zipFromFolder`, `unzipToFolder`, and internal `ExtractionLimits` and `extractArchive`.

## Invariants

- `[AppIconFetcher.kt:AppIconFetcher.Factory.create]`: Accepts only data strings starting with `"appicon:"`; maps `AppConfig.UNIDENTIFIED_PACKAGE` to Android help/default icons.
- `[HttpUtil.kt:HttpUtil]`: `getUrlContentWithUserAgentAndMetadata` restricts initial and redirected schemes to `http`/`https`, caps redirects at 5, and limits response bodies to 5 MiB (`MAX_SUBSCRIPTION_BODY_BYTES`); TLS 1.2 fallback triggers only before response headers on `SocketTimeoutException` or non-certificate `SSLException` (never `SSLPeerUnverifiedException` or `CertificateException`) and caches host/port/proxy preferences for 10 minutes with a 64-entry LRU bound; `isLocalProxyAvailable` rejects ports outside `1..65535`.
- `[JsonUtil.kt:JsonUtil]`: `toJsonPretty` disables HTML escaping and serializes whole-number `Double` values as `Long` to prevent core startup failures; `fromJsonSafe`, `parseString`, and `parseHeadersToMap` catch exceptions and return `null` or an empty map.
- `[LogUtil.kt:LogUtil]`: Reads `PREF_LOGLEVEL` lazily (default `"warning"` / `Log.WARN`) and caches minimum priority until `refreshLogLevel` is called; `"none"`/`"off"` maps to `Int.MAX_VALUE` to suppress all output.
- `[PackageUidResolver.kt:PackageUidResolver]`: Maps `AppConfig.UNIDENTIFIED_PACKAGE` to `"-1"`; reverse lookups (`uidsToPackageNames`, `uidToPackageName`) only resolve entries previously populated in `packageUidCache`.
- `[QRCodeDecoder.kt:QRCodeDecoder]`: Initializes `HINTS` for `BarcodeFormat.QR_CODE` with `TRY_HARDER` and UTF-8; `syncDecodeQRCode(bitmap)` retries with inverted luminance on `NotFoundException`; `syncDecodeQRCode(picturePath)` downsamples images by `outHeight / 400`.
- `[SubscriptionUserinfoParser.kt:SubscriptionUserinfoParser.parse]`: Parses case-insensitive `upload`, `download`, `total`, and `expire` tokens as non-negative finite numbers, returning `null` if none match.
- `[Utils.kt:Utils]`: `decode` pre-validates Base64 alphabet/length without mixing standard and URL-safe sets; `decodeURIComponent` preserves literal `'+'` (unlike form decoding) and `encodeURIComponent` emits `%20` for spaces; `isValidSubUrl` allows `https://` plus loopback and `AppConfig.PRIVATE_IP_LIST` CIDR `http://` by default, permitting public `http://` only when `allowHttp = true`; `receiverFlags` returns `RECEIVER_EXPORTED` on API 33+ and `RECEIVER_NOT_EXPORTED` below; `formatTimestamp` returns `""` for null or non-positive timestamps.
- `[ZipUtil.kt:ZipUtil]`: `extractArchive` enforces canonical path containment (zip-slip protection), requires an empty or non-existent destination directory, rejects duplicate/empty/nested-under-file/unknown-size/unsupported-method entries, enforces `DEFAULT_EXTRACTION_LIMITS` (128 MiB archive, 32 entries, 128 MiB/entry, 256 MiB total, 1000x ratio) during both validation and streaming copy, checks declared vs. actual expanded size, and deletes partial extraction artifacts on failure.

## Side Effects

- `[AppIconFetcher.kt:AppIconFetcher.fetch]` & `[AppManagerUtil.kt:AppManagerUtil]`: Query Android `PackageManager` (`loadNetworkAppList` switches to `Dispatchers.IO`).
- `[HttpUtil.kt:HttpUtil]`: Performs DNS resolution (`InetAddress.getAllByName`), probes loopback sockets (`isLocalProxyAvailable`), executes OkHttp network requests, mutates the in-process `tlsFallbackCache`, writes downloaded content to `targetFile` (`downloadToFile`), and emits logs via `LogUtil`.
- `[LogUtil.kt:LogUtil]`: Reads MMKV `PREF_LOGLEVEL`, updates `@Volatile cachedMinPriority`, and writes to Android `Log`.
- `[PackageUidResolver.kt:PackageUidResolver]`: Queries `PackageManager.getPackageUid`, mutates process-wide `ConcurrentHashMap` `packageUidCache`, and logs via `LogUtil`.
- `[QRCodeDecoder.kt:QRCodeDecoder]`: Reads image files from disk (`BitmapFactory.decodeFile`) and allocates Android `Bitmap`s.
- `[Utils.kt:Utils]`: Reads/writes the system clipboard (`getClipboard`/`setClipboard`), launches `ACTION_VIEW` intents (`openUri`), reads APK assets (`readTextFromAssets`), creates/resolves the private `DIR_ASSETS` directory (`userAssetPath`), opens/closes an ephemeral `ServerSocket(0)` (`findRandomFreePort`), and logs via `LogUtil`.
- `[ZipUtil.kt:ZipUtil]`: Reads and writes local ZIP files and extracted files/directories on disk, deletes partial output on extraction errors, and logs errors via `LogUtil.e`.

## Verification

- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
