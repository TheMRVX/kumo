package com.v2ray.ang.ui.kumo.theme

import android.content.res.Resources
import android.graphics.Typeface
import android.graphics.fonts.Font as AndroidFont
import android.graphics.fonts.FontFamily as AndroidFontFamily
import android.graphics.fonts.FontStyle
import android.os.Build
import androidx.annotation.FontRes
import androidx.annotation.RequiresApi
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.v2ray.ang.R

/** Preserved Persian typeface with full 4-weight optical family. */
val MahoorFontFamily = FontFamily(
    Font(R.font.font_mahoor_regular, FontWeight.Normal),
    Font(R.font.font_mahoor_medium, FontWeight.Medium),
    Font(R.font.font_mahoor_semibold, FontWeight.SemiBold),
    Font(R.font.font_mahoor_bold, FontWeight.Bold)
)

/** Geometric display typeface for English wordmarks, headlines, titles, and numeric telemetry. */
val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal)
)

/** Refined contemporary sans-serif for English body copy, controls, and labels. */
val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

/** Adds OpenType tabular figures (`tnum`) so numeric telemetry and ping counters never jitter horizontally. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Immutable
internal data class KumoFontFamilies(
    val displayNormal: FontFamily,
    val displayMedium: FontFamily,
    val displaySemiBold: FontFamily,
    val displayBold: FontFamily,
    val bodyNormal: FontFamily,
    val bodyMedium: FontFamily,
    val bodySemiBold: FontFamily,
    val bodyBold: FontFamily
)

internal fun englishKumoFontFamilies(): KumoFontFamilies = KumoFontFamilies(
    displayNormal = OutfitFontFamily,
    displayMedium = OutfitFontFamily,
    displaySemiBold = OutfitFontFamily,
    displayBold = OutfitFontFamily,
    bodyNormal = PlusJakartaSansFontFamily,
    bodyMedium = PlusJakartaSansFontFamily,
    bodySemiBold = PlusJakartaSansFontFamily,
    bodyBold = PlusJakartaSansFontFamily
)

internal fun mahoorFallbackFontFamilies(): KumoFontFamilies = KumoFontFamilies(
    displayNormal = MahoorFontFamily,
    displayMedium = MahoorFontFamily,
    displaySemiBold = MahoorFontFamily,
    displayBold = MahoorFontFamily,
    bodyNormal = MahoorFontFamily,
    bodyMedium = MahoorFontFamily,
    bodySemiBold = MahoorFontFamily,
    bodyBold = MahoorFontFamily
)

@Volatile
private var cachedPersianBilingualFamilies: KumoFontFamilies? = null

/**
 * Resolves font families for the active locale.
 *
 * In Persian mode on Android 10+ (API 29+), builds script-fallback Typefaces where Latin/English
 * glyphs render with Outfit / Plus Jakarta Sans (matching English mode identically) while
 * Persian/Arabic glyphs fall back natively to the 4-weight Mahoor family.
 *
 * Platform boundary: `Typeface.CustomFallbackBuilder` requires API 29 (`Build.VERSION_CODES.Q`).
 * Prevents `NoClassDefFoundError` on API 24-28 by falling back to `MahoorFontFamily`.
 * Remove the API < 29 fallback branch once `minSdk` is raised to 29 or higher.
 */
