# extension

## Overview
Kotlin extension functions and helper utilities covering in-place list reordering, string and URL manipulation, pattern matching, unified in-app/system Toast dispatching, byte/speed formatting, `URI` host normalization, API-level-safe `Serializable` extraction from `Bundle`/`Intent`, `EConfigType` classification, and `Duration`-based coroutine `delay` wrappers.

## Interface
- `[ListExt.kt:moveItem]`: `internal fun <T> MutableList<T>.moveItem(fromIndex: Int, toIndex: Int): Boolean` moving an element across indices while preserving relative order of remaining items.
- `[StringExt.kt:removeWhiteSpace]`: `fun String?.removeWhiteSpace(): String?` stripping `" "` characters.
- `[StringExt.kt:nullIfBlank]`: `fun String?.nullIfBlank(): String?` returning `null` for null or blank strings.
- `[StringExt.kt:toLongEx]`: `fun String.toLongEx(): Long` converting to `Long` or returning `0`.
- `[StringExt.kt:isNotNullEmpty]`: `fun CharSequence?.isNotNullEmpty(): Boolean` returning `!this.isNullOrBlank()`.
- `[StringExt.kt:concatUrl]`: `fun String.concatUrl(vararg paths: String): String` joining trimmed path segments with `'/'`.
- `[StringExt.kt:matchesPattern]`: `fun String.matchesPattern(regex: Regex?, keyword: String?, ignoreCase: Boolean = true): Boolean` matching via `regex` or literal substring.
- `[ToastExt.kt:normalizeToastMessage]`: `internal fun normalizeToastMessage(message: CharSequence, type: ToastType, fallbackErrorMessage: String): String?` normalizing toast text and applying error fallback.
- `[ToastExt.kt:dispatchInAppToast]`: `internal fun dispatchInAppToast(message: CharSequence, type: ToastType, long: Boolean = false, fallbackErrorMessage: String = "", tryKumoToast: (String, KumoToastType, Boolean) -> Boolean = KumoToastManager::tryShow): Boolean` routing normalized toasts to `KumoToastManager`.
- `[ToastExt.kt:toast]`, `[ToastExt.kt:toastSuccess]`, `[ToastExt.kt:toastError]`, `[ToastExt.kt:toastInfo]`: `Context` extension overloads accepting resource `Int` or `CharSequence` and `long: Boolean = false`.
- `[_Ext.kt:THRESHOLD]` / `[_Ext.kt:DIVISOR]`: Byte-scaling constants (`1000L` and `1024.0`).
- `[_Ext.kt:toSpeedString]` / `[_Ext.kt:toTrafficString]`: `Long` extensions formatting traffic sizes (`B`..`PB`) and transfer speeds (`.../s`).
- `[_Ext.kt:idnHost]`: `val URI.idnHost: String` returning `URI.host` with `[` and `]` removed (or empty string if null).
- `[_Ext.kt:serializable]`: Reified `Bundle.serializable<T : Serializable>(key: String): T?` and `Intent.serializable<T : Serializable>(key: String): T?` compatibility accessors.
- `[_Ext.kt:isGroupType]` / `[_Ext.kt:isComplexType]`: `EConfigType` classification predicates.
- `[_Ext.kt:delay]`: Suspending `delay(millis: Int)` and `delay(millis: Long)` shorthands delegating to `kotlinx.coroutines.delay(Duration)`.

## Invariants
- `[ListExt.kt:moveItem]`: Leaves the list unchanged and returns `false` if `fromIndex` or `toIndex` is out of `indices` or `fromIndex == toIndex`.
- `[StringExt.kt:removeWhiteSpace]`: Strips only ASCII space `" "` characters (not other whitespace) and preserves `null`.
- `[StringExt.kt:isNotNullEmpty]`: Treats whitespace-only sequences as empty via `!this.isNullOrBlank()`.
- `[StringExt.kt:matchesPattern]`: Returns `true` whenever `keyword.isNullOrEmpty()`; otherwise prefers `regex.containsMatchIn(this)` over `this.contains(keyword, ignoreCase)`.
- `[ToastExt.kt:normalizeToastMessage]` / `[ToastExt.kt:dispatchInAppToast]`: Suppresses blank messages except for `ToastType.ERROR` when a non-blank `fallbackErrorMessage` (such as `R.string.toast_failure`) is available; returns `true` when suppressed so callers skip system `Toast` fallback; maps both `ToastType.INFO` and `ToastType.NORMAL` to `KumoToastType.INFO`.
- `[_Ext.kt:toTrafficString]`: Advances unit from `"B"` through `"PB"` by dividing by `DIVISOR` (`1024.0`) while `size >= THRESHOLD` (`1000L`), formatting with `Locale.getDefault()` as `"%.1f %s"`.
- `[_Ext.kt:serializable]`: Uses typed `getSerializable(key, T::class.java)` / `getSerializableExtra(key, T::class.java)` on `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` and falls back to deprecated untyped lookup cast with `as? T` on lower API levels.
- `[_Ext.kt:isGroupType]` / `[_Ext.kt:isComplexType]`: `isGroupType()` returns `true` only for `POLICYGROUP` and `PROXYCHAIN`; `isComplexType()` returns `true` only for `CUSTOM`, `POLICYGROUP`, and `PROXYCHAIN`.

## Side Effects
- `[ListExt.kt:moveItem]`: Mutates the receiver `MutableList` in place (`removeAt` followed by `add`).
- `[ToastExt.kt:toast]`, `[ToastExt.kt:toastSuccess]`, `[ToastExt.kt:toastError]`, `[ToastExt.kt:toastInfo]`: Attempts in-app display through `KumoToastManager.tryShow`; if unhandled, posts to the Android main `Looper` (`Handler(Looper.getMainLooper())`) to display an `android.widget.Toast` on `applicationContext`.
- `[_Ext.kt:delay]`: Suspends the calling coroutine for the given millisecond duration via `kotlinx.coroutines.delay`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
