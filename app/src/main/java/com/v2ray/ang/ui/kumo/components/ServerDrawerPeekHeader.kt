package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.os.ConfigurationCompat
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.ui.main.ActiveSubscriptionUiModel
import java.util.Locale

internal val ServerDrawerPeekContentHeight = 160.dp

/**
 * Always-visible stacked peek header for the persistent mobile pull-up server drawer.
 *
 * 1. Top row (full width): Selected server (bidi-isolated) + compact ping/count + crisp
 *    expand/collapse drawer trigger.
 * 2. Bottom row (full width): Clearly titled Subscription entry point (`Subscription`)
 *    with labeled Traffic & Validity, usage bar, quick icon-only refresh action, and matching
 *    circular forward chevron opening the dedicated full-screen Subscription page. When no
 *    subscription is configured and the drawer is collapsed, a floating hover tooltip overlays
 *    the top row pointing directly at the Subscription row without pushing the server tile upward.
 */
@Composable
fun ServerDrawerPeekHeader(
    activeServerName: String?,
    activeServerPingMillis: Long?,
    serverCount: Int,
    activeSubscription: ActiveSubscriptionUiModel?,
    isDrawerExpanded: Boolean,
    onServerColumnClick: () -> Unit,
    onServiceColumnClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSubscriptionSyncing: Boolean = false,
    onRefreshSubscription: (() -> Unit)? = null
) {
    val showHoverHint = shouldShowAddSubscriptionHoverHint(
        hasActiveSubscription = activeSubscription != null,
        isDrawerExpanded = isDrawerExpanded
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ServerDrawerPeekContentHeight)
            .testTag("kumo_server_drawer_peek_header"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal grab handle
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 6.dp)
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(KumoColor.WhiteHairlineFocus)
        )

        // Row 1: Selected Server (Full Width) with true floating hover overlay anchored over it
        // so the server tile stays in place and the caret points directly at Row 2 (Add Subscription).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SelectedServerPeekRow(
                    activeServerName = activeServerName,
                    activeServerPingMillis = activeServerPingMillis,
                    serverCount = serverCount,
                    isDrawerExpanded = isDrawerExpanded,
                    onClick = onServerColumnClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KumoSpacing.md)
                        .alpha(if (showHoverHint) 0.30f else 1f)
                )

                HorizontalDivider(
                    thickness = KumoBorder.hairline,
                    color = KumoColor.WhiteHairlineSubtle,
                    modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showHoverHint,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 2.dp)
            ) {
                SubscriptionHoverTooltip(
                    onClick = onServiceColumnClick,
                    modifier = Modifier.padding(horizontal = KumoSpacing.md)
                )
            }
        }

        // Row 2: Subscription Entry Point (Full Width)
        ServiceInfoPeekRow(
            activeSubscription = activeSubscription,
            onClick = onServiceColumnClick,
            isSubscriptionSyncing = isSubscriptionSyncing,
            onRefreshSubscription = onRefreshSubscription,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KumoSpacing.md)
                .padding(bottom = KumoSpacing.xs)
        )
    }
}

