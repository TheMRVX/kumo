package com.v2ray.ang.ui.kumo.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.ui.kumo.components.formatBidiIsolatedName
import com.v2ray.ang.ui.kumo.components.formatLtrIsolatedMetric
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular
import java.util.Locale

internal enum class ServerRowTrailingState {
    TESTING,
    LATENCY,
    NONE
}

internal fun resolveServerRowTrailingState(
    isServerTesting: Boolean,
    pingMillis: Long
): ServerRowTrailingState = when {
    isServerTesting -> ServerRowTrailingState.TESTING
    pingMillis != 0L -> ServerRowTrailingState.LATENCY
    else -> ServerRowTrailingState.NONE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSelectorSheet(
    servers: List<ServersCache>,
    selectedGuid: String,
    isTesting: Boolean = false,
    testingServerGuids: Set<String> = emptySet(),
    isSmartConnecting: Boolean = false,
    testProgressText: String? = null,
    onSelectServer: (String) -> Unit,
    onSmartConnect: () -> Unit,
    onPingAll: () -> Unit,
    onCancelTesting: () -> Unit = {},
    onAddSubscriptionClick: (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = KumoLayout.SheetMaxWidth,
        containerColor = KumoColor.ObsidianCard,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = KumoSpacing.md)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(KumoColor.WhiteHairlineFocus)
            )
        }
    ) {
        ServerSelectorContent(
            servers = servers,
            selectedGuid = selectedGuid,
            isTesting = isTesting,
            testingServerGuids = testingServerGuids,
            isSmartConnecting = isSmartConnecting,
            testProgressText = testProgressText,
            onSelectServer = { guid ->
                onSelectServer(guid)
                onDismissRequest()
            },
            onSmartConnect = onSmartConnect,
            onPingAll = onPingAll,
            onCancelTesting = onCancelTesting,
            onAddSubscriptionClick = onAddSubscriptionClick?.let { callback ->
                {
                    onDismissRequest()
                    callback()
                }
            },
            showServerCountSubtitle = true,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = KumoSpacing.xl)
                .padding(bottom = KumoSpacing.lg)
        )
    }
}

/**
 * Reusable server selection workspace used both inside the persistent mobile pull-up drawer
 * and as the inline right-hand panel on tablets, foldables, and desktop windows.
 */
