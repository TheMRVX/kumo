package com.v2ray.ang.ui.kumo

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.v2ray.ang.ui.kumo.theme.KumoFontFamilies
import com.v2ray.ang.ui.kumo.theme.MahoorFontFamily
import com.v2ray.ang.ui.kumo.theme.OutfitFontFamily
import com.v2ray.ang.ui.kumo.theme.PlusJakartaSansFontFamily
import com.v2ray.ang.ui.kumo.theme.kumoTextStyles
import com.v2ray.ang.ui.kumo.theme.kumoTypography
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KumoTypographyTest {

    @Test
    fun persianLocaleFallbackPreservesMahoorFontAcrossAllStyles() {
        val typography = kumoTypography(isPersian = true)
        val customStyles = kumoTextStyles(isPersian = true)

        assertEquals(MahoorFontFamily, typography.displayLarge.fontFamily)
        assertEquals(MahoorFontFamily, typography.headlineLarge.fontFamily)
        assertEquals(MahoorFontFamily, typography.titleMedium.fontFamily)
        assertEquals(MahoorFontFamily, typography.bodyLarge.fontFamily)
        assertEquals(MahoorFontFamily, typography.labelMedium.fontFamily)

        assertEquals(MahoorFontFamily, customStyles.brandWordmark.fontFamily)
        assertEquals(MahoorFontFamily, customStyles.telemetryValue.fontFamily)
        assertEquals(MahoorFontFamily, customStyles.telemetryLabel.fontFamily)
        assertEquals(MahoorFontFamily, customStyles.pingBadge.fontFamily)
        assertEquals(2.6.sp, customStyles.brandWordmark.letterSpacing)
    }

    @Test
    fun englishLocaleUsesOutfitDisplayAndPlusJakartaSansBody() {
        val typography = kumoTypography(isPersian = false)
        val customStyles = kumoTextStyles(isPersian = false)

        assertEquals(OutfitFontFamily, typography.displayLarge.fontFamily)
        assertEquals(OutfitFontFamily, typography.headlineLarge.fontFamily)
        assertEquals(OutfitFontFamily, typography.titleMedium.fontFamily)
        assertEquals(PlusJakartaSansFontFamily, typography.bodyLarge.fontFamily)
        assertEquals(PlusJakartaSansFontFamily, typography.labelMedium.fontFamily)

        assertEquals(OutfitFontFamily, customStyles.brandWordmark.fontFamily)
        assertEquals(OutfitFontFamily, customStyles.telemetryValue.fontFamily)
        assertEquals(PlusJakartaSansFontFamily, customStyles.telemetryLabel.fontFamily)
        assertEquals(OutfitFontFamily, customStyles.pingBadge.fontFamily)
        assertEquals(2.6.sp, customStyles.brandWordmark.letterSpacing)
    }

    @Test
    fun bilingualFontFamiliesAssignWeightMatchedDisplayAndBodyRoles() {
        val bilingualFamilies = KumoFontFamilies(
            displayNormal = FontFamily.SansSerif,
            displayMedium = FontFamily.Serif,
            displaySemiBold = FontFamily.Monospace,
            displayBold = FontFamily.Cursive,
            bodyNormal = OutfitFontFamily,
            bodyMedium = PlusJakartaSansFontFamily,
            bodySemiBold = MahoorFontFamily,
            bodyBold = FontFamily.Default
        )

        val typography = kumoTypography(families = bilingualFamilies)
        val customStyles = kumoTextStyles(families = bilingualFamilies, isPersian = true)

        assertEquals(bilingualFamilies.displayBold, typography.displayLarge.fontFamily)
        assertEquals(bilingualFamilies.displaySemiBold, typography.titleMedium.fontFamily)
        assertEquals(bilingualFamilies.bodyNormal, typography.bodyLarge.fontFamily)
        assertEquals(bilingualFamilies.bodySemiBold, typography.labelLarge.fontFamily)
        assertEquals(bilingualFamilies.bodyMedium, typography.labelMedium.fontFamily)

        assertEquals(bilingualFamilies.displayBold, customStyles.brandWordmark.fontFamily)
        assertEquals(bilingualFamilies.displaySemiBold, customStyles.telemetryValue.fontFamily)
        assertEquals(bilingualFamilies.bodyMedium, customStyles.telemetryLabel.fontFamily)
        assertEquals(bilingualFamilies.displayMedium, customStyles.pingBadge.fontFamily)
    }
}
