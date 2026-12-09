package com.v2ray.ang.ui.kumo.sheets

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.kumo.KumoAdvancedSettingsActivity
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.modifiers.kumoToggleable
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.rememberIsPersianLocale
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.ui.perappproxy.PerAppProxyActivity

internal fun resolveActiveLanguageSubtitleRes(isPersian: Boolean): Int =
    if (isPersian) R.string.kumo_language_persian_full else R.string.kumo_language_english_full

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsSheet(
    onChangeLanguage: (String) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val context = LocalContext.current

    var isAutoBoot by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(AppConfig.PREF_IS_BOOTED, false))
    }
    var isBypassIran by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool("kumo_bypass_iran_pref", true))
    }
    var allowHttpSubscriptions by remember {
        mutableStateOf(MmkvManager.decodeSettingsBool(AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, false))
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = KumoLayout.SheetMaxWidth,
        containerColor = KumoColor.ObsidianCard,
        contentColor = KumoColor.TextPrimary,
        shape = RoundedCornerShape(topStart = KumoRadius.xl, topEnd = KumoRadius.xl),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = KumoSpacing.md)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(KumoColor.WhiteHairlineFocus)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = KumoSpacing.xl)
                .padding(bottom = KumoSpacing.xxl)
        ) {
            Text(
                text = stringResource(R.string.kumo_settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = KumoColor.TextPrimary,
                modifier = Modifier.padding(bottom = KumoSpacing.xl)
            )

            // App Settings (Inset Grouped)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kumoCard(shape = KumoRadius.cardShape)
            ) {
                SettingSwitchRow(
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
                        tint = KumoColor.AkatsukiRedVibrant,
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
                        tint = KumoColor.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(
                    thickness = KumoBorder.hairline,
                    color = KumoColor.WhiteHairlineSubtle,
                    modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                )

                SettingSwitchRow(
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

                SettingSwitchRow(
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
                val langBadge = stringResource(
                    com.v2ray.ang.ui.kumo.resolveLanguageSwitchLabelRes(isFa)
                )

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
                        tint = KumoColor.AkatsukiRedVibrant,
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
                            color = KumoColor.AkatsukiRedVibrant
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
                        tint = KumoColor.AkatsukiRedVibrant,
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
                        tint = KumoColor.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(KumoSpacing.xxl))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = KumoSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.kumo_version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = KumoColor.TextTertiary
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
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
            tint = KumoColor.AkatsukiRedVibrant,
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
            onCheckedChange = null, // Handled by row-level kumoToggleable for single semantic node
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
