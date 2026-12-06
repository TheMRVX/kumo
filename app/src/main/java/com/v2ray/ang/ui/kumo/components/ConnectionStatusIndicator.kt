package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.main.ConnectionIndicatorState
import com.v2ray.ang.ui.main.ConnectionStatus
import java.util.Locale

internal fun formatConnectionDuration(durationSeconds: Long): String {
    val safeSeconds = durationSeconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600L
    val minutes = (safeSeconds % 3600L) / 60L
    val seconds = safeSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

/**
 * Minimal obsidian/crimson pill indicator displaying live VPN connection status
 * alongside a tabular-numeral session duration timer (`HH:MM:SS`).
 */
@Composable
fun ConnectionStatusIndicator(
    state: ConnectionIndicatorState,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val colorSpec = if (reducedMotion) snap<Color>() else tween<Color>(
        durationMillis = KumoMotion.StandardMs,
        easing = FastOutSlowInEasing
    )

    val isConnected = state.status == ConnectionStatus.CONNECTED
    val isConnecting = state.status == ConnectionStatus.CONNECTING
    val showSpinner = (isConnecting || state.isTesting) && !reducedMotion

    val containerColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.SelectedSurface
            isConnecting -> KumoColor.ElevatedSurface
            else -> KumoColor.ObsidianCard
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.AkatsukiBorderActive
            isConnecting -> KumoColor.AkatsukiRedVibrant.copy(alpha = 0.55f)
            state.isTesting -> KumoColor.StatusTesting.copy(alpha = 0.55f)
            else -> KumoColor.WhiteHairline
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorBorder"
    )
    val dotColor by animateColorAsState(
        targetValue = when {
            state.isTesting -> KumoColor.StatusTesting
            isConnected -> KumoColor.StatusConnected
            isConnecting -> KumoColor.AkatsukiRedVibrant
            else -> KumoColor.TextTertiary
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorDot"
    )

    val statusText = when {
        state.isTesting -> stringResource(R.string.kumo_status_testing)
        isConnected -> stringResource(R.string.kumo_connected)
        isConnecting -> stringResource(R.string.kumo_connecting)
        else -> stringResource(R.string.kumo_disconnected)
    }
    val formattedDuration = formatConnectionDuration(
        if (isConnected) state.durationSeconds else 0L
    )
    val accessibleSummary = stringResource(
        R.string.kumo_acc_connection_status_duration,
        statusText,
        formattedDuration
    )

    Row(
        modifier = modifier
            .testTag("kumo_connection_status_indicator")
            .semantics(mergeDescendants = true) {
                contentDescription = accessibleSummary
            }
            .clip(KumoRadius.pillShape)
            .background(containerColor, KumoRadius.pillShape)
            .border(
                width = KumoBorder.hairline,
                color = borderColor,
                shape = KumoRadius.pillShape
            )
            .padding(horizontal = KumoSpacing.md, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(10.dp),
                strokeWidth = 1.5.dp,
                color = dotColor,
                trackColor = KumoColor.WhiteHairlineSubtle
            )
        } else {
            ConnectionStatusDot(
                color = dotColor,
                pulsing = isConnected && !reducedMotion
            )
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = if (isConnected || isConnecting) KumoColor.TextPrimary else KumoColor.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("kumo_connection_status_label")
        )

        Box(
            modifier = Modifier
                .width(KumoBorder.hairline)
                .height(14.dp)
                .background(
                    if (isConnected) KumoColor.AkatsukiBorderActive.copy(alpha = 0.55f)
                    else KumoColor.WhiteHairline
                )
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = formattedDuration,
                style = KumoTextStyles.telemetryValue,
                color = if (isConnected) KumoColor.TextPrimary else KumoColor.TextTertiary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("kumo_connection_duration_timer")
            )
        }
    }
}

@Composable
private fun ConnectionStatusDot(
    color: Color,
    pulsing: Boolean
) {
    if (pulsing) {
        val transition = rememberInfiniteTransition(label = "kumoConnectedDotPulse")
        val haloAlpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "kumoConnectedDotHaloAlpha"
        )
        Box(
            modifier = Modifier.size(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = haloAlpha))
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    } else {
        Box(
            modifier = Modifier.size(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
