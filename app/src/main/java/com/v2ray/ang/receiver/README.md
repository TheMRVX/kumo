# receiver

## Overview
Provides Android `BroadcastReceiver` and `AppWidgetProvider` entry points that translate system boot/package-upgrade events, Tasker automation intents, and home-screen widget interactions into `LauncherManager` and `SubscriptionUpdater` operations.

## Interface
- `[BootReceiver.kt:BootReceiver]`: `BroadcastReceiver` overriding `onReceive(context: Context?, intent: Intent?)` to handle `ACTION_BOOT_COMPLETED`, `ACTION_MY_PACKAGE_REPLACED`, and `ACTION_LOCKED_BOOT_COMPLETED`.
- `[TaskerReceiver.kt:TaskerReceiver]`: `BroadcastReceiver` overriding `onReceive(context: Context, intent: Intent?)` to start or stop the service from `AppConfig.TASKER_EXTRA_BUNDLE` extras (`TASKER_EXTRA_BUNDLE_SWITCH`, `TASKER_EXTRA_BUNDLE_GUID`).
- `[WidgetProvider.kt:WidgetProvider]`: `AppWidgetProvider` overriding `onUpdate(context, appWidgetManager, appWidgetIds)` and `onReceive(context, intent)` to toggle the service on `BROADCAST_ACTION_WIDGET_CLICK` and synchronize widget appearance on `BROADCAST_ACTION_ACTIVITY`.

## Invariants
- `[BootReceiver.kt:BootReceiver.onReceive]`: Starts the service only when `context` and `intent.action` are non-null, the action is one of the three supported boot/replace intents, the user is unlocked during `ACTION_LOCKED_BOOT_COMPLETED` (`UserManager.isUserUnlocked`), `MmkvManager.decodeStartOnBoot()` is true, and `MmkvManager.getSelectServer()` is non-empty.
- `[TaskerReceiver.kt:TaskerReceiver.onReceive]`: No-ops when the `switch` extra is null or `guid` is empty; dispatches `LauncherManager.startServiceFromToggle` for `AppConfig.TASKER_DEFAULT_GUID`, `LauncherManager.startService(context, guid)` for a specific GUID when `switch` is true, and `LauncherManager.stopService` when `switch` is false.
- `[WidgetProvider.kt:WidgetProvider.updateWidgetBackground]`: Attaches click `PendingIntent` with `PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT` and maps `MSG_STATE_RUNNING`/`MSG_STATE_START_SUCCESS` to active visuals and `MSG_STATE_NOT_RUNNING`/`MSG_STATE_START_FAILURE`/`MSG_STATE_STOP_SUCCESS` to inactive visuals.

## Side Effects
- `[BootReceiver.kt:BootReceiver.onReceive]`: Reads MMKV boot and selected-server state, starts the core service via `LauncherManager.startService(context)`, triggers `SubscriptionUpdater.sync(context)`, and logs status via `LogUtil`.
- `[TaskerReceiver.kt:TaskerReceiver.onReceive]`: Invokes `LauncherManager.startServiceFromToggle`, `LauncherManager.startService`, or `LauncherManager.stopService`, and logs errors via `LogUtil`.
- `[WidgetProvider.kt:WidgetProvider.onUpdate]` & `[WidgetProvider.kt:WidgetProvider.onReceive]`: Queries `CoreServiceManager.isRunning()`, mutates home-screen `RemoteViews` via `AppWidgetManager.updateAppWidget`, and starts or stops the service via `LauncherManager`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