internal fun resolveKumoFontFamilies(
    isPersian: Boolean,
    resources: Resources? = null
): KumoFontFamilies {
    if (!isPersian) return englishKumoFontFamilies()
    if (resources == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return mahoorFallbackFontFamilies()
    }
    cachedPersianBilingualFamilies?.let { return it }
    return runCatching {
        buildPersianBilingualFontFamilies(resources)
    }.getOrElse {
        mahoorFallbackFontFamilies()
    }.also { built ->
        cachedPersianBilingualFamilies = built
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun buildPersianBilingualFontFamilies(resources: Resources): KumoFontFamilies {
    val persianFallback = AndroidFontFamily.Builder(
        AndroidFont.Builder(resources, R.font.font_mahoor_regular)
            .setWeight(FontStyle.FONT_WEIGHT_NORMAL)
            .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
            .build()
    )
        .addFont(
            AndroidFont.Builder(resources, R.font.font_mahoor_medium)
                .setWeight(FontStyle.FONT_WEIGHT_MEDIUM)
                .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                .build()
        )
        .addFont(
            AndroidFont.Builder(resources, R.font.font_mahoor_semibold)
                .setWeight(FontStyle.FONT_WEIGHT_SEMI_BOLD)
                .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                .build()
        )
        .addFont(
            AndroidFont.Builder(resources, R.font.font_mahoor_bold)
                .setWeight(FontStyle.FONT_WEIGHT_BOLD)
                .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                .build()
        )
        .build()

    val displayBase = buildLatinWithPersianFallback(
        resources = resources,
        latinFontRes = R.font.outfit,
        persianFallback = persianFallback
    )
    val bodyBase = buildLatinWithPersianFallback(
        resources = resources,
        latinFontRes = R.font.plus_jakarta_sans,
        persianFallback = persianFallback
    )

    return KumoFontFamilies(
        displayNormal = FontFamily(Typeface.create(displayBase, FontStyle.FONT_WEIGHT_NORMAL, false)),
        displayMedium = FontFamily(Typeface.create(displayBase, FontStyle.FONT_WEIGHT_MEDIUM, false)),
        displaySemiBold = FontFamily(Typeface.create(displayBase, FontStyle.FONT_WEIGHT_SEMI_BOLD, false)),
        displayBold = FontFamily(Typeface.create(displayBase, FontStyle.FONT_WEIGHT_BOLD, false)),
        bodyNormal = FontFamily(Typeface.create(bodyBase, FontStyle.FONT_WEIGHT_NORMAL, false)),
        bodyMedium = FontFamily(Typeface.create(bodyBase, FontStyle.FONT_WEIGHT_MEDIUM, false)),
        bodySemiBold = FontFamily(Typeface.create(bodyBase, FontStyle.FONT_WEIGHT_SEMI_BOLD, false)),
        bodyBold = FontFamily(Typeface.create(bodyBase, FontStyle.FONT_WEIGHT_BOLD, false))
    )
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun buildLatinWithPersianFallback(
    resources: Resources,
    @FontRes latinFontRes: Int,
    persianFallback: AndroidFontFamily
): Typeface {
    val latinPrimary = AndroidFontFamily.Builder(
        AndroidFont.Builder(resources, latinFontRes)
            .setWeight(FontStyle.FONT_WEIGHT_NORMAL)
            .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
            .build()
    ).build()

    return Typeface.CustomFallbackBuilder(latinPrimary)
        .addCustomFallback(persianFallback)
        .build()
}

@Immutable
data class KumoCustomTextStyles(
    val brandWordmark: TextStyle,
    val telemetryValue: TextStyle,
    val telemetryLabel: TextStyle,
    val pingBadge: TextStyle
)

fun kumoTextStyles(isPersian: Boolean): KumoCustomTextStyles =
    kumoTextStyles(
        families = resolveKumoFontFamilies(isPersian = isPersian),
        isPersian = isPersian
    )

internal fun kumoTextStyles(
    families: KumoFontFamilies,
    isPersian: Boolean
): KumoCustomTextStyles = KumoCustomTextStyles(
    brandWordmark = TextStyle(
        fontFamily = families.displayBold,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 2.6.sp
    ),
    telemetryValue = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    telemetryLabel = TextStyle(
        fontFamily = families.bodyMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = if (isPersian) 0.8.sp else 0.9.sp
    ),
    pingBadge = TextStyle(
        fontFamily = families.displayMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

fun kumoTypography(isPersian: Boolean): Typography =
    kumoTypography(families = resolveKumoFontFamilies(isPersian = isPersian))

internal fun kumoTypography(families: KumoFontFamilies): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = families.displayBold,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = families.displayBold,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = families.displayBold,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.15).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = families.displayBold,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = families.displaySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = families.bodyNormal,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = families.bodyNormal,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = families.bodyNormal,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = families.bodySemiBold,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = families.bodyMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = families.bodyMedium,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    )
)

private val EnglishKumoTypography: Typography = kumoTypography(isPersian = false)
private val EnglishKumoTextStyles: KumoCustomTextStyles = kumoTextStyles(isPersian = false)

val LocalKumoTextStyles = staticCompositionLocalOf { EnglishKumoTextStyles }

/** Default typography (English) for non-themed contexts and previews. */
val KumoTypography: Typography = EnglishKumoTypography

@Composable
fun rememberIsPersianLocale(): Boolean {
    val configuration = LocalConfiguration.current
    return remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0]?.language.equals("fa", ignoreCase = true)
    }
}