@Composable
private fun SelectedServerPeekRow(
    activeServerName: String?,
    activeServerPingMillis: Long?,
    serverCount: Int,
    isDrawerExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()
    }
    val hasSelectedServer = !activeServerName.isNullOrBlank()
    val clickLabel = stringResource(
        if (isDrawerExpanded) R.string.kumo_acc_collapse_server_drawer
        else R.string.kumo_acc_expand_server_drawer
    )
    val serverCountText = if (serverCount > 0) {
        rememberLocalizedDigits(stringResource(R.string.kumo_servers_count, serverCount))
    } else {
        stringResource(R.string.kumo_drawer_pull_up_hint)
    }

    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("kumo_peek_server_column")
            .semantics(mergeDescendants = true) {}
            .appleClickable(
                scaleDown = 0.99f,
                alphaDown = 0.85f,
                shape = KumoRadius.controlShape,
                role = Role.Button,
                onClickLabel = clickLabel,
                onClick = onClick
            )
            .padding(horizontal = KumoSpacing.sm, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Public,
            contentDescription = null,
            tint = if (hasSelectedServer) KumoColor.TextPrimary else KumoColor.TextSecondary,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when {
                    hasSelectedServer -> formatBidiIsolatedName(activeServerName.orEmpty())
                    serverCount > 0 -> stringResource(R.string.kumo_no_server_selected_title)
                    else -> stringResource(R.string.kumo_no_servers)
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (hasSelectedServer) KumoColor.TextPrimary else KumoColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val positivePing = activeServerPingMillis?.takeIf { it > 0L }
                if (positivePing != null) {
                    val pingColor = KumoColor.resolvePingColor(positivePing)
                    Text(
                        text = formatLtrIsolatedMetric(
                            stringResource(R.string.kumo_ping_ms, positivePing),
                            activeLocale
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = pingColor,
                        maxLines = 1
                    )
                    if (serverCount > 0) {
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.bodySmall,
                            color = KumoColor.TextSecondary
                        )
                    }
                }

                Text(
                    text = serverCountText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = KumoColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(KumoSpacing.sm))

        // Crisp high-contrast drawer expand/collapse affordance
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(KumoColor.ElevatedSurface)
                .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDrawerExpanded) {
                    Icons.Default.KeyboardArrowDown
                } else {
                    Icons.Default.KeyboardArrowUp
                },
                contentDescription = null,
                tint = KumoColor.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ServiceInfoPeekRow(
    activeSubscription: ActiveSubscriptionUiModel?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSubscriptionSyncing: Boolean = false,
    onRefreshSubscription: (() -> Unit)? = null
) {
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()
    }
    val usageDisplay = remember(
        activeSubscription?.uploadBytes,
        activeSubscription?.downloadBytes,
        activeSubscription?.totalBytes
    ) {
        activeSubscription?.let { resolveServiceUsageDisplay(it) } ?: ServiceUsageDisplay.Unavailable
    }
    val expiryDisplay = remember(activeSubscription?.expireEpochSeconds) {
        activeSubscription?.let { resolveServiceExpiryDisplay(it.expireEpochSeconds) }
            ?: ServiceExpiryDisplay.Unavailable
    }

    val openServiceLabel = stringResource(R.string.kumo_acc_open_service_management)
    val refreshLabel = stringResource(R.string.kumo_acc_refresh_subscription)
    val loadingLabel = stringResource(R.string.kumo_acc_loading)
    val needsSubscription = activeSubscription == null

    if (needsSubscription) {
        Row(
            modifier = modifier
                .heightIn(min = 66.dp)
                .testTag("kumo_peek_service_column")
                .clip(KumoRadius.controlShape)
                .background(KumoColor.ElevatedSurface, KumoRadius.controlShape)
                .border(KumoBorder.hairline, KumoColor.WhiteHairlineHover, KumoRadius.controlShape)
                .semantics(mergeDescendants = true) {}
                .appleClickable(
                    scaleDown = 0.99f,
                    alphaDown = 0.85f,
                    shape = KumoRadius.controlShape,
                    role = Role.Button,
                    onClickLabel = openServiceLabel,
                    onClick = onClick
                )
                .padding(horizontal = KumoSpacing.sm, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AddLink,
                contentDescription = null,
                tint = KumoColor.TextPrimary,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.kumo_service_add_prompt),
                    style = MaterialTheme.typography.titleSmall,
                    color = KumoColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.kumo_service_add_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = KumoColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(KumoSpacing.sm))

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(KumoColor.ElevatedSurface)
                    .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = KumoColor.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        return
    }

    val hasUsageInfo = usageDisplay != ServiceUsageDisplay.Unavailable
    val hasExpiryInfo = expiryDisplay != ServiceExpiryDisplay.Unavailable

    Row(
        modifier = modifier
            .heightIn(min = 66.dp)
            .testTag("kumo_peek_service_column")
            .padding(end = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 66.dp)
                .semantics(mergeDescendants = true) {}
                .appleClickable(
                    scaleDown = 0.99f,
                    alphaDown = 0.85f,
                    shape = KumoRadius.controlShape,
                    role = Role.Button,
                    onClickLabel = openServiceLabel,
                    onClick = onClick
                )
                .padding(start = KumoSpacing.sm, end = KumoSpacing.xs, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Clean destination title ("Subscription" / "اشتراک") without cluttering domain text
                Text(
                    text = stringResource(R.string.kumo_subscription_screen_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = KumoColor.TextPrimary,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(3.dp))

                if (hasUsageInfo || hasExpiryInfo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasUsageInfo) {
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
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = KumoColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(0.dp))
                        }

                        if (hasExpiryInfo) {
                            Spacer(modifier = Modifier.width(KumoSpacing.sm))
                            val (expiryValue, expiryColor) = when (expiryDisplay) {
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
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.kumo_service_validity_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KumoColor.TextSecondary,
                                    maxLines = 1
                                )
                                Text(
                                    text = expiryValue,
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = expiryColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (hasUsageInfo) {
                        Spacer(modifier = Modifier.height(5.dp))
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
                } else {
                    Text(
                        text = stringResource(R.string.kumo_service_manage),
                        style = MaterialTheme.typography.bodySmall,
                        color = KumoColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (onRefreshSubscription != null) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .heightIn(min = 48.dp)
                    .testTag("kumo_peek_refresh_subscription_button")
                    .clip(CircleShape)
                    .appleClickable(
                        enabled = !isSubscriptionSyncing,
                        scaleDown = 0.92f,
                        alphaDown = 0.78f,
                        shape = CircleShape,
                        role = Role.Button,
                        onClickLabel = refreshLabel,
                        onClick = onRefreshSubscription
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(KumoColor.ElevatedSurface)
                        .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSubscriptionSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(14.dp)
                                .semantics { contentDescription = loadingLabel },
                            strokeWidth = 1.75.dp,
                            color = KumoColor.AkatsukiRedVibrant,
                            trackColor = KumoColor.WhiteHairlineSubtle
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = refreshLabel,
                            tint = KumoColor.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Matching circular forward navigation affordance (aligns vertically with Row 1 arrow)
        Box(
            modifier = Modifier
                .width(34.dp)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .appleClickable(
                    scaleDown = 0.92f,
                    alphaDown = 0.78f,
                    shape = CircleShape,
                    role = Role.Button,
                    onClickLabel = openServiceLabel,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(KumoColor.ElevatedSurface)
                    .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = openServiceLabel,
                    tint = KumoColor.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Minimal service tile used in the left pane on expanded (tablet / desktop) layouts.
 * Opens the dedicated full-screen Subscription management page.
 */
@Composable
fun ServiceInfoSummaryTile(
    activeSubscription: ActiveSubscriptionUiModel?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSubscriptionSyncing: Boolean = false,
    onRefreshSubscription: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kumo_expanded_service_tile")
            .kumoCard(
                shape = KumoRadius.surfaceShape,
                backgroundColor = KumoColor.ObsidianCard,
                borderColor = KumoColor.WhiteHairline
            )
            .padding(horizontal = KumoSpacing.sm, vertical = KumoSpacing.xs)
    ) {
        ServiceInfoPeekRow(
            activeSubscription = activeSubscription,
            onClick = onClick,
            isSubscriptionSyncing = isSubscriptionSyncing,
            onRefreshSubscription = onRefreshSubscription,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
