package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.main.ConnectionIndicatorState
import com.v2ray.ang.ui.main.ConnectionStatus

internal fun resolveCloudActionHintRes(status: ConnectionStatus): Int = when (status) {
    ConnectionStatus.CONNECTED,
    ConnectionStatus.CONNECTING,
    ConnectionStatus.UNREACHABLE -> R.string.kumo_tap_to_disconnect
    ConnectionStatus.DISCONNECTED -> R.string.kumo_tap_to_connect
}

@Composable
fun AkatsukiCloudButton(
    connectionState: ConnectionIndicatorState,
    onToggleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = connectionState.status == ConnectionStatus.CONNECTED
    val isConnecting = connectionState.status == ConnectionStatus.CONNECTING
    val isUnreachable = connectionState.status == ConnectionStatus.UNREACHABLE

    val reducedMotion = LocalReducedMotion.current
    val floatSpec = if (reducedMotion) snap<Float>() else tween<Float>(
        durationMillis = KumoMotion.EmphasizedMs,
        easing = FastOutSlowInEasing
    )
    val colorSpec = if (reducedMotion) snap<Color>() else tween<Color>(
        durationMillis = KumoMotion.StandardMs,
        easing = FastOutSlowInEasing
    )

    // Purposeful state-change glow & saturation transition (zero idle loops)
    val auraIntensity by animateFloatAsState(
        targetValue = when {
            isConnected -> 1f
            isConnecting -> 0.45f
            else -> 0f
        },
        animationSpec = floatSpec,
        label = "kumoAuraIntensity"
    )
    val cloudSaturation by animateFloatAsState(
        targetValue = when {
            isConnected -> 1f
            isConnecting -> 0.55f
            isUnreachable -> 0.36f
            else -> 0.16f
        },
        animationSpec = floatSpec,
        label = "kumoCloudSaturation"
    )
    val ringBorderColor by animateColorAsState(
        targetValue = when {
            isConnected -> KumoColor.AkatsukiBorderActive
            isUnreachable -> KumoColor.ErrorBorder
            isConnecting -> KumoColor.AkatsukiRedVibrant.copy(alpha = 0.55f)
            else -> KumoColor.WhiteHairline
        },
        animationSpec = colorSpec,
        label = "kumoRingBorder"
    )

    val cloudColorFilter = remember(cloudSaturation) {
        if (cloudSaturation >= 0.99f) {
            null
        } else {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(cloudSaturation) })
        }
    }

    val stateLabel = when (connectionState.status) {
        ConnectionStatus.CONNECTED -> stringResource(R.string.kumo_connected)
        ConnectionStatus.CONNECTING -> stringResource(R.string.kumo_connecting)
        ConnectionStatus.UNREACHABLE -> stringResource(R.string.kumo_connection_unreachable)
        ConnectionStatus.DISCONNECTED -> stringResource(R.string.kumo_disconnected)
    }
    val actionHint = stringResource(resolveCloudActionHintRes(connectionState.status))

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(216.dp)
                .testTag("kumo_hero_connect_button")
                .semantics(mergeDescendants = true) {
                    stateDescription = stateLabel
                }
                .drawBehind {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension * 0.62f
                    if (auraIntensity > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    KumoColor.AkatsukiRed.copy(alpha = 0.36f * auraIntensity),
                                    KumoColor.AkatsukiRed.copy(alpha = 0.12f * auraIntensity),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxRadius
                            ),
                            radius = maxRadius,
                            center = center
                        )
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.52f
                            ),
                            radius = size.minDimension * 0.52f,
                            center = center
                        )
                    }
                }
                .clip(CircleShape)
                .background(
                    when {
                        isConnected -> KumoColor.SelectedSurface.copy(alpha = 0.72f)
                        isUnreachable -> KumoColor.ErrorSurface.copy(alpha = 0.65f)
                        else -> KumoColor.ObsidianCard.copy(alpha = 0.75f)
                    },
                    CircleShape
                )
                .border(
                    width = if (isConnected || isConnecting || isUnreachable) {
                        KumoBorder.active
                    } else {
                        KumoBorder.hairline
                    },
                    color = ringBorderColor,
                    shape = CircleShape
                )
                .appleClickable(
                    scaleDown = 0.96f,
                    alphaDown = 0.88f,
                    shape = CircleShape,
                    role = Role.Switch,
                    onClickLabel = actionHint,
                    onClick = onToggleClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_kumo_cloud),
                contentDescription = null,
                // Optically center the asymmetric cloud emblem inside the circle (physical X, RTL-safe):
                // compensates for uneven PNG vertical padding (top 37px vs bottom 65px) and right-heavy cloud mass.
                modifier = Modifier
                    .size(width = 166.dp, height = 122.dp)
                    .absoluteOffset(x = (-5).dp, y = 4.dp),
                colorFilter = cloudColorFilter
            )
        }

        Spacer(modifier = Modifier.height(KumoSpacing.xl))

        // Live Flow-backed status pill & tabular session duration timer
        ConnectionStatusIndicator(state = connectionState)

        Spacer(modifier = Modifier.height(KumoSpacing.sm))

        Text(
            text = actionHint,
            style = MaterialTheme.typography.bodySmall,
            color = KumoColor.TextTertiary
        )
    }
}
