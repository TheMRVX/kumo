# com.v2ray.ang

## Overview
Root Android application package for KUMO / v2rayNG. Contains the process entry point (`AngApplication`), centralized configuration/IPC/network/root constants (`AppConfig`), and all 13 vertical and horizontal application subsystems spanning native core lifecycle, Android services, root transparent proxying, MMKV persistence, protocol formatters, helpers, utilities, and Jetpack Compose UI.

## Interface
- `[AngApplication.kt:AngApplication]`: Android `Application` subclass exposing `Companion.application`, overriding `attachBaseContext(base: Context?)` and `onCreate()`, and configuring WorkManager (`workManagerConfiguration`).
- `[AppConfig.kt:AppConfig]`: Centralized constants object defining package/tag identifiers (`ANG_PACKAGE`, `TAG`), filesystem/WebDAV paths, 70 MMKV preference keys (`PREF_SNIFFING_ENABLED`..`PREF_REAL_PING_CONCURRENCY`), subscription worker constants, IPC broadcast actions (`BROADCAST_ACTION_SERVICE`, `BROADCAST_ACTION_ACTIVITY`, `BROADCAST_ACTION_WIDGET_CLICK`), Tasker extras, outbound/routing tags (`BUILTIN_OUTBOUND_TAGS`), IPC message codes (`MSG_REGISTER_CLIENT`..`MSG_SUB_UPDATE_CANCEL`), notification channel ID (`RAY_NG_CHANNEL_ID`), proxy URI schemes (`V2RAYNFMTS`), external URLs/geo sources/observatory defaults, network/VPN/WireGuard defaults, root-mode runtime constants (`ROOT_RUNTIME_DIR`..`ROOT_OOM_SCORE`), and DNS/CIDR lists (`ROUTED_IP_LIST`, `PRIVATE_IP_LIST`).
- [contracts](./contracts/README.md): Pure Kotlin service interfaces (`IDialerService`, `ServiceControl`, `Tun2SocksControl`) decoupled from core orchestration.
- [core](./core/README.md): Xray/V2Ray config assembly, outbound building, thread-safe `libv2ray` JNI wrapper, core loop lifecycle management, and service launcher/IPC dispatcher.
- [dto](./dto/README.md): Data transfer objects, IPC payloads, Xray/V2Ray and share/QR configuration models, update/import results, and persistent domain [entities](./dto/entities/README.md).
- [enums](./enums/README.md): Enumerations for proxy protocols, transports, balancer strategies, browser dialer modes, app languages, notification channels, permissions, routing presets, and VPN TUN address pools.
- [extension](./extension/README.md): Kotlin extensions for list reordering, string/URL normalization, unified Toast dispatching, speed/traffic formatting, API-safe `Serializable` reads, and `EConfigType` predicates.
- [fmt](./fmt/README.md): Bidirectional proxy URI and configuration parsers/serializers converting between share strings/files and `ProfileItem`.
- [handler](./handler/README.md): Application managers owning multi-process MMKV storage, profile/subscription imports and updates, settings/migrations, locale sync, foreground notifications, endpoint probes, certificate fetches, update checks, and WebDAV backups.
- [helper](./helper/README.md): Android framework helpers for SAF file pickers, runtime permissions, QR scanner results, broadcast/service IPC messaging, and notification channels.
- [receiver](./receiver/README.md): `BootReceiver`, `TaskerReceiver`, and `WidgetProvider` bridging system/automation/widget events to `LauncherManager` and `SubscriptionUpdater`.
- [root](./root/README.md): Root (`su`) detection, bounded shell/subprocess runner, transparent `hev-socks5-tunnel` + `iptables`/`ip6tables`/`ip rule` routing, and tethered LAN/USB sharing.
- [service](./service/README.md): Foreground services (`CoreVpnService`, `CoreProxyOnlyService`, `CoreRootService`, `CoreTestService`, `SubscriptionUpdateService`), `QSTileService`, `TProxyService` JNI tunnel, OkHttp/WebView browser dialers, `NetworkMonitor`, `ProcessService`, and `RealPingWorkerService`.
- [ui](./ui/README.md): Jetpack Compose activities, ViewModels, KUMO theme/components/sheets, classic main screen, protocol editors, and feature screens.
- [util](./util/README.md): Cross-cutting utilities for OkHttp networking with TLS 1.2 fallback, Gson, level-filtered logging, hardened ZIP operations, Base64/URI/IP/CIDR helpers, ZXing QR codecs, installed-app enumeration, UID resolution, and Coil app icons.

## Invariants
- `[AngApplication.kt:AngApplication.attachBaseContext]`: Assigns `AngApplication.application = this` during `attachBaseContext` (before `onCreate`) and wraps non-null base contexts via `ContextCompat.getContextForLanguage`.
- `[AngApplication.kt:AngApplication.workManagerConfiguration]`: Pins WorkManager's default process name to `"${ANG_PACKAGE}:bg"`.
- `[AngApplication.kt:AngApplication.onCreate]`: Enforces strict startup initialization order: `MmkvManager.initialize` -> `AppLocaleManager.initialize` -> `WorkManager.initialize` -> `SettingsManager.initApp` -> `ThemeManager.refresh`.
- `[AppConfig.kt:AppConfig.ANG_PACKAGE]`: `ANG_PACKAGE` and `TAG` equal `BuildConfig.APPLICATION_ID`, and IPC broadcast actions are prefixed with `ANG_PACKAGE`.
- `[AppConfig.kt:AppConfig.RAY_NG_CHANNEL_ID]`: Uses versioned channel ID `"CORE_M_CH_ID_V2"` because Android prohibits raising importance on an existing channel.
- `[AppConfig.kt:AppConfig.ROOT_TUN2SOCKS_BIN]`: Uses distinct binary name `"libhevsockstun.so"` for the standalone root `hev-socks5-tunnel` executable so it does not collide with the VPN JNI library.
- `[AppConfig.kt:AppConfig.BUILTIN_OUTBOUND_TAGS]`: Contains exactly `TAG_PROXY` (`"proxy"`), `TAG_DIRECT` (`"direct"`), and `TAG_BLOCKED` (`"block"`).
- `[AppConfig.kt:AppConfig.OBSERVATORY_DURATION_PATTERN]`: Accepts only positive non-zero-prefixed integer durations with units `ms`, `s`, `m`, or `h` (`[1-9]\d*(ms|s|m|h)`).

## Side Effects
- `[AngApplication.kt:AngApplication.attachBaseContext]`: Sets global singleton `AngApplication.application`.
- `[AngApplication.kt:AngApplication.onCreate]`: Initializes multi-process MMKV storage (`MmkvManager.initialize`), app locale (`AppLocaleManager.initialize`), global WorkManager in `:bg` (`WorkManager.initialize`), critical MMKV defaults/migrations (`SettingsManager.initApp`), and Compose theme state (`ThemeManager.refresh`).

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
