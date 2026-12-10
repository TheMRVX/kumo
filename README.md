# KUMO VPN

A modern, dark-first Android VPN and proxy client built with Kotlin and Jetpack Compose, powered by [Xray-core](https://github.com/XTLS/Xray-core) and `hev-socks5-tunnel`.

[![API](https://img.shields.io/badge/Android-API%2024%2B-yellow.svg?style=flat)](https://developer.android.com/about/versions/nougat)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.20-blue.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg)](https://developer.android.com/compose)
[![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20FA-crimson.svg)](#localization)
[![License](https://img.shields.io/badge/License-GPLv3-blue.svg)](./LICENSE)

---

## Key Features

- **KUMO Design System (`ui/kumo`)**: OLED obsidian dark theme featuring the interactive Akatsuki Cloud hero toggle, live Telemetry Capsule (latency, tunnel state, encryption posture), adaptive compact pull-up drawer and expanded two-column server selector, Smart Connect (fresh fastest-server selection), streamlined single-subscription management, and dedicated KUMO settings (`ui/kumo/settings`).
- **Multi-Protocol Networking**: Supports VLESS, VMess, Trojan, Shadowsocks, Hysteria2, WireGuard, MASQUE, SOCKS, HTTP, Policy Groups, Proxy Chains, Custom Outbound, and Custom JSON configurations.
- **Flexible Run Modes**: Full Android VPN mode (`CoreVpnService` + `hev-socks5-tunnel`), local Proxy-Only mode (`CoreProxyOnlyService`), and Root Transparent Proxy mode (`CoreRootService` + standalone `libhevsockstun.so` + `iptables`/`ip6tables`), including optional tethered LAN sharing.
- **Smart Routing & Split Tunneling**: Per-app proxy/bypass rules, one-tap Bypass Iran routing, custom domain/IP/process routing rulesets, and customizable GeoIP/Geosite data files.
- **Backup & Diagnostics**: Local ZIP export/import via Storage Access Framework, WebDAV cloud backup/restore, real-time connection latency testing, QR code import/export, and in-app logcat inspection.

---

## Localization

KUMO VPN provides native bilingual support strictly for **English (`en`)** and **Persian (`fa`)**, featuring:
- Bilingual typography (`Outfit` / `Plus Jakarta Sans` + `Mahoor` fallback) and locale-aware digit formatting.
- RTL and bidi-safe isolation for server names, URLs, and telemetry metrics.
- Automated 1:1 string key parity enforcement across `values/strings.xml` and `values-fa/strings.xml` via [verify_invariants.py](./.github/scripts/verify_invariants.py).

---

## GeoIP & Geosite Assets

Custom or updated `geoip.dat` and `geosite.dat` files are stored in the app's external files directory:
- **Play Store build (`com.themrvx.kumo`)**: `Android/data/com.themrvx.kumo/files/assets`
- **F-Droid build (`com.themrvx.kumo.fdroid`)**: `Android/data/com.themrvx.kumo.fdroid/files/assets`

Assets can be updated directly from inside KUMO VPN or imported locally from device storage.

---

## Building from Source

### Prerequisites
- **JDK 21** (Java 17 bytecode target)
- **Android SDK** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`)
- **Android NDK** (exported as `NDK_HOME` for compiling native tunnel libraries)
- **Git submodules** initialized recursively

### Build Steps
1. Initialize repository submodules:
   ```sh
   git submodule update --init --recursive
   ```
2. Compile `hev-socks5-tunnel` JNI libraries and standalone root binaries, then stage them into `app/libs/`:
   ```sh
   NDK_HOME=/path/to/android-ndk bash compile-hevtun.sh
   cp -r libs/* app/libs/
   ```
3. Stage the native core AAR (`app/libs/libv2ray.aar`). If absent, `app/build.gradle.kts` automatically downloads the pinned release artifact during Gradle sync/build, or you can compile it locally from the `AndroidLibXrayLite` submodule.
4. Assemble debug APKs from the repository root:
   ```sh
   ./gradlew :app:assemblePlaystoreDebug :app:assembleFdroidDebug
   ```
   APK outputs follow `KUMO_<version>_<abi>.apk` (Play Store) and `KUMO_<version>-fdroid_<abi>.apk` (F-Droid) across `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, and `universal` splits. Pass `-PkumoVersion=<version>` to override the version name.

> **Emulator & WSA Note**: KUMO VPN runs on Android Emulators. On Windows Subsystem for Android (WSA), grant VPN permission with:
> `appops set com.themrvx.kumo ACTIVATE_VPN allow`

---

## System Overview
KUMO VPN is an Android application built on Kotlin, Gradle Kotlin DSL, Jetpack Compose, Material 3, coroutines, AndroidX Lifecycle, WorkManager, and multi-process MMKV storage. The repository hosts the `:app` Gradle module (`applicationId = "com.themrvx.kumo"`, `namespace = "com.v2ray.ang"`) alongside the root native build helper [compile-hevtun.sh](./compile-hevtun.sh) for building `hev-socks5-tunnel` JNI libraries and standalone root binaries across four ABIs (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`).

The application separates responsibilities across `core/` (Xray configuration assembly, native JNI wrapper, daemon core loop, service launcher), `service/` (foreground VPN, proxy-only, root, real-ping test, and subscription update services, plus `TProxyService`, browser dialers, and `NetworkMonitor`), `root/` (`su` detection, bounded shell runner, transparent `hev-socks5-tunnel` + `iptables`/`ip6tables` routing, and LAN sharing), `handler/` (multi-process MMKV persistence, subscription/profile imports, settings/migrations, notifications, WebDAV backups), `fmt/` (protocol URI/file codecs), `dto/` & `enums/` (shared contracts and entities), `helper/` & `util/` (Android framework and network/ZIP/QR utilities), `receiver/` (boot, Tasker, widget triggers), and `ui/` (the KUMO Compose shell in `ui/kumo`, settings, and supporting screens).

## Local Interface & Invariants
- `[compile-hevtun.sh:NDK_HOME]` / `[compile-hevtun.sh:ABIS]`: Executable Bash build script requiring `NDK_HOME` (containing `ndk-build`) to build `hev-socks5-tunnel` for `ABIS="armeabi-v7a arm64-v8a x86 x86_64"` from `$__dir/hev-socks5-tunnel`.
- `[compile-hevtun.sh:APP_BUILD_SCRIPT=jni/Android.mk]` / `[compile-hevtun.sh:LOCAL_MODULE]`: Builds both the JNI shared library (`-DPKGNAME=com/v2ray/ang/service`, `APP_PLATFORM=android-24`, `-O3`) into `$__dir/libs/<abi>/` and the standalone `hevsockstun` executable (linking static `yaml`, `lwip`, `hev-task-system`, with 16KB page alignment `-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384` and `-mfpu=neon` on `armeabi-v7a`) staged as `$__dir/libs/<abi>/libhevsockstun.so`.
- `[compile-hevtun.sh:set -o errexit]` / `[compile-hevtun.sh:trap]` / `[compile-hevtun.sh:clear_tmp]`: Runs under `set -o errexit`, `set -o pipefail`, and `set -o nounset`; exits `1` if `NDK_HOME` is missing; removes temporary workspace `TMPDIR` on normal exit and on `ERR`/`INT` signals.
- Side effects (`[compile-hevtun.sh:TMPDIR]`, `[compile-hevtun.sh:ndk-build]`, `[compile-hevtun.sh:cp]`, `[compile-hevtun.sh:rm]`): Creates a temporary workspace via `mktemp -d`, symlinks `hev-socks5-tunnel`, runs `ndk-build` twice, creates `$__dir/libs`, copies built libraries and `libhevsockstun.so` per ABI, and deletes `TMPDIR`.

## Subdirectories & System Boundaries
- [app](./app/README.md): Android application Gradle module (`:app`) containing Play Store (`com.themrvx.kumo`) and F-Droid (`com.themrvx.kumo.fdroid`) distribution flavors, ABI splits, JUnit test setup, and the Kotlin application source tree ([application root package](./app/src/main/java/com/v2ray/ang/README.md)).

## Global Invariants
- **KUMO Product & Localization Boundaries**: Enforced by [verify_invariants.py](./.github/scripts/verify_invariants.py) — `app_name` must remain `"KUMO VPN"` in both locales; `androidResources.localeFilters` and string resources are strictly limited to `"en"` and `"fa"` with 1:1 key parity; `[Language.kt:Language]` contains only `AUTO`, `ENGLISH`, and `PERSIAN`; and `[KumoMainActivity.kt:KumoMainActivity]` is the sole `MAIN`/`LAUNCHER` activity.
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
- Invariant checks: `python3 .github/scripts/verify_invariants.py`
- Unit tests (Play Store & F-Droid): `./gradlew :app:testPlaystoreDebugUnitTest :app:testFdroidDebugUnitTest`
- Kotlin compilation & debug APKs: `./gradlew :app:compilePlaystoreDebugKotlin :app:assemblePlaystoreDebug`

---

## License & Attribution

KUMO VPN is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](./LICENSE) file for the full text.

In accordance with GPL-3.0 and open-source licensing terms, KUMO VPN is a derivative work based on [v2rayNG](https://github.com/2dust/v2rayNG) (licensed under GPL-3.0) and uses the following open-source projects:
- [Xray-core](https://github.com/XTLS/Xray-core) & [AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite)
- [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)
