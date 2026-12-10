package com.v2ray.ang.ui.checkupdate

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreNativeManager
import com.v2ray.ang.dto.CheckUpdateResult
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.settings.KumoSettingActionRow
import com.v2ray.ang.ui.kumo.settings.KumoSettingSwitchRow
import com.v2ray.ang.ui.kumo.settings.KumoSettingsDivider
import com.v2ray.ang.ui.kumo.settings.KumoSettingsTopBar
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTheme
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.util.Utils

class CheckUpdateActivity : HelperBaseComponentActivity() {

    private val viewModel: CheckUpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            viewModel.checkForUpdates()
        }
    }

    @Composable
    override fun ScreenContent() {
        KumoTheme {
            CheckUpdateScreen(viewModel = viewModel, onBackClick = { finish() })
        }
    }
}

@Composable
fun CheckUpdateScreen(
    viewModel: CheckUpdateViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val checkPreRelease by viewModel.checkPreRelease.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()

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
                title = stringResource(R.string.update_check_for_update),
                backTestTag = "kumo_check_update_back_button",
                titleTestTag = "kumo_check_update_title",
                onNavigateBack = onBackClick,
                isLoading = isLoading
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
                    .testTag("kumo_check_update_content"),
                verticalArrangement = Arrangement.spacedBy(KumoSpacing.lg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kumoCard(shape = KumoRadius.cardShape)
                ) {
                    KumoSettingSwitchRow(
                        icon = Icons.Default.Science,
                        title = stringResource(R.string.update_check_pre_release),
                        checked = checkPreRelease,
                        testTag = "kumo_check_update_prerelease_row",
                        onCheckedChange = { viewModel.toggleCheckPreRelease(it) }
                    )

                    KumoSettingsDivider()

                    KumoSettingActionRow(
                        icon = Icons.Default.SystemUpdate,
                        title = stringResource(R.string.update_check_for_update),
                        enabled = !isLoading,
                        testTag = "kumo_check_update_action_row",
                        onClick = { viewModel.checkForUpdates() }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = KumoSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (coreVersionText.isNotEmpty()) {
                            "$appVersionText · $coreVersionText"
                        } else {
                            appVersionText
                        },
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = KumoColor.TextSecondary
                    )
                }
            }
        }
    }

    val result = updateResult
    if (showUpdateDialog && result != null) {
        KumoUpdateAvailableDialog(
            result = result,
            onDismiss = { viewModel.dismissUpdateDialog() },
            onUpdateNow = {
                viewModel.dismissUpdateDialog()
                result.downloadUrl?.let { Utils.openUri(context, it) }
            }
        )
    }
}

@Composable
private fun KumoUpdateAvailableDialog(
    result: CheckUpdateResult,
    onDismiss: () -> Unit,
    onUpdateNow: () -> Unit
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
                    .widthIn(max = 420.dp)
                    .kumoCard(
                        shape = KumoRadius.cardShape,
                        backgroundColor = KumoColor.ObsidianCard,
                        borderColor = KumoColor.WhiteHairlineHover
                    )
                    .padding(KumoSpacing.xl)
                    .testTag("kumo_update_available_dialog")
            ) {
                Text(
                    text = stringResource(
                        R.string.update_new_version_found,
                        result.latestVersion.orEmpty()
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = KumoColor.TextPrimary
                )

                val notes = result.releaseNotes.orEmpty()
                if (notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(KumoSpacing.md))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = KumoColor.TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(KumoSpacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_update_dialog_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = KumoColor.TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(KumoSpacing.sm))

                    Box(
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_update_dialog_confirm")
                            .clip(KumoRadius.controlShape)
                            .background(KumoColor.AkatsukiRed, KumoRadius.controlShape)
                            .border(KumoBorder.hairline, Color.Transparent, KumoRadius.controlShape)
                            .appleClickable(
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = onUpdateNow
                            )
                            .padding(horizontal = KumoSpacing.xl, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.update_now),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
