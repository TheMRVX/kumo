# v2rayNG

A V2Ray client for Android, support [Xray core](https://github.com/XTLS/Xray-core) and [v2fly core](https://github.com/v2fly/v2ray-core)

[![API](https://img.shields.io/badge/API-24%2B-yellow.svg?style=flat)](https://developer.android.com/about/versions/lollipop)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.4.0-blue.svg)](https://kotlinlang.org)
[![GitHub commit activity](https://img.shields.io/github/commit-activity/m/2dust/v2rayNG)](https://github.com/2dust/v2rayNG/commits/master)
[![CodeFactor](https://www.codefactor.io/repository/github/2dust/v2rayng/badge)](https://www.codefactor.io/repository/github/2dust/v2rayng)
[![GitHub Releases](https://img.shields.io/github/downloads/2dust/v2rayNG/latest/total?logo=github)](https://github.com/2dust/v2rayNG/releases)
[![Chat on Telegram](https://img.shields.io/badge/Chat%20on-Telegram-brightgreen.svg)](https://t.me/v2rayn)

---

## Download / 下载

Download the latest release here:

在这里下载最新版本：

[https://github.com/2dust/v2rayNG/releases](https://github.com/2dust/v2rayNG/releases)

> [!TIP]
> v2rayNG is the mobile version. For the desktop version, please visit the v2rayN \
> v2rayNG 是手机版，电脑版请访问 v2rayN
>
> https://github.com/2dust/v2rayN

---

### Geoip and Geosite

- geoip.dat and geosite.dat files are in `Android/data/com.v2ray.ang/files/assets` (path may differ on some Android device)
- download feature will get enhanced version in this [repo](https://github.com/Loyalsoldier/v2ray-rules-dat) (note: it needs a working proxy)
- latest official [domain list](https://github.com/Loyalsoldier/v2ray-rules-dat) and [ip list](https://github.com/Loyalsoldier/geoip) can be imported manually
- possible to use a third-party dat file in the same folder, like [h2y](https://guide.v2fly.org/routing/sitedata.html#%E5%A4%96%E7%BD%AE%E7%9A%84%E5%9F%9F%E5%90%8D%E6%96%87%E4%BB%B6)

More in our [wiki](https://github.com/2dust/v2rayNG/wiki)

### Geoip 与 Geosite

- geoip.dat 和 geosite.dat 文件位于 `Android/data/com.v2ray.ang/files/assets`（部分设备路径可能不同）
- 下载功能将获取该 [仓库](https://github.com/Loyalsoldier/v2ray-rules-dat) 中的增强版本（注意：此功能需要一个可用的代理）
- 最新官方 [域名列表](https://github.com/Loyalsoldier/v2ray-rules-dat) 和 [IP 列表](https://github.com/Loyalsoldier/geoip) 可手动导入
- 也可在同一文件夹中使用第三方 dat 文件，例如 [h2y](https://guide.v2fly.org/routing/sitedata.html#%E5%A4%96%E7%BD%AE%E7%9A%84%E5%9F%9F%E5%90%8D%E6%96%87%E4%BB%B6)

更多内容请见我们的 [wiki](https://github.com/2dust/v2rayNG/wiki)

---

## Development guide / 开发指南

### Note

- Android project under the V2rayNG folder can be compiled directly in Android Studio, or using the Gradle wrapper. But the v2ray core inside the aar is (probably) outdated.
- The aar can be compiled from the Golang project [AndroidLibV2rayLite](https://github.com/2dust/AndroidLibV2rayLite) or [AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite). For a quick start, read the guides for [Go Mobile](https://github.com/golang/go/wiki/Mobile) and [Makefiles for Go Developers](https://tutorialedge.net/golang/makefiles-for-go-developers/).
- v2rayNG can run on Android Emulators. For WSA, VPN permission needs to be granted via `appops set [package name] ACTIVATE_VPN allow`.

### 提示

- V2rayNG 文件夹下的 Android 项目可直接在 Android Studio 中编译，或使用 Gradle wrapper 编译。但 aar 内置的 v2ray core（可能）已过时。
- aar 可由 Golang 项目 [AndroidLibV2rayLite](https://github.com/2dust/AndroidLibV2rayLite) 或 [AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite) 编译而成。快速入门可参考 [Go Mobile](https://github.com/golang/go/wiki/Mobile) 指南和 [Makefiles for Go Developers](https://tutorialedge.net/golang/makefiles-for-go-developers/)。
- v2rayNG 可在 Android 模拟器上运行。对于 WSA，需要通过 `appops set [package name] ACTIVATE_VPN allow` 授予 VPN 权限。

---


## GPG Verification / GPG 签名校验

Release files are signed with GPG to verify authenticity and integrity, helping prevent mirror, ISP, or CDN hijacking.

发布文件已使用 GPG 签名，可用于校验文件真实性与完整性，预防镜像站、运营商或 CDN 劫持。

### Fingerprint / 公钥指纹

```text
7694 5E9F 3E9A 168F 8070 F195 805D 661C
134D FAF6 8903 C199 463C 31E5 AE90 3AE0
```

---

## Community / 社区

Telegram Group / Telegram 群组：

[https://t.me/v2rayN](https://t.me/v2rayN)

Telegram Channel / Telegram 频道：

[https://t.me/github_2dust](https://t.me/github_2dust)

---

## System Overview
KUMO / v2rayNG is an Android proxy client built on Kotlin, Gradle Kotlin DSL, Jetpack Compose, Material 3, coroutines, AndroidX Lifecycle, WorkManager, and multi-process MMKV storage. The repository hosts the `:app` Android application module (`namespace = "com.v2ray.ang"`, `applicationId = "com.themrvx.kumo"`) together with the root native build helper `compile-hevtun.sh` for building `hev-socks5-tunnel` JNI libraries and standalone root binaries across four ABIs (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`).

The application separates responsibilities across `core/` (Xray/V2Ray configuration assembly, `libv2ray` JNI wrapper, daemon core loop, service launcher), `service/` (foreground VPN, proxy-only, root, real-ping test, and subscription update services, plus `TProxyService`, browser dialers, and `NetworkMonitor`), `root/` (su detection, bounded shell runner, transparent `hev-socks5-tunnel` + iptables/ip6tables routing, and LAN sharing), `handler/` (multi-process MMKV persistence, subscription/profile imports, settings/migrations, notifications, WebDAV backups), `fmt/` (protocol URI/file codecs), `dto/` & `enums/` (shared contracts and entities), `helper/` & `util/` (Android framework and network/ZIP/QR utilities), `receiver/` (boot, Tasker, widget triggers), and `ui/` (KUMO Compose experience and classic v2rayNG screens).

## Local Interface & Invariants
- `[compile-hevtun.sh:NDK_HOME]` / `[compile-hevtun.sh:ABIS]`: Executable Bash build script requiring `NDK_HOME` (containing `ndk-build`) to build `hev-socks5-tunnel` for `ABIS="armeabi-v7a arm64-v8a x86 x86_64"` from `$__dir/hev-socks5-tunnel`.
- `[compile-hevtun.sh:APP_BUILD_SCRIPT=jni/Android.mk]` / `[compile-hevtun.sh:LOCAL_MODULE]`: Builds both the JNI shared library (`-DPKGNAME=com/v2ray/ang/service`, `APP_PLATFORM=android-24`, `-O3`) into `$__dir/libs/<abi>/` and the standalone `hevsockstun` executable (linking static `yaml`, `lwip`, `hev-task-system`, with 16KB page alignment `-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384` and `-mfpu=neon` on `armeabi-v7a`) staged as `$__dir/libs/<abi>/libhevsockstun.so`.
- `[compile-hevtun.sh:set -o errexit]` / `[compile-hevtun.sh:trap]` / `[compile-hevtun.sh:clear_tmp]`: Runs under `set -o errexit`, `set -o pipefail`, and `set -o nounset`; exits 1 if `NDK_HOME` is missing; removes temporary workspace `TMPDIR` on normal exit and on `ERR`/`INT` signals.
- Side effects (`[compile-hevtun.sh:TMPDIR]`, `[compile-hevtun.sh:ndk-build]`, `[compile-hevtun.sh:cp]`, `[compile-hevtun.sh:rm]`): Creates a temporary workspace via `mktemp -d`, symlinks `hev-socks5-tunnel`, runs `ndk-build` twice, creates `$__dir/libs`, copies built libraries and `libhevsockstun.so` per ABI, and deletes `TMPDIR`.

## Subdirectories & System Boundaries
- [app](./app/README.md): Android application Gradle module (`:app`) containing Play Store and F-Droid distribution flavors, ABI splits, JUnit 5 test setup, and the full `com.v2ray.ang` Kotlin source tree ([com.v2ray.ang](./app/src/main/java/com/v2ray/ang/README.md)).

## Global Invariants
- **Startup Initialization Order**: `[AngApplication.kt:AngApplication.onCreate]` enforces `MmkvManager.initialize` -> `AppLocaleManager.initialize` -> `WorkManager.initialize` (pinned to `"${ANG_PACKAGE}:bg"`) -> `SettingsManager.initApp` -> `ThemeManager.refresh`.
- **Multi-Process Persistence Safety**: `[MmkvManager.kt:MmkvManager]` opens 7 multi-process MMKV stores with `OnErrorRecover`, serializes profile index mutations with `synchronized(mainStorage)` + `mainStorage.lock()`, writes server payloads before updating `SUB_SERVERS_*` indexes, and fails closed in `[ProfileReplacement.kt:ProfileReplacement.findRemovablePayloads]` and `[OrphanProfileCleaner.kt:OrphanProfileCleaner.findOrphans]` if any raw group index is unreadable.
- **Run-Mode Separation**: Shared lifecycle and configuration paths preserve VPN (`CoreVpnService` + `TProxyService`), proxy-only (`CoreProxyOnlyService`), and root (`CoreRootService` + `RootProxyManager`) branches; `[AppConfig.kt:AppConfig.ROOT_TUN2SOCKS_BIN]` stages the standalone root tunnel executable as `"libhevsockstun.so"` to prevent colliding with the VPN JNI library (`libhev-socks5-tunnel.so`).
- **Foreground Service & IPC Discipline**: Foreground services (`CoreVpnService`, `CoreProxyOnlyService`, `CoreRootService`, `CoreTestService`, `SubscriptionUpdateService`) enter foreground immediately in `onStartCommand`; cross-process IPC broadcasts in `[MessageHelper.kt:MessageHelper]` are scoped to `AppConfig.ANG_PACKAGE`, and real-ping probes correlate callbacks by UUID `requestId` (`[MainTestRequests.kt:MainTestRequests]`).
- **Identity & Selection Integrity**: Persistence, background tasks, reorderable lists, and UI state key servers and subscriptions by GUID (`ProfileItem` GUID / `SubscriptionItem` ID), forbidding deletion of the currently selected server GUID.
- **Security & Archive Bounds**: `[HttpUtil.kt:HttpUtil]` restricts subscription fetches/redirects to `http`/`https` (max 5 redirects, 5 MiB body cap), `[Utils.kt:Utils]` requires HTTPS for public subscription URLs unless HTTP subscriptions are explicitly enabled, and `[ZipUtil.kt:ZipUtil]` enforces zip-slip canonical containment and extraction byte/entry/ratio limits with rollback on failure.

## Global Side Effects
- **Local Persistence & Filesystem**: Reads/writes multi-process MMKV stores under `filesDir/mmkv`, stages geo assets and `hev-socks5-tunnel.yaml` / root `tun2socks.yml` under app-private directories, creates/extracts backup ZIPs and shared log files in `cacheDir`, and writes native binaries under `libs/<abi>/` during `compile-hevtun.sh`.
- **Android Services & Native Core**: Starts/stops foreground Android services, loads `libv2ray.aar` (Go/JNI) and `libhev-socks5-tunnel.so`, manages `VpnService` TUN interfaces, registers `ConnectivityManager` network callbacks (`NetworkMonitor`) and `BroadcastReceiver`s, and posts OS notifications.
- **Root Mode & System Networking**: When root mode or root LAN sharing is enabled, spawns `su` subprocesses (`RootManager`, `RootShell`, `RootProxyManager`) that launch `libhevsockstun.so`, adjust `/proc/<pid>/oom_score_adj`, toggle `rp_filter`/`ip_forward` sysctls, and manage dedicated `iptables`/`ip6tables`/`ip rule`/`ip route` chains.
- **External Network & Device I/O**: Performs OkHttp/DNS/socket calls for subscription refreshes, update checks, IP/latency probes, TLS/QUIC certificate fingerprint fetches, geo-file downloads, and WebDAV sync; accesses Android `ClipboardManager`, `PackageManager`, `CameraX`, and Storage Access Framework (`ContentResolver`).

## System Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
