package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.kumo.theme.rememberIsPersianLocale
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

internal fun shouldShowConnectionTimer(status: ConnectionStatus): Boolean =
    status == ConnectionStatus.CONNECTED

/**
 * Minimal obsidian/crimson pill indicator displaying live VPN connection status.
 * Keeps the session timer tucked away while inactive and smoothly expands horizontally
 * to reveal the tabular-numeral duration timer (`HH:MM:SS`) once connected.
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
    val isUnreachable = state.status == ConnectionStatus.UNREACHABLE
    val showTimer = shouldShowConnectionTimer(state.status)
    val showSpinner = isConnecting && !reducedMotion

    val containerColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.SelectedSurface
            isUnreachable -> KumoColor.ErrorSurface
            isConnecting -> KumoColor.ElevatedSurface
            else -> KumoColor.ObsidianCard
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.AkatsukiBorderActive
            isUnreachable -> KumoColor.ErrorBorder
            isConnecting -> KumoColor.AkatsukiRedVibrant.copy(alpha = 0.55f)
            else -> KumoColor.WhiteHairline
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorBorder"
    )
    val dotColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.StatusConnected
            isUnreachable -> KumoColor.PingBad
            isConnecting -> KumoColor.AkatsukiRedVibrant
            else -> KumoColor.TextTertiary
        },
        animationSpec = colorSpec,
        label = "kumoIndicatorDot"
    )

    val statusText = when (state.status) {
        ConnectionStatus.CONNECTED -> stringResource(R.string.kumo_connected)
        ConnectionStatus.CONNECTING -> stringResource(R.string.kumo_connecting)
        ConnectionStatus.UNREACHABLE -> stringResource(R.string.kumo_connection_unreachable)
        ConnectionStatus.DISCONNECTED -> stringResource(R.string.kumo_disconnected)
    }

    // Retain the last active timestamp briefly during the collapse transition so the timer
    // does not flash 00:00:00 while shrinking back into the capsule on disconnect.
    var displayedDuration by remember { mutableStateOf(formatConnectionDuration(0L)) }
    if (showTimer) {
        displayedDuration = formatConnectionDuration(state.durationSeconds)
    }

    val accessibleSummary = if (showTimer) {
        stringResource(
            R.string.kumo_acc_connection_status_duration,
            statusText,
            displayedDuration
        )
    } else {
        statusText
    }

    val timerEnter = if (reducedMotion) {
        EnterTransition.None
    } else {
        expandHorizontally(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            expandFrom = Alignment.Start
        ) + fadeIn(
            animationSpec = tween(
                durationMillis = KumoMotion.StandardMs,
                delayMillis = 40,
                easing = FastOutSlowInEasing
            )
        )
    }
    val timerExit = if (reducedMotion) {
        ExitTransition.None
    } else {
        shrinkHorizontally(
            animationSpec = tween(
                durationMillis = KumoMotion.StandardMs,
                easing = FastOutSlowInEasing
            ),
            shrinkTowards = Alignment.Start
        ) + fadeOut(
            animationSpec = tween(
                durationMillis = KumoMotion.FastMs,
                easing = FastOutSlowInEasing
            )
        )
    }

    val isPersian = rememberIsPersianLocale()
    val pillLineHeightStyle = remember {
        LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    }
    val pillPlatformStyle = remember {
        PlatformTextStyle(includeFontPadding = false)
    }
    val statusTextStyle = MaterialTheme.typography.labelLarge.copy(
        lineHeight = 18.sp,
        platformStyle = pillPlatformStyle,
        lineHeightStyle = pillLineHeightStyle
    )
    val timerTextStyle = KumoTextStyles.telemetryValue.copy(
        lineHeight = 18.sp,
        platformStyle = pillPlatformStyle,
        lineHeightStyle = pillLineHeightStyle
    )

    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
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
            .padding(
                horizontal = KumoSpacing.md,
                vertical = if (isPersian) 5.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically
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

        Spacer(modifier = Modifier.width(KumoSpacing.sm))

        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .then(
                    if (reducedMotion) {
                        Modifier
                    } else {
                        Modifier.animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                )
        ) {
            Text(
                text = statusText,
                style = statusTextStyle,
                color = if (isConnected || isConnecting || isUnreachable) {
                    KumoColor.TextPrimary
                } else {
                    KumoColor.TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("kumo_connection_status_label")
            )
        }

        AnimatedVisibility(
            visible = showTimer,
            enter = timerEnter,
            exit = timerExit
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(KumoSpacing.sm))

                Box(
                    modifier = Modifier
                        .width(KumoBorder.hairline)
                        .height(14.dp)
                        .background(KumoColor.AkatsukiBorderActive.copy(alpha = 0.55f))
                )

                Spacer(modifier = Modifier.width(KumoSpacing.sm))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = displayedDuration,
                        style = timerTextStyle,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("kumo_connection_duration_timer")
                    )
                }
            }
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
