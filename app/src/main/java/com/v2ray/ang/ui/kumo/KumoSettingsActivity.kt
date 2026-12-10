package com.v2ray.ang.ui.kumo

import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.settings.KumoSettingActionRow
import com.v2ray.ang.ui.kumo.settings.KumoSettingSwitchRow
import com.v2ray.ang.ui.kumo.settings.KumoSettingsAction
import com.v2ray.ang.ui.kumo.settings.KumoSettingsDivider
import com.v2ray.ang.ui.kumo.settings.KumoSettingsEffectHandler
import com.v2ray.ang.ui.kumo.settings.KumoSettingsRefreshOnResume
import com.v2ray.ang.ui.kumo.settings.KumoSettingsTopBar
import com.v2ray.ang.ui.kumo.settings.KumoSettingsUiState
import com.v2ray.ang.ui.kumo.settings.KumoSettingsViewModel
import com.v2ray.ang.ui.kumo.sheets.resolveActiveLanguageSubtitleRes
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTheme
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular

/**
 * Dedicated persistent screen for primary KUMO application settings.
 */
class KumoSettingsActivity : HelperBaseComponentActivity() {

    private val viewModel: KumoSettingsViewModel by viewModels()

    @Composable
    override fun ScreenContent() {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        KumoSettingsEffectHandler(viewModel)
        KumoSettingsRefreshOnResume(viewModel)

        KumoTheme {
            KumoSettingsScreen(
                state = state,
                onAction = viewModel::onAction,
                onNavigateBack = { finish() }
            )
        }
    }
}

@Composable
fun KumoSettingsScreen(
    state: KumoSettingsUiState,
    onAction: (KumoSettingsAction) -> Unit,
    onNavigateBack: () -> Unit
) {
    val isFa = state.languageCode == Language.PERSIAN.code
    val langSubtitle = stringResource(resolveActiveLanguageSubtitleRes(isFa))
    val langBadge = stringResource(resolveLanguageSwitchLabelRes(isFa))
    val versionText = rememberLocalizedDigits(
        stringResource(R.string.kumo_version_label, BuildConfig.VERSION_NAME)
    )

    Scaffold(
        containerColor = KumoColor.PureBlack,
        topBar = {
            KumoSettingsTopBar(
                title = stringResource(R.string.kumo_settings_title),
                backTestTag = "kumo_settings_back_button",
                titleTestTag = "kumo_settings_title",
                onNavigateBack = onNavigateBack,
                isLoading = state.isLoading
            )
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
                // Primary Settings Card (Items 1-7)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                ) {
                    KumoSettingSwitchRow(
                        icon = Icons.Default.Shield,
                        title = stringResource(R.string.kumo_bypass_iran),
                        subtitle = stringResource(R.string.kumo_bypass_iran_summary),
                        checked = state.bypassIran,
                        testTag = "kumo_bypass_iran_row",
                        onCheckedChange = { onAction(KumoSettingsAction.SetBypassIran(it)) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.Apps,
                        title = stringResource(R.string.kumo_split_tunneling),
                        subtitle = stringResource(R.string.kumo_split_tunneling_summary),
                        testTag = "kumo_split_tunneling_row",
                        onClick = { onAction(KumoSettingsAction.OpenPerAppProxy) }
                    )

                    KumoSettingsDivider()

                    KumoSettingSwitchRow(
                        icon = Icons.Default.PowerSettingsNew,
                        title = stringResource(R.string.kumo_auto_connect),
                        subtitle = stringResource(R.string.kumo_auto_connect_summary),
                        checked = state.autoConnectOnBoot,
                        testTag = "kumo_auto_connect_row",
                        onCheckedChange = { onAction(KumoSettingsAction.SetAutoConnectOnBoot(it)) }
                    )

                    KumoSettingsDivider()

                    KumoSettingSwitchRow(
                        icon = Icons.Default.Http,
                        title = stringResource(R.string.kumo_allow_http_subscriptions),
                        subtitle = stringResource(R.string.kumo_allow_http_subscriptions_summary),
                        checked = state.allowHttpSubscriptions,
                        testTag = "kumo_allow_http_subscriptions_row",
                        onCheckedChange = { onAction(KumoSettingsAction.SetAllowHttpSubscriptions(it)) }
                    )

                    KumoSettingsDivider()

                    KumoSettingSwitchRow(
                        icon = Icons.Default.Speed,
                        title = stringResource(R.string.title_pref_speed_enabled),
                        subtitle = stringResource(R.string.summary_pref_speed_enabled),
                        checked = state.speedEnabled,
                        testTag = "kumo_speed_enabled_row",
                        onCheckedChange = { onAction(KumoSettingsAction.SetSpeedEnabled(it)) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.Translate,
                        title = stringResource(R.string.kumo_language),
                        subtitle = langSubtitle,
                        testTag = "kumo_language_row",
                        onClickLabel = stringResource(R.string.kumo_acc_switch_language),
                        onClick = {
                            val target = if (isFa) Language.ENGLISH.code else Language.PERSIAN.code
                            onAction(KumoSettingsAction.SetLanguage(target))
                        },
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(KumoRadius.controlShape)
                                    .background(KumoColor.ElevatedSurface, KumoRadius.controlShape)
                                    .border(
                                        KumoBorder.hairline,
                                        KumoColor.WhiteHairline,
                                        KumoRadius.controlShape
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = langBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KumoColor.TextPrimary
                                )
                            }
                        }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.Settings,
                        title = stringResource(R.string.kumo_advanced_settings),
                        subtitle = stringResource(R.string.kumo_advanced_settings_summary),
                        testTag = "kumo_advanced_settings_row",
                        onClick = { onAction(KumoSettingsAction.OpenAdvancedSettings) }
                    )
                }

                Spacer(modifier = Modifier.height(KumoSpacing.lg))

                // Secondary Card — Updates & About
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                ) {
                    KumoSettingActionRow(
                        icon = Icons.Default.SystemUpdate,
                        title = stringResource(R.string.update_check_for_update),
                        testTag = "kumo_check_update_row",
                        onClick = { onAction(KumoSettingsAction.OpenCheckUpdate) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.Info,
                        title = stringResource(R.string.title_about),
                        testTag = "kumo_about_row",
                        onClick = { onAction(KumoSettingsAction.OpenAbout) }
                    )
                }

                Spacer(modifier = Modifier.height(KumoSpacing.xxl))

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
