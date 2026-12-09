# Formatters (`fmt`)

## Overview

Package `com.v2ray.ang.fmt` handles bidirectional conversion between proxy share URIs or raw configuration files and `ProfileItem` entities. `FmtBase` provides shared URI construction and RFC 3986 query parameter serialization/deserialization, while protocol-specific singletons parse and format Custom Xray JSON, Hysteria2, Shadowsocks (SIP002 and legacy), SOCKS, Trojan, v2rayN batch share items, VLESS, VMess (base64 QR JSON and standard URI), and WireGuard (URI and `.conf` INI).

## Interface

- `[FmtBase.kt:FmtBase]`: Open base class exposing `toUri(config, userInfo, dicQuery)`, `getQueryParam(uri)`, `getItemFormQuery(config, queryParam)`, and `getQueryDic(config)`.
- `[CustomFmt.kt:CustomFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem` for full Xray/V2Ray JSON (`V2rayConfig`) profiles.
- `[Hysteria2Fmt.kt:Hysteria2Fmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem` and `toUri(config: ProfileItem): String` for Hysteria2 URIs (including Salamander `obfs`/`obfs-password`, `mport`, and `pinSHA256`).
- `[ShadowsocksFmt.kt:ShadowsocksFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem?`, `parseSip002(str: String): ProfileItem?`, `parseLegacy(str: String): ProfileItem?`, and `toUri(config: ProfileItem): String`.
- `[SocksFmt.kt:SocksFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem?` and `toUri(config: ProfileItem): String`.
- `[TrojanFmt.kt:TrojanFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem` and `toUri(config: ProfileItem): String`.
- `[V2rayNFmt.kt:V2rayNFmt]`: Singleton extending `FmtBase` with `parse(list: List<String>, subId: String): List<ProfileItem>` for batch v2rayN share entries and child-item relationship resolution.
- `[VlessFmt.kt:VlessFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem?` and `toUri(config: ProfileItem): String`.
- `[VmessFmt.kt:VmessFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem?`, `parseVmessStd(str: String): ProfileItem?`, and `toUri(config: ProfileItem): String`.
- `[WireguardFmt.kt:WireguardFmt]`: Singleton extending `FmtBase` with `parse(str: String): ProfileItem?`, `parseWireguardConfFile(str: String): ProfileItem`, and `toUri(config: ProfileItem): String`.

## Invariants

- `[FmtBase.kt:FmtBase.getItemFormQuery]`: Preserves `config.security` only when equal to `AppConfig.TLS` or `AppConfig.REALITY` (otherwise clears it to `null`), defaults missing `type` to `NetworkType.TCP.type`, and evaluates `config.insecure` across `insecure`, `allowInsecure`, and `allow_insecure` keys (defaulting to `false`).
- `[FmtBase.kt:FmtBase.getQueryDic]`: Emits both `insecure` and `allowInsecure` when `config.security == AppConfig.TLS` and maps both `NetworkType.HTTP` and `NetworkType.H2` to `type=http`.
- `[FmtBase.kt:FmtBase.toUri]`: Encodes `userInfo`, query values, and `remarks` with `Utils.encodeURIComponent`, converts hostnames via `HttpUtil.toIdnDomain`, brackets IPv6 literals via `Utils.getIpv6Address`, and omits the scheme prefix (callers prepend `EConfigType.protocolScheme`).
- `[Hysteria2Fmt.kt:Hysteria2Fmt.parse]` & `[TrojanFmt.kt:TrojanFmt.parse]`: Default `security` to `AppConfig.TLS` when absent from query parameters; `Hysteria2Fmt.parse` maps query `pinSHA256` into `config.pinnedCA256` and sets `network` to `NetworkType.HYSTERIA.type` unless overridden by query `type`.
- `[ShadowsocksFmt.kt:ShadowsocksFmt.parse]`: Tries SIP002 (`parseSip002`) before `parseLegacy`; `parseSip002` returns `null` if `idnHost` is empty, `port <= 0`, or `userInfo` is null/empty, and maps `plugin` containing `obfs=http` to TCP HTTP header fields.
- `[SocksFmt.kt:SocksFmt.parse]`: Returns `null` when `idnHost` is empty or `port <= 0`; `[SocksFmt.kt:SocksFmt.toUri]` base64-encodes `":"` when `username` is empty.
- `[V2rayNFmt.kt:V2rayNFmt.parse]`: Deduplicates parsed `V2rayNShareItem` entries by `IndexId` via `putIfAbsent`, sets `policyGroupSubscriptionId = subId` only when `SubChildItems == "self"`, escapes child remarks into `^(...)$` for `ConfigType == 101`, and comma-joins child remarks for `ConfigType == 102`.
- `[VlessFmt.kt:VlessFmt.parse]`, `[VmessFmt.kt:VmessFmt.parseVmessStd]`, & `[WireguardFmt.kt:WireguardFmt.parse]`: Return `null` if `uri.rawQuery` is null or empty.
- `[VmessFmt.kt:VmessFmt.parse]`: Routes URIs containing both `'?'` and `'&'` to `parseVmessStd`; legacy JSON decoding requires non-empty `add`, `port`, `id`, and `net`, defaults blank `scy` to `AppConfig.DEFAULT_SECURITY`, and `[VmessFmt.kt:VmessFmt.toUri]` always serializes `v = "2"` and `aid = "0"`.
- `[WireguardFmt.kt:WireguardFmt.parse]` & `[WireguardFmt.kt:WireguardFmt.parseWireguardConfFile]`: Default missing `address`, `mtu`, `dns`, and `reserved` to `AppConfig.WIREGUARD_LOCAL_ADDRESS_V4`, `AppConfig.WIREGUARD_LOCAL_MTU`, `AppConfig.WIREGUARD_LOCAL_REMOTE_DNS`, and `"0,0,0"`, respectively.

## Side Effects

- `[FmtBase.kt:FmtBase.getItemFormQuery]`: Mutates the caller-supplied `ProfileItem` instance in place.
- `[ShadowsocksFmt.kt:ShadowsocksFmt.parseLegacy]`, `[V2rayNFmt.kt:V2rayNFmt.parse]`, & `[VmessFmt.kt:VmessFmt.parse]`: Emit warning/error logs via `LogUtil` on malformed or undecodable input.
- `[CustomFmt.kt:CustomFmt.parse]` & `[WireguardFmt.kt:WireguardFmt.parseWireguardConfFile]`: Read wall-clock time via `System.currentTimeMillis()` when synthesizing fallback `remarks`.

## Verification

- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
