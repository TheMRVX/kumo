# Android Framework Helpers (`helper`)

## Overview

Package `com.v2ray.ang.helper` encapsulates Android activity-result launchers, inter-component broadcast and service messaging, and shared notification channel/builder management for `CoreTestService`, `SubscriptionUpdateService`, `NotificationManager`, and UI activities.

## Interface

- `[FileChooserHelper.kt:FileChooserHelper]`: Activity-scoped SAF helper exposing `launch(mimeType: String = "*/*", onResult: (Uri?) -> Unit)` (`ACTION_GET_CONTENT`) and `createDocument(fileName: String, onResult: (Uri?) -> Unit)` (`CreateDocument`).
- `[MessageHelper.kt:MessageHelper]`: Singleton exposing `EXTRA_REQUEST_ID`, broadcast dispatchers (`sendMsg2Service`, `sendMsg2UI`, internal `sendMsg2ServiceForResult`), and service command dispatchers (`sendMsg2TestService`, `sendMsg2SubscriptionService`).
- `[NotificationHelper.kt:NotificationHelper]`: Singleton exposing regular and foreground notification helpers (`notify`, `updateNotification`, `startForeground`, `stopForeground`, `cancel`) and internal `ensureNotificationChannel`.
- `[PermissionHelper.kt:PermissionHelper]`: Activity-scoped runtime permission helper exposing `request(permissionType: PermissionType, onGranted: () -> Unit)`.
- `[QRCodeScannerHelper.kt:QRCodeScannerHelper]`: Activity-scoped QR scanner launcher exposing `launch(onResult: (String?) -> Unit)`.

## Invariants

- `[FileChooserHelper.kt:FileChooserHelper]`, `[PermissionHelper.kt:PermissionHelper]`, & `[QRCodeScannerHelper.kt:QRCodeScannerHelper]`: Register `ActivityResultLauncher` instances during construction (requiring instantiation before the host `ComponentActivity` reaches `STARTED`), hold at most one pending callback per launcher, and null out the callback after delivery.
- `[FileChooserHelper.kt:FileChooserHelper.createDocument]`: Registers `ActivityResultContracts.CreateDocument` with fixed MIME type `"application/zip"`.
- `[MessageHelper.kt:MessageHelper]`: Restricts broadcast intents to `AppConfig.ANG_PACKAGE`; starts `CoreTestService` (`MSG_MEASURE_CONFIG_START`) and `SubscriptionUpdateService` (`MSG_SUB_UPDATE_START`) with `ContextCompat.startForegroundService` on API 26+ and `ctx.startService` below; handles `MSG_MEASURE_CONFIG_CANCEL` and `MSG_SUB_UPDATE_CANCEL` via `ctx.stopService` without waking stopped services; emits `MSG_MEASURE_CONFIG_CANCEL` to UI if starting `CoreTestService` throws; and in `sendMsg2ServiceForResult` sends an ordered broadcast initialized to `Activity.RESULT_CANCELED`, treating only `Activity.RESULT_OK` as handled.
- `[NotificationHelper.kt:NotificationHelper]`: Creates or renames `NotificationChannel`s only on API 26+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.O`), resolves channel names via `AppLocaleManager.localizedContext`, defaults new channels to `Notification.VISIBILITY_PRIVATE` and `NotificationManager.IMPORTANCE_LOW` (for `NotificationChannelType`), and falls back to `R.string.app_name` when `title` is empty.
- `[PermissionHelper.kt:PermissionHelper.request]`: Invokes `onGranted` synchronously without launching the system prompt when `ContextCompat.checkSelfPermission` already reports `PERMISSION_GRANTED`.
- `[QRCodeScannerHelper.kt:QRCodeScannerHelper]`: Extracts `"SCAN_RESULT"` only when `result.resultCode == Activity.RESULT_OK`, otherwise passes `null`.

## Side Effects

- `[FileChooserHelper.kt:FileChooserHelper]`, `[PermissionHelper.kt:PermissionHelper]`, & `[QRCodeScannerHelper.kt:QRCodeScannerHelper]`: Launch system chooser, runtime permission, or `ScannerActivity` intents; display toasts on missing file manager or denied permissions; and log `ActivityNotFoundException` via `LogUtil.e`.
- `[MessageHelper.kt:MessageHelper]`: Sends Android broadcasts (`sendBroadcast`, `sendOrderedBroadcast`), starts/stops `CoreTestService` and `SubscriptionUpdateService`, and logs dispatch exceptions via `LogUtil.e`.
- `[NotificationHelper.kt:NotificationHelper]`: Caches `NotificationManager` and per-ID `NotificationCompat.Builder` instances in process memory, creates or renames OS notification channels, posts/updates/cancels Android notifications, and toggles service foreground state (`startForeground`/`stopForeground`).

## Verification

- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
