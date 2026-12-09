# root

## Overview
Implements root (`su`) availability probing, bounded subprocess and shell script execution, system-wide root transparent proxying via the bundled `hev-socks5-tunnel` binary and `iptables`/`ip6tables`/`ip rule` chains, and optional tethered LAN/USB client sharing.

## Interface
- `[RootLanSharing.kt:RootLanSharing]`: Singleton coordinating optional VPN-mode tethered client sharing via `startClientSharing(context: Context): Boolean` and `stopClientSharing(context: Context)`.
- `[RootManager.kt:RootManager]`: Singleton root detector exposing `cachedRoot(): Boolean`, `isRootAvailable(forceRefresh: Boolean = false): Boolean`, and `suspend fun refresh(): Boolean`.
- `[RootProcessRunner.kt:RootProcessRunner]`: Internal singleton running bounded external commands via `run(command: List<String>, timeoutMillis: Long, outputLimit: Int = 65536): Outcome` and `data class Outcome(val code: Int, val output: String)`.
- `[RootProxyManager.kt:RootProxyManager]`: Singleton managing root tun2socks and netfilter/policy-routing setup and teardown via `start(context: Context): Boolean`, `startClientSharing(context: Context): Boolean`, and `stop(context: Context)`; file also defines internal `String.toSingleQuotedYamlScalar(): String`.
- `[RootShell.kt:RootShell]`: Singleton executing private shell scripts under `su` via `runScript(context: Context, name: String, script: String): Result` and `data class Result(val code: Int, val output: String)` with `val success: Boolean`.

## Invariants
- `[RootLanSharing.kt:RootLanSharing.startClientSharing]` & `[RootLanSharing.kt:RootLanSharing.stopClientSharing]`: Short-circuits unless `PREF_ROOT_LAN_SHARING` and `RootManager.cachedRoot()` are both true; rejects overlapping starts while `lanShareJob != null`; `stopClientSharing` awaits `lanShareJob?.cancelAndJoin()` via `runBlocking` before calling `RootProxyManager.stop(context)` so async setup cannot re-install rules after teardown.
- `[RootManager.kt:RootManager.cachedRoot]` & `[RootManager.kt:RootManager.isRootAvailable]`: `cachedRoot()` returns `false` when never probed; `probe()` succeeds only if `su -c "id -u"` exits `0` within 10,000 ms with `"0"` as its last non-blank output line.
- `[RootProcessRunner.kt:RootProcessRunner.run]`: Polls exit status and reads only `available()` bytes up to `outputLimit` until `timeoutMillis` expires (supporting API 24–25 without `Process.waitFor(timeout, unit)`), destroys the process on timeout (`code == -1`), and closes all process streams in `finally`.
- `[RootProxyManager.kt:RootProxyManager.start]` & `[RootProxyManager.kt:RootProxyManager.startClientSharing]`: Always executes `teardown(context)` before installing rules and rolls back via `teardown(context)` on failure; scopes all netfilter and routing state to dedicated chains and `ROOT_ROUTE_TABLE` so `stop(context)` is safe to call repeatedly.
- `[RootProxyManager.kt:RootProxyManager.buildTun2socksSetup]` & `[RootProxyManager.kt:RootProxyManager.buildMangleMarking]` & `[RootProxyManager.kt:RootProxyManager.buildV6Blackhole]`: Writes SOCKS credentials only to app-private `tun2socks.yml` via `AtomicFile` (never into `setup_rules.sh`); exempts `appUid` and `FWMARK` to prevent routing loops; marks port-53 DNS before private CIDR returns; fails closed (marks/rejects nothing) in per-app allow mode when `selectedUids` is empty; rejects native IPv6 when IPv6 proxying is disabled.
- `[RootShell.kt:RootShell.runScript]`: Sets script files to owner-only read/write permissions and runs them under `timeout -s TERM -k 2 25 sh '<safePath>'` (inside a 30 s `RootProcessRunner` timeout) so timed-out setup shells exit before rollback runs.

## Side Effects
- `[RootLanSharing.kt:RootLanSharing.startClientSharing]` & `[RootLanSharing.kt:RootLanSharing.stopClientSharing]`: Launches a `Dispatchers.IO` coroutine to install client sharing and blocks the caller thread via `runBlocking` during stop to join cancellation and run teardown.
- `[RootManager.kt:RootManager.isRootAvailable]` & `[RootManager.kt:RootManager.refresh]`: Spawns `su -c "id -u"` subprocesses, mutates `@Volatile cached`, and logs via `LogUtil`.
- `[RootProcessRunner.kt:RootProcessRunner.run]`: Spawns OS subprocesses via `ProcessBuilder`, sleeps in 10 ms polling loops, destroys timed-out processes, and closes process streams.
- `[RootProxyManager.kt:RootProxyManager.start]` / `startClientSharing` / `stop`: Creates `<filesDir>/<ROOT_RUNTIME_DIR>`, atomically writes `tun2socks.yml`, spawns background `ROOT_TUN2SOCKS_BIN` (`libhevsockstun.so`) and an OOM-score re-pin loop writing `/proc/<pid>/oom_score_adj`, creates `/dev/net/tun` if missing, mutates kernel `rp_filter` and `ip_forward` sysctls, brings `ROOT_TUN_NAME` up/down, modifies `iptables`/`ip6tables`/`ip route`/`ip rule` tables, kills helper PIDs, and removes PID files.
- `[RootShell.kt:RootShell.runScript]`: Creates `<filesDir>/<ROOT_RUNTIME_DIR>`, writes shell scripts with owner-only permissions, executes `su -c ...` via `RootProcessRunner`, and logs failures via `LogUtil`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
