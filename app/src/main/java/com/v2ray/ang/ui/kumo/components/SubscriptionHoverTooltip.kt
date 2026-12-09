package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion

internal fun shouldShowAddSubscriptionHoverHint(
    hasActiveSubscription: Boolean,
    isDrawerExpanded: Boolean
): Boolean = !hasActiveSubscription && !isDrawerExpanded

/**
 * Floating hover-style callout tooltip displayed when no subscription is configured,
 * pointing downward toward the Subscription entry point and opening it directly on tap.
 */
@Composable
fun SubscriptionHoverTooltip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val floatOffsetDp = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "kumo_sub_hover_float")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "kumo_sub_hover_offset_y"
        )
        animated
    }

    val bubbleFill = KumoColor.SubtleSurface
    val bubbleBorder = KumoColor.WhiteHairlineFocus

    Column(
        modifier = modifier
            .heightIn(min = KumoLayout.MinTouchTarget)
            .offset(y = floatOffsetDp.dp)
            .testTag("kumo_add_subscription_hover_tooltip")
            .semantics(mergeDescendants = true) {}
            .appleClickable(
                scaleDown = 0.97f,
                alphaDown = 0.88f,
                shape = KumoRadius.pillShape,
                role = Role.Button,
                onClickLabel = stringResource(R.string.kumo_acc_open_service_management),
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = KumoRadius.pillShape,
                    clip = false
                )
                .clip(KumoRadius.pillShape)
                .background(bubbleFill, KumoRadius.pillShape)
                .border(KumoBorder.active, bubbleBorder, KumoRadius.pillShape)
                .padding(horizontal = KumoSpacing.md, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KumoSpacing.sm)
        ) {
            Icon(
                imageVector = Icons.Default.AddLink,
                contentDescription = null,
                tint = KumoColor.TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.kumo_add_subscription_hover_hint),
                style = MaterialTheme.typography.labelLarge,
                color = KumoColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Downward pointer caret fused to the bottom center of the floating pill
        Canvas(
            modifier = Modifier
                .size(width = 14.dp, height = 7.dp)
                .offset(y = (-1).dp)
        ) {
            val triangle = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(path = triangle, color = bubbleFill)

            val borderPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }
            drawPath(
                path = borderPath,
                color = bubbleBorder,
                style = Stroke(width = KumoBorder.active.toPx())
            )
        }
    }
}