@Composable
fun ServerSelectorContent(
    servers: List<ServersCache>,
    selectedGuid: String,
    isTesting: Boolean,
    testingServerGuids: Set<String> = emptySet(),
    isSmartConnecting: Boolean = false,
    testProgressText: String?,
    onSelectServer: (String) -> Unit,
    onSmartConnect: () -> Unit,
    onPingAll: () -> Unit,
    onCancelTesting: () -> Unit,
    hasActiveSubscription: Boolean = false,
    isSubscriptionSyncing: Boolean = false,
    onUpdateServers: (() -> Unit)? = null,
    onAddSubscriptionClick: (() -> Unit)? = null,
    showServerCountSubtitle: Boolean = true,
    modifier: Modifier = Modifier,
    fillListHeight: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val showUpdateAction = hasActiveSubscription && onUpdateServers != null

    Column(modifier = modifier) {
        // Dedicated full-width title row (never truncated by action buttons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.kumo_server_list),
                style = MaterialTheme.typography.titleMedium,
                color = KumoColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val trailingMeta = when {
                isTesting && !testProgressText.isNullOrBlank() -> testProgressText
                showServerCountSubtitle && servers.isNotEmpty() ->
                    rememberLocalizedDigits(stringResource(R.string.kumo_servers_count, servers.size))
                else -> null
            }
            if (trailingMeta != null) {
                Spacer(modifier = Modifier.width(KumoSpacing.sm))
                Text(
                    text = trailingMeta,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (isTesting) KumoColor.StatusTesting else KumoColor.TextSecondary,
                    maxLines = 1
                )
            }
        }

        // Dedicated balanced action row: unified "Update" (Refresh) + distinct "Test Ping" (Speed)
        if (showUpdateAction || servers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(KumoSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasActiveSubscription && onUpdateServers != null) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_drawer_update_servers_button")
                            .alpha(if (isSubscriptionSyncing) 0.68f else 1f)
                            .clip(KumoRadius.controlShape)
                            .background(KumoColor.ElevatedSurface, KumoRadius.controlShape)
                            .border(
                                width = KumoBorder.hairline,
                                color = KumoColor.WhiteHairline,
                                shape = KumoRadius.controlShape
                            )
                            .appleClickable(
                                enabled = !isSubscriptionSyncing,
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.kumo_update_servers),
                                onClick = onUpdateServers
                            )
                            .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isSubscriptionSyncing && !reducedMotion) {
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
                            text = stringResource(R.string.kumo_update_servers_short),
                            style = MaterialTheme.typography.labelLarge,
                            color = KumoColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (servers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_ping_all_button")
                            .clip(KumoRadius.controlShape)
                            .background(KumoColor.ElevatedSurface, KumoRadius.controlShape)
                            .border(
                                width = KumoBorder.hairline,
                                color = if (isTesting) KumoColor.StatusTesting.copy(alpha = 0.55f) else KumoColor.WhiteHairline,
                                shape = KumoRadius.controlShape
                            )
                            .appleClickable(
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = if (isTesting) onCancelTesting else onPingAll
                            )
                            .padding(horizontal = KumoSpacing.md, vertical = KumoSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isTesting && !reducedMotion) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 1.75.dp,
                                color = KumoColor.StatusTesting,
                                trackColor = KumoColor.WhiteHairlineSubtle
                            )
                        } else {
                            Icon(
                                imageVector = if (isTesting) Icons.Default.Close else Icons.Default.Speed,
                                contentDescription = null,
                                tint = if (isTesting) KumoColor.StatusTesting else KumoColor.TextPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isTesting) R.string.kumo_stop_testing else R.string.kumo_test_ping_action
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isTesting) KumoColor.StatusTesting else KumoColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(KumoSpacing.md))

        // Smart Connect Card — restrained monochrome surface (red reserved for primary brand hero)
        val smartEnabled = servers.isNotEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .testTag("kumo_smart_connect_card")
                .kumoCard(
                    shape = KumoRadius.surfaceShape,
                    backgroundColor = KumoColor.ElevatedSurface,
                    borderColor = if (isSmartConnecting) {
                        KumoColor.StatusTesting.copy(alpha = 0.55f)
                    } else if (smartEnabled) {
                        KumoColor.WhiteHairlineHover
                    } else {
                        KumoColor.WhiteHairlineSubtle
                    },
                    borderWidth = KumoBorder.hairline
                )
                .semantics(mergeDescendants = true) {}
                .appleClickable(
                    enabled = smartEnabled,
                    shape = KumoRadius.surfaceShape,
                    role = Role.Button,
                    onClick = {
                        if (isSmartConnecting) {
                            onCancelTesting()
                        } else {
                            onSmartConnect()
                        }
                    }
                )
                .padding(horizontal = KumoSpacing.lg, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(KumoColor.SubtleSurface)
                    .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSmartConnecting && !reducedMotion) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = KumoColor.StatusTesting,
                        trackColor = KumoColor.WhiteHairlineSubtle
                    )
                } else {
                    Icon(
                        imageVector = if (isSmartConnecting) Icons.Default.Close else Icons.Default.FlashOn,
                        contentDescription = null,
                        tint = when {
                            isSmartConnecting -> KumoColor.StatusTesting
                            smartEnabled -> KumoColor.TextPrimary
                            else -> KumoColor.TextTertiary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(KumoSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.kumo_smart_connect),
                    style = MaterialTheme.typography.titleSmall,
                    color = KumoColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isSmartConnecting) {
                        testProgressText?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.kumo_smart_connect_testing)
                    } else {
                        stringResource(R.string.kumo_smart_connect_desc)
                    },
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (isSmartConnecting) KumoColor.StatusTesting else KumoColor.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(KumoSpacing.md))

        // Servers List or Actionable Empty State
        if (servers.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillListHeight) Modifier.weight(1f) else Modifier)
                    .kumoCard(shape = KumoRadius.surfaceShape)
                    .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.section),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(KumoColor.ElevatedSurface)
                        .border(KumoBorder.hairline, KumoColor.WhiteHairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = KumoColor.TextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(KumoSpacing.md))
                Text(
                    text = stringResource(R.string.kumo_no_servers),
                    style = MaterialTheme.typography.titleMedium,
                    color = KumoColor.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(KumoSpacing.xs))
                Text(
                    text = stringResource(R.string.kumo_no_servers_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = KumoColor.TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (onAddSubscriptionClick != null) {
                    Spacer(modifier = Modifier.height(KumoSpacing.lg))
                    Row(
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_empty_add_subscription_button")
                            .kumoCard(
                                shape = KumoRadius.controlShape,
                                backgroundColor = KumoColor.AkatsukiRed,
                                borderColor = Color.Transparent,
                                borderWidth = 0.dp
                            )
                            .appleClickable(
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = onAddSubscriptionClick
                            )
                            .padding(horizontal = KumoSpacing.lg, vertical = KumoSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddLink,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.kumo_add_subscription),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillListHeight) Modifier.weight(1f) else Modifier.heightIn(max = 460.dp))
                    .testTag("kumo_server_list")
                    .kumoCard(shape = KumoRadius.surfaceShape),
                contentPadding = PaddingValues(top = KumoSpacing.xs, bottom = KumoSpacing.lg)
            ) {
                itemsIndexed(servers, key = { _, server -> server.guid }) { index, server ->
                    val isSelected = server.guid == selectedGuid
                    val isServerTesting = server.guid in testingServerGuids
                    ServerItemRow(
                        guid = server.guid,
                        name = server.profile.remarks,
                        pingMillis = server.testDelayMillis,
                        isSelected = isSelected,
                        isTesting = isServerTesting,
                        reducedMotion = reducedMotion,
                        onSelect = { onSelectServer(server.guid) }
                    )
                    if (index < servers.lastIndex) {
                        HorizontalDivider(
                            thickness = KumoBorder.hairline,
                            color = KumoColor.WhiteHairlineSubtle,
                            modifier = Modifier.padding(horizontal = KumoSpacing.lg)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean single-selection server row:
 * - Fixed 54dp height and vertically centered text on both selected and unselected states.
 * - Fixed 14dp leading status slot (gray dot before testing -> spinner while testing ->
 *   semantic latency dot after testing) so server names never jump horizontally.
 * - Selected row shows a thin vertical start accent bar, lighter neutral surface,
 *   semi-bold primary text, and a bare trailing checkmark (no circle).
 */
@Composable
private fun ServerItemRow(
    guid: String,
    name: String,
    pingMillis: Long,
    isSelected: Boolean,
    isTesting: Boolean,
    reducedMotion: Boolean,
    onSelect: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()
    }
    val selectedStateText = if (isSelected) stringResource(R.string.kumo_state_selected) else ""
    val testingStateText = if (isTesting) stringResource(R.string.kumo_status_testing) else ""
    val combinedStateDescription = listOf(selectedStateText, testingStateText)
        .filter { it.isNotEmpty() }
        .joinToString(separator = ", ")
    val trailingState = resolveServerRowTrailingState(
        isServerTesting = isTesting,
        pingMillis = pingMillis
    )

    val pingDotColor = if (trailingState == ServerRowTrailingState.LATENCY) {
        KumoColor.resolvePingColor(pingMillis)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("kumo_server_row_$guid")
            .background(if (isSelected) KumoColor.ElevatedSurface else Color.Transparent)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                if (combinedStateDescription.isNotEmpty()) {
                    stateDescription = combinedStateDescription
                }
            }
            .appleClickable(
                scaleDown = 0.99f,
                alphaDown = 0.88f,
                shape = KumoRadius.controlShape,
                role = Role.RadioButton,
                onClickLabel = stringResource(R.string.kumo_acc_select_server_row),
                onClick = onSelect
            )
    ) {
        // Thin vertical start accent bar on the selected row only
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(KumoColor.TextPrimary)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.CenterStart)
                .padding(horizontal = KumoSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Fixed 14dp leading status slot prevents horizontal text jump when testing begins
            Box(
                modifier = Modifier.size(14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (trailingState) {
                    ServerRowTrailingState.TESTING -> {
                        if (!reducedMotion) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(13.dp)
                                    .testTag("kumo_server_testing_spinner_$guid"),
                                strokeWidth = 1.75.dp,
                                color = KumoColor.StatusTesting,
                                trackColor = KumoColor.WhiteHairlineSubtle
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .testTag("kumo_server_testing_spinner_$guid")
                                    .clip(CircleShape)
                                    .background(KumoColor.StatusTesting)
                            )
                        }
                    }

                    ServerRowTrailingState.LATENCY -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(pingDotColor ?: KumoColor.TextTertiary)
                        )
                    }

                    ServerRowTrailingState.NONE -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(KumoColor.TextTertiary.copy(alpha = 0.42f))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = formatBidiIsolatedName(name),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isSelected) KumoColor.TextPrimary else KumoColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (trailingState == ServerRowTrailingState.LATENCY && pingDotColor != null) {
                Spacer(modifier = Modifier.width(KumoSpacing.sm))
                val pingText = if (pingMillis < 0L) {
                    stringResource(R.string.kumo_ping_unavailable)
                } else {
                    formatLtrIsolatedMetric(
                        stringResource(R.string.kumo_ping_ms, pingMillis),
                        activeLocale
                    )
                }
                Text(
                    text = pingText,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = pingDotColor,
                    maxLines = 1
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(KumoSpacing.sm))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = KumoColor.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
