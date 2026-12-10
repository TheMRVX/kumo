package com.v2ray.ang.ui

import android.graphics.Color as AndroidColor
import android.webkit.WebView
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreNativeManager
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.settings.KumoSettingActionRow
import com.v2ray.ang.ui.kumo.settings.KumoSettingsDivider
import com.v2ray.ang.ui.kumo.settings.KumoSettingsTopBar
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.KumoTheme
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.util.Utils

class AboutActivity : HelperBaseComponentActivity() {

    @Composable
    override fun ScreenContent() {
        KumoTheme {
            AboutScreen(
                onBackClick = { finish() }
            )
        }
    }
}

@Composable
fun AboutScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var showOssDialog by rememberSaveable { mutableStateOf(false) }

    val libVersion = remember {
        runCatching { CoreNativeManager.getLibVersion() }.getOrDefault("")
    }
    val appVersionText = rememberLocalizedDigits(
        stringResource(R.string.kumo_version_label, BuildConfig.VERSION_NAME)
    )
    val coreVersionText = rememberLocalizedDigits(
        if (libVersion.isNotBlank()) {
            stringResource(R.string.kumo_about_core_label, libVersion)
        } else {
            ""
        }
    )

    Scaffold(
        containerColor = KumoColor.PureBlack,
        topBar = {
            KumoSettingsTopBar(
                title = stringResource(R.string.title_about),
                backTestTag = "kumo_about_back_button",
                titleTestTag = "kumo_about_title",
                onNavigateBack = onBackClick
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
                    .testTag("kumo_about_screen_content"),
                verticalArrangement = Arrangement.spacedBy(KumoSpacing.lg)
            ) {
                // Hero KUMO Brand Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                        .padding(horizontal = KumoSpacing.xl, vertical = KumoSpacing.xxl)
                        .testTag("kumo_about_brand_card"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .drawBehind {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            KumoColor.AkatsukiRed.copy(alpha = 0.36f),
                                            KumoColor.AkatsukiRed.copy(alpha = 0.10f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = size.minDimension * 0.56f
                                    ),
                                    radius = size.minDimension * 0.56f,
                                    center = center
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(KumoColor.ElevatedSurface, CircleShape)
                                .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kumo_cloud),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(54.dp)
                                    .absoluteOffset(x = (-2).dp, y = 1.5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(KumoSpacing.md))

                    Text(
                        text = stringResource(R.string.kumo_brand_name),
                        style = KumoTextStyles.brandWordmark,
                        color = KumoColor.TextPrimary
                    )

                    Spacer(modifier = Modifier.height(KumoSpacing.xs))

                    Text(
                        text = stringResource(R.string.kumo_about_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = KumoColor.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(KumoSpacing.lg))

                    Box(
                        modifier = Modifier
                            .clip(KumoRadius.pillShape)
                            .background(KumoColor.ElevatedSurface, KumoRadius.pillShape)
                            .border(KumoBorder.hairline, KumoColor.WhiteHairline, KumoRadius.pillShape)
                            .padding(horizontal = KumoSpacing.md, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (coreVersionText.isNotEmpty()) {
                                "$appVersionText · $coreVersionText"
                            } else {
                                appVersionText
                            },
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = KumoColor.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Links & Open-Source Attribution Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                ) {
                    KumoSettingActionRow(
                        icon = Icons.Default.Code,
                        title = stringResource(R.string.title_source_code),
                        subtitle = stringResource(R.string.kumo_about_repo_subtitle),
                        testTag = "kumo_about_source_code_row",
                        onClick = { Utils.openUri(context, AppConfig.APP_URL) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.AutoMirrored.Filled.Send,
                        title = stringResource(R.string.title_tg_channel),
                        subtitle = stringResource(R.string.kumo_about_tg_subtitle),
                        testTag = "kumo_about_telegram_row",
                        onClick = { Utils.openUri(context, AppConfig.TG_CHANNEL_URL) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.BugReport,
                        title = stringResource(R.string.title_pref_feedback),
                        subtitle = stringResource(R.string.summary_pref_feedback),
                        testTag = "kumo_about_feedback_row",
                        onClick = { Utils.openUri(context, AppConfig.APP_ISSUES_URL) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.Description,
                        title = stringResource(R.string.title_oss_license),
                        subtitle = stringResource(R.string.kumo_about_oss_subtitle),
                        testTag = "kumo_about_oss_license_row",
                        onClick = { showOssDialog = true }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = KumoSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = BuildConfig.APPLICATION_ID,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = KumoColor.TextTertiary
                    )
                }
            }
        }
    }

    if (showOssDialog) {
        KumoOpenSourceLicensesDialog(
            onDismiss = { showOssDialog = false }
        )
    }
}

@Composable
private fun KumoOpenSourceLicensesDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KumoSpacing.xxl)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .kumoCard(
                        shape = KumoRadius.cardShape,
                        backgroundColor = KumoColor.ObsidianCard,
                        borderColor = KumoColor.WhiteHairlineHover
                    )
                    .padding(KumoSpacing.xl)
                    .testTag("kumo_about_oss_dialog")
            ) {
                Text(
                    text = stringResource(R.string.title_oss_license),
                    style = MaterialTheme.typography.titleMedium,
                    color = KumoColor.TextPrimary
                )

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                            loadUrl("file:///android_asset/open_source_licenses.html")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp, max = 420.dp)
                        .clip(KumoRadius.controlShape)
                )

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_about_oss_dialog_ok")
                    ) {
                        Text(
                            text = stringResource(R.string.action_ok),
                            color = KumoColor.AkatsukiRedVibrant
                        )
                    }
                }
            }
        }
    }
}
