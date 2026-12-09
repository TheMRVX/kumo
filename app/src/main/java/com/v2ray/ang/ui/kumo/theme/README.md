# KUMO UI Theme

## Overview
Design tokens, dark OLED Material 3 theme wrapper, reduced-motion detection, bilingual English/Persian typography builders, and locale-aware digit localization utilities shared across all KUMO screens and components.

## Interface
- `[KumoColor.kt:KumoColor]`: OLED obsidian surface palette, WCAG-calibrated Akatsuki brand colors, hairline/focus tokens, typography colors, semantic ping/status colors, and `resolvePingColor(pingMillis: Long): Color`.
- `[KumoColor.kt:KumoSpacing]`, `[KumoColor.kt:KumoRadius]`, `[KumoColor.kt:KumoBorder]`, `[KumoColor.kt:KumoMotion]`, `[KumoColor.kt:KumoLayout]`: Spacing, corner radius/shape, border stroke, animation duration (`FastMs`, `StandardMs`, `EmphasizedMs`, `SplashMs`), and responsive layout/touch-target tokens.
- `[KumoTheme.kt:LocalReducedMotion]`: `CompositionLocal<Boolean>` exposing system reduced-motion state.
- `[KumoTheme.kt:rememberReducedMotion]`: Reads and remembers whether Android animator duration scale is `0f`.
- `[KumoTheme.kt:KumoTheme]`: Top-level Material 3 dark theme wrapper providing `LocalDarkTheme`, `LocalReducedMotion`, `LocalKumoTextStyles`, dark color scheme, shapes, and locale-resolved typography.
- `[KumoTypography.kt:MahoorFontFamily]`, `[KumoTypography.kt:OutfitFontFamily]`, `[KumoTypography.kt:PlusJakartaSansFontFamily]`: Base font families for Persian and English scripts.
- `[KumoTypography.kt:tabular]`: `TextStyle.tabular()` extension setting OpenType `fontFeatureSettings = "tnum"`.
- `[KumoTypography.kt:KumoCustomTextStyles]`, `[KumoTypography.kt:LocalKumoTextStyles]`, `[KumoTypography.kt:KumoTextStyles]`, `[KumoTypography.kt:KumoTypography]`: Custom semantic text styles (`brandWordmark`, `telemetryValue`, `telemetryLabel`, `pingBadge`) and default English Material 3 typography.
- `[KumoTypography.kt:kumoTextStyles]`, `[KumoTypography.kt:kumoTypography]`, `[KumoTypography.kt:rememberKumoTypography]`, `[KumoTypography.kt:rememberKumoTextStyles]`: Locale-aware typography and custom text style factories.
- `[KumoTypography.kt:rememberIsPersianLocale]`, `[KumoTypography.kt:rememberLocalizedProgressText]`, `[KumoTypography.kt:rememberLocalizedDigits]`: Active Persian locale detection and ASCII-to-Persian digit localization composables.
- `[KumoTypography.kt:KumoFontFamilies]`, `[KumoTypography.kt:englishKumoFontFamilies]`, `[KumoTypography.kt:mahoorFallbackFontFamilies]`, `[KumoTypography.kt:resolveKumoFontFamilies]`, `[KumoTypography.kt:localizeDigitsForLocale]` (`internal`): Bilingual fallback font resolution and pure digit localization helpers.

## Invariants
- `[KumoColor.kt:KumoColor.resolvePingColor]`: Maps `< 0L` or `> 650L` to `PingBad`, `<= 350L` to `PingGood`, and `351L..650L` to `PingMedium`.
- `[KumoTheme.kt:KumoTheme]`: Unconditionally provides `LocalDarkTheme provides true` and `KumoDarkColorScheme`; `[KumoTheme.kt:rememberReducedMotion]` defaults to `false` (scale `1f`) on settings read failure and returns `true` only when `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
- `[KumoTypography.kt:resolveKumoFontFamilies]`: Returns `OutfitFontFamily` / `PlusJakartaSansFontFamily` when `!isPersian`; in Persian mode falls back to `MahoorFontFamily` when `resources == null`, `Build.VERSION.SDK_INT < Build.VERSION_CODES.Q`, or fallback construction fails, and builds Latin-primary `Typeface.CustomFallbackBuilder` typefaces with 4-weight Mahoor fallback on API 29+.
- `[KumoTypography.kt:localizeDigitsForLocale]`: Converts ASCII `'0'..'9'` to Persian digits `'\u06F0'..'\u06F9'` only when `locale.language.equals("fa", ignoreCase = true)`, leaving all other locales and characters unchanged.
- `[KumoTypography.kt:kumoTextStyles]` and `[KumoTypography.kt:tabular]`: Enforce `fontFeatureSettings = "tnum"` on numeric telemetry and ping badge styles.

## Side Effects
- `[KumoTheme.kt:rememberReducedMotion]`: Reads `Settings.Global.ANIMATOR_DURATION_SCALE` from `context.contentResolver`.
- `[KumoTheme.kt:KumoTheme]`: Executes a `SideEffect` (outside edit mode) mutating the hosting `Activity` window via `WindowCompat.getInsetsController` to set `isAppearanceLightStatusBars = false` and `isAppearanceLightNavigationBars = false`.
- `[KumoTypography.kt:resolveKumoFontFamilies]`: Reads font resources from `Resources` on API 29+ and caches the built Persian bilingual `KumoFontFamilies` in the `@Volatile` process-wide `cachedPersianBilingualFamilies` field.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
