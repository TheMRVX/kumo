package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTextStyles
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.main.ConnectionStatus

internal sealed interface PingSegmentContent {
    data object SpinnerOnly : PingSegmentContent
    data class BulkProgress(val progressText: String) : PingSegmentContent
    data class Latency(val millis: Long) : PingSegmentContent
    data object Unavailable : PingSegmentContent
    data object Placeholder : PingSegmentContent
}

internal fun resolvePingSegmentContent(
    isRunning: Boolean,
    isTesting: Boolean,
    testProgressText: String?,
    pingMillis: Long?
): PingSegmentContent = when {
    isTesting && !testProgressText.isNullOrBlank() -> PingSegmentContent.BulkProgress(testProgressText)
    isTesting -> PingSegmentContent.SpinnerOnly
    !isRunning -> PingSegmentContent.Placeholder
    pingMillis != null && pingMillis > 0L -> PingSegmentContent.Latency(pingMillis)
    pingMillis != null && pingMillis < 0L -> PingSegmentContent.Unavailable
    else -> PingSegmentContent.Placeholder
}

internal fun resolveTelemetryConnectionLabelRes(status: ConnectionStatus): Int = when (status) {
    ConnectionStatus.CONNECTED -> R.string.kumo_status_active
    ConnectionStatus.UNREACHABLE -> R.string.kumo_connection_unreachable
    ConnectionStatus.CONNECTING,
    ConnectionStatus.DISCONNECTED -> R.string.kumo_status_standby
}

internal fun resolveTelemetrySecurityLabelRes(status: ConnectionStatus): Int = when (status) {
    ConnectionStatus.CONNECTED -> R.string.kumo_status_encrypted
    ConnectionStatus.CONNECTING,
    ConnectionStatus.UNREACHABLE,
    ConnectionStatus.DISCONNECTED -> R.string.kumo_status_unprotected
}

@Composable
fun TelemetryCapsule(
    pingMillis: Long?,
    isRunning: Boolean,
    connectionStatus: ConnectionStatus = if (isRunning) ConnectionStatus.CONNECTED else ConnectionStatus.DISCONNECTED,
    isTesting: Boolean = false,
    testProgressText: String? = null,
    onPingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val pingSegmentContent = resolvePingSegmentContent(
        isRunning = isRunning,
        isTesting = isTesting,
        testProgressText = testProgressText,
        pingMillis = pingMillis
    )
    val pingColor = when (pingSegmentContent) {
        PingSegmentContent.SpinnerOnly,
        is PingSegmentContent.BulkProgress -> KumoColor.StatusTesting
        PingSegmentContent.Placeholder -> KumoColor.TextTertiary
        PingSegmentContent.Unavailable -> KumoColor.PingBad
        is PingSegmentContent.Latency -> when {
            pingSegmentContent.millis < 180L -> KumoColor.PingGood
            pingSegmentContent.millis < 450L -> KumoColor.PingMedium
            else -> KumoColor.PingBad
        }
    }

    val pingDisplay: String? = when (pingSegmentContent) {
        PingSegmentContent.SpinnerOnly -> null
        is PingSegmentContent.BulkProgress -> pingSegmentContent.progressText
        is PingSegmentContent.Latency -> stringResource(R.string.kumo_ping_ms, pingSegmentContent.millis)
        PingSegmentContent.Unavailable -> stringResource(R.string.kumo_ping_unavailable)
        PingSegmentContent.Placeholder -> stringResource(R.string.kumo_ping_placeholder)
    }
    val testingStateDesc = stringResource(R.string.kumo_status_testing)

    val connectionStatusText = stringResource(resolveTelemetryConnectionLabelRes(connectionStatus))
    val connectionValueColor = when (connectionStatus) {
        ConnectionStatus.CONNECTED -> KumoColor.TextPrimary
        ConnectionStatus.UNREACHABLE -> KumoColor.PingBad
        ConnectionStatus.CONNECTING,
        ConnectionStatus.DISCONNECTED -> KumoColor.TextSecondary
    }

    val securityStatus = stringResource(resolveTelemetrySecurityLabelRes(connectionStatus))
    val securityValueColor = if (connectionStatus == ConnectionStatus.CONNECTED) {
        KumoColor.TextPrimary
    } else {
        KumoColor.TextSecondary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .kumoCard(shape = KumoRadius.surfaceShape)
            .padding(horizontal = KumoSpacing.sm, vertical = KumoSpacing.sm)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // 1. Interactive Ping Latency Segment (>= 48dp touch target)
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = KumoLayout.MinTouchTarget)
                .testTag("kumo_ping_button")
                .clip(KumoRadius.controlShape)
                .semantics(mergeDescendants = true) {
                    if (pingSegmentContent is PingSegmentContent.SpinnerOnly) {
                        stateDescription = testingStateDesc
                    }
                }
                .appleClickable(
                    shape = KumoRadius.controlShape,
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.kumo_acc_test_ping),
                    onClick = onPingClick
                )
                .padding(horizontal = KumoSpacing.xs, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = PingDisplayState(
                    isTesting = isTesting,
                    display = pingDisplay,
                    dotColor = pingColor,
                    isError = pingSegmentContent is PingSegmentContent.Unavailable
                ),
                transitionSpec = {
                    val duration = if (reducedMotion) 0 else KumoMotion.FastMs
                    fadeIn(tween(duration, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(duration, easing = FastOutSlowInEasing))
                },
                label = "kumoPingRefresh"
            ) { state ->
                Row(
                    modifier = Modifier.heightIn(min = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (state.isTesting && !reducedMotion) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(if (state.display == null) 13.dp else 10.dp)
                                .testTag("kumo_ping_spinner"),
                            strokeWidth = if (state.display == null) 1.75.dp else 1.5.dp,
                            color = KumoColor.StatusTesting,
                            trackColor = KumoColor.WhiteHairlineSubtle
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(state.dotColor)
                        )
                    }
                    if (state.display != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.display,
                            style = KumoTextStyles.telemetryValue,
                            color = if (state.isError) KumoColor.PingBad else KumoColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.kumo_telemetry_ping),
                style = KumoTextStyles.telemetryLabel,
                color = KumoColor.TextTertiary,
                maxLines = 1
            )
        }

        TelemetryDivider()

        // 2. Connection Status
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = KumoSpacing.xs, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = connectionStatusText,
                style = KumoTextStyles.telemetryValue,
                color = connectionValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.kumo_telemetry_tunnel),
                style = KumoTextStyles.telemetryLabel,
                color = KumoColor.TextTertiary,
                maxLines = 1
            )
        }

        TelemetryDivider()

        // 3. Encryption / Security Posture
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = KumoSpacing.xs, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = securityStatus,
                style = KumoTextStyles.telemetryValue,
                color = securityValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.kumo_telemetry_security),
                style = KumoTextStyles.telemetryLabel,
                color = KumoColor.TextTertiary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TelemetryDivider() {
    Box(
        modifier = Modifier
            .width(KumoBorder.hairline)
            .fillMaxHeight(0.56f)
            .background(KumoColor.WhiteHairline)
    )
}

private data class PingDisplayState(
    val isTesting: Boolean,
    val display: String?,
    val dotColor: androidx.compose.ui.graphics.Color,
    val isError: Boolean
)
