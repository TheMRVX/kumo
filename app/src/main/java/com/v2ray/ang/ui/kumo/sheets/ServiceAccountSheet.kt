package com.v2ray.ang.ui.kumo.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.kumo.components.ActiveSubscriptionCard
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ToastType
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.main.ActiveSubscriptionUiModel
import com.v2ray.ang.util.Utils

internal fun shouldShowSubscriptionSaveButton(inputToken: String): Boolean =
    inputToken.isNotBlank()

/**
 * Full-screen persistent Subscription management screen enforcing a single active subscription.
 *
 * - Proper top app bar with Back button matching horizontal chevron navigation.
 * - Handles system Back via [BackHandler].
 * - Displays at most one active subscription card.
 * - Entering a new subscription link (manual, Paste, or Scan QR) deletes and replaces the previous
 *   subscription once the new one syncs successfully.
 */
@Composable
fun KumoSubscriptionScreen(
    activeSubscription: ActiveSubscriptionUiModel?,
    isSyncing: Boolean,
    onImportConfig: (String) -> Unit,
    onScanQrClick: () -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onRemoveSubscription: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    var inputToken by rememberSaveable { mutableStateOf("") }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }

    val invalidMessage = stringResource(R.string.kumo_subscription_invalid)
    val httpBlockedMessage = stringResource(R.string.kumo_subscription_http_blocked)
    val clipboardEmptyMsg = stringResource(R.string.kumo_clipboard_empty)
    val linkCopiedMsg = stringResource(R.string.kumo_link_copied)
    val syncPausedHint = stringResource(R.string.kumo_sync_actions_disabled_hint)

    val backIconSize = 22.dp
    val backIconOpticalInset = (KumoLayout.MinTouchTarget - backIconSize) / 2
    val hasActiveSubscription = activeSubscription != null

    fun copyUrlToClipboard(url: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("KUMO Subscription", url))
        KumoToastManager.show(linkCopiedMsg, ToastType.SUCCESS)
    }

    fun submitSubscriptionInput(rawInput: String = inputToken) {
        if (isSyncing) return
        val trimmed = rawInput.trim()
        if (trimmed.length < 4 || (!trimmed.contains("://") && trimmed.contains(" "))) {
            inputError = invalidMessage
            return
        }
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            inputError = invalidMessage
            return
        }
        val allowHttp = MmkvManager.decodeSettingsBool(AppConfig.PREF_ALLOW_HTTP_SUBSCRIPTION, false)
        if (!allowHttp && Utils.isHttpSubscriptionUrl(trimmed)) {
            inputError = httpBlockedMessage
            return
        }
        inputError = null
        inputToken = ""
        onImportConfig(trimmed)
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
                            .testTag("kumo_subscription_back_button")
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
                        text = stringResource(R.string.kumo_subscription_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kumo_subscription_screen_title")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = KumoLayout.SheetMaxWidth)
                    .testTag("kumo_service_account_sheet")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.lg)
            ) {
                if (activeSubscription != null) {
                    ActiveSubscriptionCard(
                        subscription = activeSubscription,
                        isSyncing = isSyncing,
                        isActive = true,
                        onSelect = null,
                        onRefresh = { onRefreshSubscription(activeSubscription.id) },
                        onRemove = { onRemoveSubscription(activeSubscription.id) },
                        onCopyLink = { copyUrlToClipboard(activeSubscription.url) }
                    )
                    Spacer(modifier = Modifier.height(KumoSpacing.xl))
                }

                Text(
                    text = stringResource(
                        if (hasActiveSubscription) {
                            R.string.kumo_replace_subscription
                        } else {
                            R.string.kumo_add_subscription
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = KumoColor.TextSecondary,
                    modifier = Modifier.padding(
                        bottom = if (hasActiveSubscription) KumoSpacing.xs else KumoSpacing.sm
                    )
                )

                if (hasActiveSubscription) {
                    Text(
                        text = stringResource(R.string.kumo_replace_subscription_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = KumoColor.TextTertiary,
                        modifier = Modifier
                            .padding(bottom = KumoSpacing.sm)
                            .testTag("kumo_replace_subscription_hint")
                    )
                }

                OutlinedTextField(
                    value = inputToken,
                    onValueChange = {
                        inputToken = it
                        if (inputError != null) inputError = null
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.kumo_subscription_input_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = KumoColor.TextTertiary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AddLink,
                            contentDescription = null,
                            tint = KumoColor.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (inputToken.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    inputToken = ""
                                    inputError = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.kumo_acc_clear_input),
                                    tint = KumoColor.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    isError = inputError != null,
                    supportingText = inputError?.let { errorMsg ->
                        {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = KumoColor.PingBad
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (inputToken.isNotBlank()) submitSubscriptionInput()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = KumoColor.TextPrimary,
                        unfocusedTextColor = KumoColor.TextPrimary,
                        focusedContainerColor = KumoColor.ElevatedSurface,
                        unfocusedContainerColor = KumoColor.ElevatedSurface,
                        errorContainerColor = KumoColor.ErrorSurface,
                        focusedBorderColor = KumoColor.WhiteHairlineFocus,
                        unfocusedBorderColor = KumoColor.WhiteHairline,
                        errorBorderColor = KumoColor.PingBad,
                        cursorColor = KumoColor.TextPrimary
                    ),
                    shape = KumoRadius.controlShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kumo_subscription_url_input")
                )

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                // Always-visible primary "Add Link" button so submitting a link is immediately clear
                val canSubmitLink = shouldShowSubscriptionSaveButton(inputToken) && !isSyncing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = KumoLayout.MinTouchTarget)
                        .testTag("kumo_save_subscription_button")
                        .alpha(if (canSubmitLink || isSyncing) 1f else 0.55f)
                        .semantics {
                            if (isSyncing) {
                                stateDescription = syncPausedHint
                            }
                        }
                        .kumoCard(
                            shape = KumoRadius.controlShape,
                            backgroundColor = if (canSubmitLink) KumoColor.AkatsukiRed else KumoColor.ElevatedSurface,
                            borderColor = if (canSubmitLink) Color.Transparent else KumoColor.WhiteHairline,
                            borderWidth = if (canSubmitLink) 0.dp else KumoBorder.hairline
                        )
                        .appleClickable(
                            enabled = !isSyncing,
                            shape = KumoRadius.controlShape,
                            role = Role.Button,
                            onClick = { submitSubscriptionInput() }
                        )
                        .padding(horizontal = KumoSpacing.lg, vertical = KumoSpacing.md),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(KumoSpacing.sm))
                    } else {
                        Icon(
                            imageVector = if (hasActiveSubscription) {
                                Icons.Default.SwapHoriz
                            } else {
                                Icons.Default.AddLink
                            },
                            contentDescription = null,
                            tint = if (canSubmitLink) Color.White else KumoColor.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = when {
                            isSyncing -> stringResource(R.string.kumo_subscription_syncing)
                            hasActiveSubscription -> stringResource(R.string.kumo_replace_subscription_button)
                            else -> stringResource(R.string.kumo_add_link_button)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canSubmitLink || isSyncing) Color.White else KumoColor.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(KumoSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_paste_subscription_button")
                            .alpha(if (isSyncing) 0.55f else 1f)
                            .semantics {
                                if (isSyncing) {
                                    stateDescription = syncPausedHint
                                }
                            }
                            .kumoCard(
                                shape = KumoRadius.controlShape,
                                backgroundColor = KumoColor.ElevatedSurface,
                                borderColor = KumoColor.WhiteHairline
                            )
                            .appleClickable(
                                enabled = !isSyncing,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                        as? ClipboardManager
                                    val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                                        ?.getItemAt(0)?.text?.toString()?.trim()
                                    if (!clipText.isNullOrEmpty()) {
                                        inputToken = clipText
                                        submitSubscriptionInput(clipText)
                                    } else {
                                        KumoToastManager.show(clipboardEmptyMsg, ToastType.WARNING)
                                    }
                                }
                            )
                            .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            tint = KumoColor.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.kumo_paste),
                            style = MaterialTheme.typography.labelLarge,
                            color = KumoColor.TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_scan_qr_button")
                            .alpha(if (isSyncing) 0.55f else 1f)
                            .semantics {
                                if (isSyncing) {
                                    stateDescription = syncPausedHint
                                }
                            }
                            .kumoCard(
                                shape = KumoRadius.controlShape,
                                backgroundColor = KumoColor.ElevatedSurface,
                                borderColor = KumoColor.WhiteHairline
                            )
                            .appleClickable(
                                enabled = !isSyncing,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = {
                                    onNavigateBack()
                                    onScanQrClick()
                                }
                            )
                            .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = KumoColor.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.kumo_scan_qr),
                            style = MaterialTheme.typography.labelLarge,
                            color = KumoColor.TextPrimary
                        )
                    }
                }

                if (isSyncing) {
                    Spacer(modifier = Modifier.height(KumoSpacing.sm))
                    Text(
                        text = syncPausedHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = KumoColor.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kumo_sync_disabled_hint")
                    )
                }

                Spacer(modifier = Modifier.height(KumoSpacing.xxl))
            }
        }
    }
}
