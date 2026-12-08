package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.kumo.theme.MahoorFontFamily
import com.v2ray.ang.ui.kumo.theme.OutfitFontFamily
import com.v2ray.ang.ui.kumo.theme.PlusJakartaSansFontFamily
import com.v2ray.ang.ui.kumo.theme.rememberIsPersianLocale

internal fun resolveInitialOnboardingLanguageCode(isDevicePersian: Boolean): String =
    if (isDevicePersian) Language.PERSIAN.code else Language.ENGLISH.code

internal fun resolveLanguageOnboardingContinueLabelRes(selectedLanguageCode: String): Int =
    if (selectedLanguageCode == Language.PERSIAN.code) {
        R.string.kumo_lang_onboarding_continue_fa
    } else {
        R.string.kumo_lang_onboarding_continue_en
    }

@Composable
fun KumoLanguageOnboardingScreen(
    onConfirmLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDevicePersian = rememberIsPersianLocale()
    val reducedMotion = LocalReducedMotion.current
    var selectedLanguageCode by rememberSaveable {
        mutableStateOf(resolveInitialOnboardingLanguageCode(isDevicePersian))
    }

    val isPersianSelected = selectedLanguageCode == Language.PERSIAN.code
    val selectedStateDesc = stringResource(R.string.kumo_state_selected)
    val continueLabel = stringResource(resolveLanguageOnboardingContinueLabelRes(selectedLanguageCode))

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("kumo_language_onboarding_screen")
            .background(KumoColor.PureBlack)
            .drawBehind {
                // Subtle ambient Akatsuki crimson aura anchored near the brand cloud emblem
                val glowCenter = Offset(size.width * 0.5f, size.height * 0.24f)
                val glowRadius = size.minDimension * 0.72f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KumoColor.AkatsukiRed.copy(alpha = 0.20f),
                            KumoColor.AkatsukiRed.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(KumoSpacing.lg))

            // Brand emblem & bilingual heading
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .drawBehind {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        KumoColor.AkatsukiRed.copy(alpha = 0.42f),
                                        KumoColor.AkatsukiRed.copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.52f
                                ),
                                radius = size.minDimension * 0.52f,
                                center = center
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kumo_cloud),
                        contentDescription = null,
                        modifier = Modifier
                            .size(82.dp)
                            .absoluteOffset(x = (-2.5).dp, y = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                Text(
                    text = "KUMO",
                    style = KumoTextStyles.brandWordmark,
                    color = KumoColor.TextPrimary
                )

                Spacer(modifier = Modifier.height(KumoSpacing.xxl))

                Text(
                    text = stringResource(R.string.kumo_lang_onboarding_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = KumoColor.TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.kumo_lang_onboarding_subtitle_alt),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (isDevicePersian) PlusJakartaSansFontFamily else MahoorFontFamily
                    ),
                    color = KumoColor.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(KumoSpacing.section))

            // Tactile language cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(KumoSpacing.md)
            ) {
                LanguageOptionCard(
                    monogram = stringResource(R.string.kumo_lang_english),
                    title = stringResource(R.string.kumo_lang_onboarding_english_native),
                    subtitle = stringResource(R.string.kumo_lang_onboarding_english_desc),
                    titleFontFamily = OutfitFontFamily,
                    bodyFontFamily = PlusJakartaSansFontFamily,
                    cardLayoutDirection = LayoutDirection.Ltr,
                    isSelected = !isPersianSelected,
                    selectedStateDesc = selectedStateDesc,
                    reducedMotion = reducedMotion,
                    testTag = "kumo_onboarding_lang_en",
                    onClick = { selectedLanguageCode = Language.ENGLISH.code }
                )

                LanguageOptionCard(
                    monogram = stringResource(R.string.kumo_lang_persian),
                    title = stringResource(R.string.kumo_lang_onboarding_persian_native),
                    subtitle = stringResource(R.string.kumo_lang_onboarding_persian_desc),
                    titleFontFamily = MahoorFontFamily,
                    bodyFontFamily = MahoorFontFamily,
                    cardLayoutDirection = LayoutDirection.Rtl,
                    isSelected = isPersianSelected,
                    selectedStateDesc = selectedStateDesc,
                    reducedMotion = reducedMotion,
                    testTag = "kumo_onboarding_lang_fa",
                    onClick = { selectedLanguageCode = Language.PERSIAN.code }
                )
            }

            Spacer(modifier = Modifier.height(KumoSpacing.section))

            // Primary crimson CTA & subtle footnote
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("kumo_onboarding_lang_continue")
                        .semantics(mergeDescendants = true) {}
                        .kumoCard(
                            shape = KumoRadius.surfaceShape,
                            backgroundColor = KumoColor.AkatsukiRed,
                            borderColor = KumoColor.AkatsukiBorderActive,
                            borderWidth = KumoBorder.hairline
                        )
                        .appleClickable(
                            scaleDown = 0.98f,
                            shape = KumoRadius.surfaceShape,
                            role = Role.Button,
                            onClick = { onConfirmLanguage(selectedLanguageCode) }
                        )
                        .padding(horizontal = KumoSpacing.xl, vertical = KumoSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    if (reducedMotion) {
                        Text(
                            text = continueLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = if (isPersianSelected) MahoorFontFamily else OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                    } else {
                        AnimatedContent(
                            targetState = isPersianSelected to continueLabel,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(KumoMotion.FastMs)) togetherWith
                                    fadeOut(animationSpec = tween(KumoMotion.FastMs))
                            },
                            label = "onboardingContinueLabel"
                        ) { (persian, label) ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = if (persian) MahoorFontFamily else OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                Text(
                    text = stringResource(R.string.kumo_lang_onboarding_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = KumoColor.TextTertiary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionCard(
    monogram: String,
    title: String,
    subtitle: String,
    titleFontFamily: FontFamily,
    bodyFontFamily: FontFamily,
    cardLayoutDirection: LayoutDirection,
    isSelected: Boolean,
    selectedStateDesc: String,
    reducedMotion: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) KumoColor.SelectedSurface else KumoColor.ObsidianCard,
        animationSpec = tween(if (reducedMotion) 0 else KumoMotion.FastMs),
        label = "langCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) KumoColor.AkatsukiBorderActive else KumoColor.WhiteHairline,
        animationSpec = tween(if (reducedMotion) 0 else KumoMotion.FastMs),
        label = "langCardBorder"
    )
    val badgeBgColor by animateColorAsState(
        targetValue = if (isSelected) KumoColor.AkatsukiRedGlow else KumoColor.ElevatedSurface,
        animationSpec = tween(if (reducedMotion) 0 else KumoMotion.FastMs),
        label = "langBadgeBg"
    )
    val badgeBorderColor by animateColorAsState(
        targetValue = if (isSelected) KumoColor.AkatsukiBorderActive else KumoColor.WhiteHairline,
        animationSpec = tween(if (reducedMotion) 0 else KumoMotion.FastMs),
        label = "langBadgeBorder"
    )
    val badgeTextColor by animateColorAsState(
        targetValue = if (isSelected) KumoColor.AkatsukiRedVibrant else KumoColor.TextPrimary,
        animationSpec = tween(if (reducedMotion) 0 else KumoMotion.FastMs),
        label = "langBadgeText"
    )

    CompositionLocalProvider(LocalLayoutDirection provides cardLayoutDirection) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .testTag(testTag)
                .semantics(mergeDescendants = true) {
                    selected = isSelected
                    if (isSelected) {
                        stateDescription = selectedStateDesc
                    }
                }
                .kumoCard(
                    shape = KumoRadius.cardShape,
                    backgroundColor = containerColor,
                    borderColor = borderColor,
                    borderWidth = if (isSelected) KumoBorder.active else KumoBorder.hairline
                )
                .appleClickable(
                    scaleDown = 0.985f,
                    shape = KumoRadius.cardShape,
                    role = Role.RadioButton,
                    onClick = onClick
                )
                .padding(horizontal = KumoSpacing.lg, vertical = KumoSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(KumoLayout.MinTouchTarget)
                    .clip(KumoRadius.controlShape)
                    .background(badgeBgColor, KumoRadius.controlShape)
                    .border(KumoBorder.hairline, badgeBorderColor, KumoRadius.controlShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeTextColor
                )
            }

            Spacer(modifier = Modifier.width(KumoSpacing.lg))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = titleFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = KumoColor.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bodyFontFamily
                    ),
                    color = KumoColor.TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(KumoSpacing.md))

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) KumoColor.AkatsukiRed else Color.Transparent,
                        CircleShape
                    )
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = if (isSelected) Color.Transparent else KumoColor.WhiteHairlineHover,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
