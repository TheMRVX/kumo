package com.v2ray.ang.ui.kumo.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.rememberLocalizedDigits
import com.v2ray.ang.ui.kumo.theme.tabular

/**
 * Resolves the active step index (0..2) in the 3-step first-run guide:
 * 0 -> add service, 1 -> select server, 2 -> tap cloud to connect.
 */
internal fun resolveFirstRunActiveStep(
    hasServiceOrServers: Boolean,
    hasSelectedServer: Boolean
): Int = when {
    !hasServiceOrServers -> 0
    !hasSelectedServer -> 1
    else -> 2
}

/**
 * Lightweight, dismissible step-by-step first-run guide rendered for new users.
 * Automatically dismissed after the first verified connection or via the close button.
 */
@Composable
fun FirstRunGuideBanner(
    hasServiceOrServers: Boolean,
    hasSelectedServer: Boolean,
    isExpandedLayout: Boolean,
    onAddServiceStepClick: () -> Unit,
    onSelectServerStepClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStep = resolveFirstRunActiveStep(
        hasServiceOrServers = hasServiceOrServers,
        hasSelectedServer = hasSelectedServer
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kumo_first_run_guide")
            .kumoCard(
                shape = KumoRadius.surfaceShape,
                backgroundColor = KumoColor.ObsidianCard,
                borderColor = KumoColor.WhiteHairline
            )
            .padding(start = KumoSpacing.lg, end = KumoSpacing.xs, top = KumoSpacing.xs, bottom = KumoSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.kumo_first_run_guide_title),
                style = MaterialTheme.typography.labelLarge,
                color = KumoColor.TextSecondary
            )

            Box(
                modifier = Modifier
                    .size(KumoLayout.MinTouchTarget)
                    .testTag("kumo_first_run_guide_dismiss")
                    .clip(CircleShape)
                    .appleClickable(
                        shape = CircleShape,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.kumo_acc_dismiss_guide),
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.kumo_acc_dismiss_guide),
                    tint = KumoColor.TextTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = KumoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GuideStepRow(
                stepNumber = 1,
                text = stringResource(R.string.kumo_first_run_step_add_service),
                isCompleted = hasServiceOrServers,
                isActive = activeStep == 0,
                onClick = onAddServiceStepClick
            )
            GuideStepRow(
                stepNumber = 2,
                text = stringResource(
                    if (isExpandedLayout) R.string.kumo_first_run_step_select_server_expanded
                    else R.string.kumo_first_run_step_select_server
                ),
                isCompleted = hasSelectedServer,
                isActive = activeStep == 1,
                onClick = if (isExpandedLayout) null else onSelectServerStepClick
            )
            GuideStepRow(
                stepNumber = 3,
                text = stringResource(R.string.kumo_first_run_step_connect),
                isCompleted = false,
                isActive = activeStep == 2,
                onClick = null
            )
        }
    }
}

@Composable
private fun GuideStepRow(
    stepNumber: Int,
    text: String,
    isCompleted: Boolean,
    isActive: Boolean,
    onClick: (() -> Unit)?
) {
    val badgeBg = when {
        isActive -> KumoColor.AkatsukiRed
        isCompleted -> KumoColor.ElevatedSurface
        else -> KumoColor.ElevatedSurface
    }
    val textColor = when {
        isActive -> KumoColor.TextPrimary
        isCompleted -> KumoColor.TextTertiary
        else -> KumoColor.TextSecondary
    }

    val rowModifier = Modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {}
        .then(
            if (onClick != null) {
                Modifier.appleClickable(
                    scaleDown = 0.99f,
                    alphaDown = 0.85f,
                    shape = KumoRadius.xs.let { androidx.compose.foundation.shape.RoundedCornerShape(it) },
                    role = Role.Button,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
        .padding(vertical = 3.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = KumoColor.TextTertiary,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = rememberLocalizedDigits(stepNumber.toString()),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (isActive) Color.White else KumoColor.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
