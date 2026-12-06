package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion

/**
 * Interactive KUMO pill button that appears once a VPN connection is established,
 * allowing the user to trigger (or cancel) a live connection latency test.
 */
@Composable
fun TestConnectionButton(
    visible: Boolean,
    isTesting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val enterTransition = if (reducedMotion) {
        EnterTransition.None
    } else {
        fadeIn(tween(KumoMotion.StandardMs, easing = FastOutSlowInEasing)) +
            expandVertically(
                animationSpec = tween(KumoMotion.StandardMs, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top
            )
    }
    val exitTransition = if (reducedMotion) {
        ExitTransition.None
    } else {
        fadeOut(tween(KumoMotion.FastMs, easing = FastOutSlowInEasing)) +
            shrinkVertically(
                animationSpec = tween(KumoMotion.FastMs, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top
            )
    }

    AnimatedVisibility(
        visible = visible,
        enter = enterTransition,
        exit = exitTransition,
        modifier = modifier
    ) {
        val colorSpec = if (reducedMotion) snap<Color>() else tween<Color>(
            durationMillis = KumoMotion.FastMs,
            easing = FastOutSlowInEasing
        )
        val backgroundColor by animateColorAsState(
            targetValue = if (isTesting) KumoColor.SelectedSurface else KumoColor.ElevatedSurface,
            animationSpec = colorSpec,
            label = "kumoTestConnBg"
        )
        val borderColor by animateColorAsState(
            targetValue = if (isTesting) {
                KumoColor.StatusTesting.copy(alpha = 0.65f)
            } else {
                KumoColor.AkatsukiBorderActive
            },
            animationSpec = colorSpec,
            label = "kumoTestConnBorder"
        )

        val buttonLabel = if (isTesting) {
            stringResource(R.string.kumo_status_testing)
        } else {
            stringResource(R.string.kumo_test_connection)
        }
        val clickLabel = if (isTesting) {
            stringResource(R.string.kumo_acc_cancel_connection_test)
        } else {
            stringResource(R.string.kumo_acc_test_ping)
        }

        Row(
            modifier = Modifier
                .padding(top = KumoSpacing.md)
                .heightIn(min = KumoLayout.MinTouchTarget)
                .testTag("kumo_test_connection_button")
                .semantics(mergeDescendants = true) {}
                .clip(KumoRadius.pillShape)
                .background(backgroundColor, KumoRadius.pillShape)
                .border(
                    width = KumoBorder.hairline,
                    color = borderColor,
                    shape = KumoRadius.pillShape
                )
                .appleClickable(
                    shape = KumoRadius.pillShape,
                    role = Role.Button,
                    onClickLabel = clickLabel,
                    onClick = onClick
                )
                .padding(horizontal = KumoSpacing.xl, vertical = KumoSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isTesting) {
                if (!reducedMotion) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.75.dp,
                        color = KumoColor.StatusTesting,
                        trackColor = KumoColor.WhiteHairlineSubtle
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(KumoColor.StatusTesting)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = KumoColor.AkatsukiRedVibrant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(KumoSpacing.sm))

            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelLarge,
                color = KumoColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
