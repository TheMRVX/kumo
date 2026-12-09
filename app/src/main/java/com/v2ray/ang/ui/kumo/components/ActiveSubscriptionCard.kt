package com.v2ray.ang.ui.kumo.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.ui.main.ActiveSubscriptionUiModel
import com.v2ray.ang.util.Utils
import java.util.Locale

/**
 * Formats a subscription URL cleanly for compact card display by middle-ellipsizing long tokens.
 */
internal fun formatCompactSubscriptionUrl(url: String, maxLength: Int = 44): String {
    val trimmed = url.trim()
    if (trimmed.length <= maxLength || maxLength < 12) return trimmed
    val headLength = (maxLength * 0.62).toInt().coerceAtLeast(8)
    val tailLength = (maxLength - headLength - 1).coerceAtLeast(4)
    return "${trimmed.take(headLength)}…${trimmed.takeLast(tailLength)}"
}

@Composable
fun ActiveSubscriptionCard(
    subscription: ActiveSubscriptionUiModel,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
    isActive: Boolean = true,
    onSelect: (() -> Unit)? = null,
    onCopyLink: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()
    }

    val formattedTime = remember(subscription.lastUpdatedMillis) {
        Utils.formatTimestamp(subscription.lastUpdatedMillis)
    }
    val usageDisplay = remember(
        subscription.uploadBytes,
        subscription.downloadBytes,
        subscription.totalBytes
    ) {
        resolveServiceUsageDisplay(subscription)
    }
    val expiryDisplay = remember(subscription.expireEpochSeconds) {
        resolveServiceExpiryDisplay(subscription.expireEpochSeconds)
    }
    val hasPlanMetadata = usageDisplay != ServiceUsageDisplay.Unavailable ||
        expiryDisplay != ServiceExpiryDisplay.Unavailable

    val serversCountText = rememberLocalizedDigits(
        stringResource(R.string.kumo_servers_count, subscription.serverCount)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(
                if (isActive) "kumo_active_subscription_card"
                else "kumo_subscription_card_${subscription.id}"
            )
            .kumoCard(
                shape = KumoRadius.surfaceShape,
                backgroundColor = if (isActive) KumoColor.ElevatedSurface else KumoColor.ObsidianCard,
                borderColor = if (isActive) KumoColor.WhiteHairlineHover else KumoColor.WhiteHairline
            )
            .padding(vertical = KumoSpacing.lg)
    ) {
        // Header: subscription name, green "Active" badge, count, and edge-aligned overflow menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = KumoSpacing.lg, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
                ) {
                    Text(
                        text = formatBidiIsolatedName(subscription.remarks),
                        style = MaterialTheme.typography.titleMedium,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (isActive) {
                        Text(
                            text = stringResource(R.string.kumo_status_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = KumoColor.StatusConnected,
                            modifier = Modifier
                                .clip(KumoRadius.pillShape)
                                .background(KumoColor.StatusConnected.copy(alpha = 0.14f))
                                .border(
                                    KumoBorder.hairline,
                                    KumoColor.StatusConnected.copy(alpha = 0.45f),
                                    KumoRadius.pillShape
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = serversCountText,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = KumoColor.TextSecondary
                )
            }

            // Overflow menu aligned optically flush with the outer edge of the card
            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    enabled = !isSyncing,
                    modifier = Modifier
                        .size(KumoLayout.MinTouchTarget)
                        .testTag("kumo_sub_overflow_button_${subscription.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.kumo_acc_subscription_options),
                        tint = KumoColor.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    containerColor = KumoColor.ElevatedSurface
                ) {
                    if (onCopyLink != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.kumo_copy_link),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KumoColor.TextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = KumoColor.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                onCopyLink()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.kumo_remove_subscription),
                                style = MaterialTheme.typography.bodyMedium,
                                color = KumoColor.PingBad
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = KumoColor.PingBad,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showOverflowMenu = false
                            showRemoveDialog = true
                        },
                        modifier = Modifier.testTag("kumo_active_sub_remove_button")
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KumoSpacing.lg)
        ) {

        if (hasPlanMetadata) {
            Spacer(modifier = Modifier.height(KumoSpacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (usageDisplay != ServiceUsageDisplay.Unavailable) {
                    val trafficValue = when (usageDisplay) {
                        is ServiceUsageDisplay.Limited ->
                            formatLtrIsolatedMetric(usageDisplay.formattedRatio, activeLocale)

                        is ServiceUsageDisplay.Unlimited -> {
                            usageDisplay.formattedUsed?.let { used ->
                                formatLtrIsolatedMetric("$used / ∞", activeLocale)
                            } ?: stringResource(R.string.kumo_service_unlimited)
                        }

                        is ServiceUsageDisplay.UsedOnly ->
                            formatLtrIsolatedMetric(usageDisplay.formattedUsed, activeLocale)

                        ServiceUsageDisplay.Unavailable -> ""
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = stringResource(R.string.kumo_service_traffic_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = KumoColor.TextSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = trafficValue,
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = KumoColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(0.dp))
                }

                if (expiryDisplay != ServiceExpiryDisplay.Unavailable) {
                    val (expiryText, expiryColor) = when (expiryDisplay) {
                        is ServiceExpiryDisplay.RemainingDays -> {
                            val raw = if (expiryDisplay.days == 1L) {
                                stringResource(R.string.kumo_service_one_day_remaining)
                            } else {
                                stringResource(R.string.kumo_service_days_remaining, expiryDisplay.days)
                            }
                            rememberLocalizedDigits(raw) to KumoColor.TextPrimary
                        }

                        ServiceExpiryDisplay.Unlimited ->
                            stringResource(R.string.kumo_service_unlimited) to KumoColor.TextPrimary

                        ServiceExpiryDisplay.Expired ->
                            stringResource(R.string.kumo_service_expired) to KumoColor.PingBad

                        ServiceExpiryDisplay.Unavailable -> "" to KumoColor.TextSecondary
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.kumo_service_validity_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = KumoColor.TextSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = expiryText,
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = expiryColor,
                            maxLines = 1
                        )
                    }
                }
            }

            if (usageDisplay != ServiceUsageDisplay.Unavailable) {
                Spacer(modifier = Modifier.height(KumoSpacing.sm))
                when (usageDisplay) {
                    is ServiceUsageDisplay.Limited -> {
                        ServiceUsageProgressBar(
                            progress = usageDisplay.progress,
                            isUnlimited = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is ServiceUsageDisplay.Unlimited,
                    is ServiceUsageDisplay.UsedOnly -> {
                        ServiceUsageProgressBar(
                            progress = 1f,
                            isUnlimited = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ServiceUsageDisplay.Unavailable -> Unit
                }
            }
        }

        Spacer(modifier = Modifier.height(KumoSpacing.md))

        HorizontalDivider(
            thickness = KumoBorder.hairline,
            color = KumoColor.WhiteHairlineSubtle
        )

        Spacer(modifier = Modifier.height(KumoSpacing.sm))

        Text(
            text = formatCompactSubscriptionUrl(subscription.url),
            style = MaterialTheme.typography.bodySmall,
            color = KumoColor.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        val lastUpdatedText = rememberLocalizedDigits(
            if (formattedTime.isNotEmpty()) {
                stringResource(R.string.kumo_subscription_last_updated, formattedTime)
            } else {
                stringResource(R.string.kumo_subscription_never_synced)
            }
        )
        Text(
            text = lastUpdatedText,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = KumoColor.TextSecondary
        )

        Spacer(modifier = Modifier.height(KumoSpacing.md))

        // Action bar: unified "Update" + non-destructive secondary ("Copy Link" or "Switch")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isActive && onSelect != null) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = KumoLayout.MinTouchTarget)
                        .testTag("kumo_sub_select_button_${subscription.id}")
                        .kumoCard(
                            shape = KumoRadius.controlShape,
                            backgroundColor = KumoColor.SubtleSurface,
                            borderColor = KumoColor.WhiteHairlineHover
                        )
                        .appleClickable(
                            enabled = !isSyncing,
                            shape = KumoRadius.controlShape,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.kumo_use_subscription),
                            onClick = onSelect
                        )
                        .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = KumoColor.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.kumo_use_subscription),
                        style = MaterialTheme.typography.labelLarge,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = KumoLayout.MinTouchTarget)
                    .testTag("kumo_active_sub_refresh_button")
                    .alpha(if (isSyncing) 0.72f else 1f)
                    .kumoCard(
                        shape = KumoRadius.controlShape,
                        backgroundColor = KumoColor.ObsidianCard,
                        borderColor = KumoColor.WhiteHairline
                    )
                    .appleClickable(
                        enabled = !isSyncing,
                        shape = KumoRadius.controlShape,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.kumo_acc_refresh_subscription),
                        onClick = onRefresh
                    )
                    .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 1.75.dp,
                        color = KumoColor.TextPrimary,
                        trackColor = KumoColor.WhiteHairlineSubtle
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = KumoColor.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSyncing) {
                        stringResource(R.string.kumo_subscription_syncing)
                    } else {
                        stringResource(R.string.kumo_update_servers_short)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = KumoColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isActive && onCopyLink != null) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = KumoLayout.MinTouchTarget)
                        .testTag("kumo_active_sub_copy_link_button")
                        .kumoCard(
                            shape = KumoRadius.controlShape,
                            backgroundColor = KumoColor.ObsidianCard,
                            borderColor = KumoColor.WhiteHairline
                        )
                        .appleClickable(
                            shape = KumoRadius.controlShape,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.kumo_copy_link),
                            onClick = onCopyLink
                        )
                        .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = KumoColor.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.kumo_copy_link),
                        style = MaterialTheme.typography.labelLarge,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            containerColor = KumoColor.ObsidianCard,
            titleContentColor = KumoColor.TextPrimary,
            textContentColor = KumoColor.TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.kumo_remove_subscription_title),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.kumo_remove_subscription_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveDialog = false
                        onRemove()
                    },
                    modifier = Modifier.testTag("kumo_confirm_remove_sub_button")
                ) {
                    Text(
                        text = stringResource(R.string.kumo_remove_subscription),
                        color = KumoColor.PingBad
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemoveDialog = false },
                    modifier = Modifier.testTag("kumo_cancel_remove_sub_button")
                ) {
                    Text(
                        text = stringResource(R.string.kumo_cancel),
                        color = KumoColor.TextSecondary
                    )
                }
            }
        )
    }
}

/**
 * Ultra-thin horizontal usage progress bar shared between the peek header, expanded service tile,
 * and active subscription card.
 *
 * - For capped plans (`isUnlimited == false`), renders proportional fill (`used / total`).
 * - For unlimited plans (`isUnlimited == true`), renders a subtle full-width active hairline
 *   indicator so the bar remains present without suggesting an exhausted quota.
 */
@Composable
internal fun ServiceUsageProgressBar(
    progress: Float,
    isUnlimited: Boolean = false,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val fillColor = when {
        isUnlimited -> KumoColor.StatusConnected.copy(alpha = 0.38f)
        clamped >= 0.85f -> KumoColor.PingBad
        else -> KumoColor.TextPrimary
    }

    Box(
        modifier = modifier
            .height(3.dp)
            .clip(KumoRadius.pillShape)
            .background(KumoColor.WhiteHairlineSubtle)
    ) {
        val fillFraction = if (isUnlimited) 1f else clamped
        if (fillFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction.coerceAtLeast(0.03f))
                    .fillMaxHeight()
                    .clip(KumoRadius.pillShape)
                    .background(fillColor)
            )
        }
    }
}
