# ui/base

## Overview
Shared Jetpack Compose `AppCompatActivity` and `AndroidViewModel` base classes and UI event marker interfaces for the `com.v2ray.ang.ui` package. Centralizes edge-to-edge theming, foreground toast window tracking, locale synchronization, activity-result helper wiring, coroutine loading state, and one-shot ViewModel event emission.

## Interface
- `[BaseComponentActivity.kt:BaseComponentActivity]` — abstract `AppCompatActivity` exposing `protected abstract fun ScreenContent()` rendered inside `AppTheme` after `enableEdgeToEdge()`, managing foreground toast window tracking across `onCreate`, `onStart`, `onStop`, and `onDestroy`.
- `[HelperBaseComponentActivity.kt:HelperBaseComponentActivity]` — abstract `BaseComponentActivity` subclass exposing protected `checkAndRequestPermission(permissionType: PermissionType, onGranted: () -> Unit)`, `launchFileChooser(mimeType: String = "*/*", onResult: (Uri?) -> Unit)`, `launchCreateDocument(fileName: String, onResult: (Uri?) -> Unit)`, and `launchQRCodeScanner(onResult: (String?) -> Unit)` backed by `FileChooserHelper`, `PermissionHelper`, and `QRCodeScannerHelper`.
- `[BaseViewModel.kt:BaseViewModel]` — abstract `AndroidViewModel` exposing `isLoading: StateFlow<Boolean>`, `viewModelEvent: Flow<ViewModelEvent>`, protected `app: AngApplication`, protected `localizedContext: Context`, protected `launchLoading(block: suspend CoroutineScope.() -> Unit)`, toast helpers (`toast`, `toastSuccess`, `toastError` for `Int` resource IDs and `String`), localized string helpers (`getString`, `getQuantityString`), and `finishActivity()`.
- `[ViewModelEvent.kt:ViewModelEvent]` — base marker interface for one-shot ViewModel UI events.
- `[ViewModelEvent.kt:BaseViewModelEvent]` — `ViewModelEvent` sub-interface defining `BaseViewModelEvent.FinishActivity`.

## Invariants
- `[BaseComponentActivity.kt:enterForegroundToastWindow]` / `[BaseComponentActivity.kt:exitForegroundToastWindow]` — `isForegroundToastTracked` guards foreground toast registration so `KumoToastManager.onForegroundActivityEntered()` and `onForegroundActivityExited()` are strictly paired across `onCreate`/`onStart` and `onStop`/`onDestroy`.
- `[BaseViewModel.kt:app]` — `application` supplied to `BaseViewModel` must be an `AngApplication` instance (enforced via `application as AngApplication` on lazy initialization).
- `[BaseViewModel.kt:launchLoading]` — `_isLoading` is always reset to `false` in a `finally` block even if `block` throws or is cancelled.
- `[HelperBaseComponentActivity.kt:onCreate]` — `fileChooser`, `permissionRequester`, and `qrCodeScanner` are `lateinit` helpers initialized in `onCreate`; helper methods must not be invoked before `super.onCreate`.

## Side Effects
- `[BaseComponentActivity.kt:onCreate]` — registers foreground toast window presence with `KumoToastManager.onForegroundActivityEntered()`, applies locale configuration via `AppLocaleManager.onActivityCreated(this)`, calls `enableEdgeToEdge()`, and installs Compose content via `setContent`.
- `[BaseComponentActivity.kt:onStart]` / `[BaseComponentActivity.kt:onStop]` / `[BaseComponentActivity.kt:onDestroy]` — mutates global foreground activity tracking in `KumoToastManager`.
- `[HelperBaseComponentActivity.kt:onCreate]` — registers Android Activity Result launchers through `FileChooserHelper`, `PermissionHelper`, and `QRCodeScannerHelper`; calling `checkAndRequestPermission`, `launchFileChooser`, `launchCreateDocument`, or `launchQRCodeScanner` launches system permission dialogs, Storage Access Framework pickers, or camera QR scanner flows.
- `[BaseViewModel.kt:toast]` / `[BaseViewModel.kt:toastSuccess]` / `[BaseViewModel.kt:toastError]` — emits user-facing toast notifications via `localizedContext` (for resource IDs) or `app` (for raw strings).
- `[BaseViewModel.kt:finishActivity]` — launches a coroutine in `viewModelScope` to emit `BaseViewModelEvent.FinishActivity` to `_viewModelEvent`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
