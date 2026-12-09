# contracts

## Overview
Defines the pure Kotlin interface contracts shared between the core lifecycle orchestration package (`com.v2ray.ang.core`) and service implementations (`com.v2ray.ang.service`) for core-hosting Android services, tun2socks tunnel control, and browser dialer forwarding.

## Interface
- `[IDialerService.kt:IDialerService]`: Contract for browser dialer transports exposing `start(context: Context, dialerAddr: String)` and `stop()`.
- `[ServiceControl.kt:ServiceControl]`: Contract implemented by core-hosting services exposing `getService(): Service`, `startService()`, `stopService()`, `vpnProtect(socket: Int): Boolean`, and `setUnderlyingNetworks(networks: Array<Network>?): Boolean = false`.
- `[Tun2SocksControl.kt:Tun2SocksControl]`: Contract for tun2socks implementations exposing `startTun2Socks()` and `stopTun2Socks()`.

## Invariants
- `[ServiceControl.kt:ServiceControl.setUnderlyingNetworks]`: Defaults to returning `false` so non-VPN run modes (proxy-only and root) that have no `VpnService` interface do not claim to bind underlying networks.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