/**
 * Converts ASCII digits (`0`-`9`) to Persian digits (`۰`-`۹`) when the active locale is Persian,
 * ensuring server test counters (e.g. `3 / 12` -> `۳ / ۱۲`) remain consistent with localized counts.
 */
internal fun localizeDigitsForLocale(text: String, locale: java.util.Locale): String {
    if (!locale.language.equals("fa", ignoreCase = true)) return text
    val builder = StringBuilder(text.length)
    for (ch in text) {
        if (ch in '0'..'9') {
            builder.append(('\u06F0'.code + (ch - '0')).toChar())
        } else {
            builder.append(ch)
        }
    }
    return builder.toString()
}

@Composable
fun rememberLocalizedProgressText(progressText: String?): String? {
    if (progressText.isNullOrBlank()) return progressText
    val configuration = LocalConfiguration.current
    return remember(progressText, configuration) {
        val locale = ConfigurationCompat.getLocales(configuration)[0] ?: java.util.Locale.getDefault()
        localizeDigitsForLocale(progressText, locale)
    }
}

/**
 * Localizes ASCII digits (`0`-`9`) to Persian digits (`۰`-`۹`) in Persian mode while keeping
 * Latin digits in English mode, ensuring a single consistent digit system across metrics.
 */
@Composable
fun rememberLocalizedDigits(text: String): String {
    if (text.isEmpty()) return text
    val configuration = LocalConfiguration.current
    return remember(text, configuration) {
        val locale = ConfigurationCompat.getLocales(configuration)[0] ?: java.util.Locale.getDefault()
        localizeDigitsForLocale(text, locale)
    }
}

@Composable
fun rememberKumoTypography(isPersian: Boolean = rememberIsPersianLocale()): Typography {
    if (!isPersian) return EnglishKumoTypography
    val resources = LocalResources.current
    return remember(isPersian, resources) {
        kumoTypography(families = resolveKumoFontFamilies(isPersian = true, resources = resources))
    }
}

@Composable
fun rememberKumoTextStyles(isPersian: Boolean = rememberIsPersianLocale()): KumoCustomTextStyles {
    if (!isPersian) return EnglishKumoTextStyles
    val resources = LocalResources.current
    return remember(isPersian, resources) {
        kumoTextStyles(
            families = resolveKumoFontFamilies(isPersian = true, resources = resources),
            isPersian = true
        )
    }
}

object KumoTextStyles {
    val brandWordmark: TextStyle
        @Composable get() = LocalKumoTextStyles.current.brandWordmark

    val telemetryValue: TextStyle
        @Composable get() = LocalKumoTextStyles.current.telemetryValue

    val telemetryLabel: TextStyle
        @Composable get() = LocalKumoTextStyles.current.telemetryLabel

    val pingBadge: TextStyle
        @Composable get() = LocalKumoTextStyles.current.pingBadge
}
