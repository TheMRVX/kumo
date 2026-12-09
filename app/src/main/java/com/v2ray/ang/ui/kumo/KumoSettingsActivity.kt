package com.v2ray.ang.ui.kumo

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.modifiers.kumoToggleable
import com.v2ray.ang.ui.kumo.sheets.resolveActiveLanguageSubtitleRes
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTheme
import com.v2ray.ang.ui.kumo.theme.rememberIsPersianLocale
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.ui.perappproxy.PerAppProxyActivity

/**
 * Dedicated persistent screen for KUMO application settings.
 */
class KumoSettingsActivity : HelperBaseComponentActivity() {

    @Composable
    override fun ScreenContent() {
        KumoTheme {
            KumoSettingsScreen(
                onChangeLanguage = { languageCode ->
                    val resolved = when (Language.fromCode(languageCode)) {
                        Language.PERSIAN -> Language.PERSIAN
                        else -> Language.ENGLISH
                    }
                    MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE_ONBOARDING_COMPLETED, true)
                    AppLocaleManager.setApplicationLanguage(resolved.code)
                },
                onNavigateBack = { finish() }
            )
        }
    }
}

@Composable
fun KumoSettingsScreen(
    onChangeLanguage: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val backIconSize = 22.dp
    val backIconOpticalInset = (KumoLayout.MinTouchTarget - backIconSize) / 2

    var isAutoBoot by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(AppConfig.PREF_IS_BOOTED, false))
    }
    var isBypassIran by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool("kumo_bypass_iran_pref", true))
    }
    var allowHttpSubscriptions by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, false))
    }

    Scaffold(
        containerColor = KumoColor.PureBlack,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = KumoLayout.SheetMaxWidth)
                        .padding(
                            start = (KumoSpacing.xxl - backIconOpticalInset).coerceAtLeast(0.dp),
                            end = KumoSpacing.xxl,
                            top = KumoSpacing.sm,
                            bottom = KumoSpacing.sm
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(KumoLayout.MinTouchTarget)
                            .testTag("kumo_settings_back_button")
                            .clip(CircleShape)
                            .appleClickable(
                                shape = CircleShape,
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.kumo_acc_navigate_back),
                                onClick = onNavigateBack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.kumo_acc_navigate_back),
                            tint = KumoColor.TextPrimary,
                            modifier = Modifier.size(backIconSize)
                        )
                    }

                    Spacer(modifier = Modifier.width(KumoSpacing.xs))

                    Text(
                        text = stringResource(R.string.kumo_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kumo_settings_title")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = KumoLayout.SheetMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.lg)
                    .testTag("kumo_settings_screen_content")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                ) {
                    KumoSettingSwitchRow(
                        icon = Icons.Default.Shield,
                        title = stringResource(R.string.kumo_bypass_iran),
                        subtitle = stringResource(R.string.kumo_bypass_iran_summary),
                        checked = isBypassIran,
                        testTag = "kumo_bypass_iran_row",
                        onCheckedChange = { checked ->
                            isBypassIran = checked
                            MmkvManager.encodeSettings("kumo_bypass_iran_pref", checked)
                            val targetPreset = if (checked) RoutingType.WHITE_IRAN else RoutingType.GLOBAL
                            SettingsManager.resetRoutingRulesetsFromPresets(context, targetPreset)
                        }
                    )

                    HorizontalDivider(
                        thickness = KumoBorder.hairline,
                        color = KumoColor.WhiteHairlineSubtle,
                        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("kumo_split_tunneling_row")
                            .semantics(mergeDescendants = true) {}
                            .appleClickable(
                                scaleDown = 0.99f,
                                alphaDown = 0.88f,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = {
                                    context.startActivity(Intent(context, PerAppProxyActivity::class.java))
                                }
                            )
                            .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = KumoColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.kumo_split_tunneling),
                                style = MaterialTheme.typography.titleSmall,
                                color = KumoColor.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.kumo_split_tunneling_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = KumoColor.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(KumoSpacing.sm))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KumoColor.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    HorizontalDivider(
                        thickness = KumoBorder.hairline,
                        color = KumoColor.WhiteHairlineSubtle,
                        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                    )

                    KumoSettingSwitchRow(
                        icon = Icons.Default.PowerSettingsNew,
                        title = stringResource(R.string.kumo_auto_connect),
                        subtitle = stringResource(R.string.kumo_auto_connect_summary),
                        checked = isAutoBoot,
                        testTag = "kumo_auto_connect_row",
                        onCheckedChange = { checked ->
                            isAutoBoot = checked
                            MmkvManager.encodeSettings(AppConfig.PREF_IS_BOOTED, checked)
                        }
                    )

                    HorizontalDivider(
                        thickness = KumoBorder.hairline,
                        color = KumoColor.WhiteHairlineSubtle,
                        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                    )

                    KumoSettingSwitchRow(
                        icon = Icons.Default.Http,
                        title = stringResource(R.string.kumo_allow_http_subscriptions),
                        subtitle = stringResource(R.string.kumo_allow_http_subscriptions_summary),
                        checked = allowHttpSubscriptions,
                        testTag = "kumo_allow_http_subscriptions_row",
                        onCheckedChange = { checked ->
                            allowHttpSubscriptions = checked
                            MmkvManager.encodeSettings(AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, checked)
                        }
                    )

                    HorizontalDivider(
                        thickness = KumoBorder.hairline,
                        color = KumoColor.WhiteHairlineSubtle,
                        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                    )

                    val isFa = rememberIsPersianLocale()
                    val langSubtitle = stringResource(resolveActiveLanguageSubtitleRes(isFa))
                    val langBadge = stringResource(resolveLanguageSwitchLabelRes(isFa))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("kumo_language_row")
                            .semantics(mergeDescendants = true) {}
                            .appleClickable(
                                scaleDown = 0.99f,
                                alphaDown = 0.88f,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.kumo_acc_switch_language),
                                onClick = {
                                    val target = if (isFa) Language.ENGLISH.code else Language.PERSIAN.code
                                    onChangeLanguage(target)
                                }
                            )
                            .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = KumoColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.kumo_language),
                                style = MaterialTheme.typography.titleSmall,
                                color = KumoColor.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = langSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = KumoColor.TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(KumoRadius.controlShape)
                                .background(KumoColor.ElevatedSurface, KumoRadius.controlShape)
                                .border(KumoBorder.hairline, KumoColor.WhiteHairline, KumoRadius.controlShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = langBadge,
                                style = MaterialTheme.typography.labelLarge,
                                color = KumoColor.TextPrimary
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = KumoBorder.hairline,
                        color = KumoColor.WhiteHairlineSubtle,
                        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("kumo_advanced_settings_row")
                            .semantics(mergeDescendants = true) {}
                            .appleClickable(
                                scaleDown = 0.99f,
                                alphaDown = 0.88f,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = {
                                    context.startActivity(
                                        Intent(context, KumoAdvancedSettingsActivity::class.java)
                                    )
                                }
                            )
                            .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = KumoColor.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.kumo_advanced_settings),
                                style = MaterialTheme.typography.titleSmall,
                                color = KumoColor.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.kumo_advanced_settings_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = KumoColor.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(KumoSpacing.sm))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KumoColor.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(KumoSpacing.xxl))

                val versionText = rememberLocalizedDigits(
                    stringResource(R.string.kumo_version_label, BuildConfig.VERSION_NAME)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = KumoSpacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = versionText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = KumoColor.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun KumoSettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {}
            .kumoToggleable(
                value = checked,
                role = Role.Switch,
                shape = KumoRadius.controlShape,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = KumoSpacing.lg, vertical = KumoSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KumoColor.TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = KumoColor.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KumoColor.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(KumoSpacing.md))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = KumoColor.AkatsukiRed,
                uncheckedThumbColor = KumoColor.TextSecondary,
                uncheckedTrackColor = KumoColor.ElevatedSurface,
                uncheckedBorderColor = KumoColor.WhiteHairline
            )
        )
    }
}
