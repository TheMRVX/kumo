package com.v2ray.ang.ui.kumo.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.v2ray.ang.R
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.AboutActivity
import com.v2ray.ang.ui.backup.BackupActivity
import com.v2ray.ang.ui.checkupdate.CheckUpdateActivity
import com.v2ray.ang.ui.kumo.KumoAdvancedSettingsActivity
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.modifiers.kumoToggleable
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import com.v2ray.ang.ui.kumo.theme.tabular
import com.v2ray.ang.ui.logcat.LogcatActivity
import com.v2ray.ang.ui.perappproxy.PerAppProxyActivity
import com.v2ray.ang.ui.routing.RoutingSettingActivity
import com.v2ray.ang.ui.userasset.UserAssetActivity
import com.v2ray.ang.util.Utils

/**
 * Resolves the localized display entry corresponding to a stored setting value.
 * Falls back safely to [value] when [values] does not contain a match.
 */
internal fun resolveListEntryLabel(
    value: String,
    entries: List<String>,
    values: List<String>
): String {
    val idx = values.indexOf(value)
    return if (idx in entries.indices) entries[idx] else value
}

/**
 * Masks sensitive password values for display in setting rows and accessibility semantics.
 */
internal fun formatPasswordPreview(password: String): String =
    if (password.isEmpty()) "" else "••••••••"

/**
 * Collects one-shot [KumoSettingsEffect] emissions and routes navigation / error toasts.
 */
@Composable
fun KumoSettingsEffectHandler(viewModel: KumoSettingsViewModel) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is KumoSettingsEffect.ShowError -> context.toastError(effect.messageRes)
                KumoSettingsEffect.OpenPerAppProxy ->
                    context.startActivity(Intent(context, PerAppProxyActivity::class.java))
                KumoSettingsEffect.OpenRoutingSettings ->
                    context.startActivity(Intent(context, RoutingSettingActivity::class.java))
                KumoSettingsEffect.OpenUserAssets ->
                    context.startActivity(Intent(context, UserAssetActivity::class.java))
                KumoSettingsEffect.OpenBackup ->
                    context.startActivity(Intent(context, BackupActivity::class.java))
                KumoSettingsEffect.OpenLogcat ->
                    context.startActivity(Intent(context, LogcatActivity::class.java))
                KumoSettingsEffect.OpenSystemVpnSettings -> {
                    try {
                        context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                    } catch (_: Exception) {
                        context.toastError(R.string.toast_system_vpn_settings_unavailable)
                    }
                }
                is KumoSettingsEffect.OpenModeHelp -> Utils.openUri(context, effect.url)
                KumoSettingsEffect.OpenCheckUpdate ->
                    context.startActivity(Intent(context, CheckUpdateActivity::class.java))
                KumoSettingsEffect.OpenAbout ->
                    context.startActivity(Intent(context, AboutActivity::class.java))
                KumoSettingsEffect.OpenAdvancedSettings ->
                    context.startActivity(Intent(context, KumoAdvancedSettingsActivity::class.java))
            }
        }
    }
}

/**
 * Dispatches [KumoSettingsAction.Refresh] on every `ON_RESUME` so settings mutated in external
 * screens (e.g., routing, per-app proxy) and platform availability remain fresh.
 */
@Composable
fun KumoSettingsRefreshOnResume(viewModel: KumoSettingsViewModel) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAction(KumoSettingsAction.Refresh)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
fun KumoSettingsTopBar(
    title: String,
    backTestTag: String,
    titleTestTag: String,
    onNavigateBack: () -> Unit,
    isLoading: Boolean = false
) {
    val backIconSize = 22.dp
    val backIconOpticalInset = (KumoLayout.MinTouchTarget - backIconSize) / 2
    val loadingDesc = stringResource(R.string.kumo_acc_loading)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = KumoLayout.SheetMaxWidth)
                .padding(
                    start = (KumoSpacing.xxl - backIconOpticalInset).coerceAtLeast(0.dp),
                    end = KumoSpacing.xxl,
                    top = KumoSpacing.sm,
                    bottom = KumoSpacing.sm
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(KumoLayout.MinTouchTarget)
                    .testTag(backTestTag)
                    .clip(CircleShape)
                    .appleClickable(
                        shape = CircleShape,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.kumo_acc_navigate_back),
                        onClick = onNavigateBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.kumo_acc_navigate_back),
                    tint = KumoColor.TextPrimary,
                    modifier = Modifier.size(backIconSize)
                )
            }

            Spacer(modifier = Modifier.width(KumoSpacing.xs))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = KumoColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag(titleTestTag)
            )

            if (isLoading) {
                Spacer(modifier = Modifier.width(KumoSpacing.sm))
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(18.dp)
                        .testTag("kumo_settings_loading_indicator")
                        .semantics { contentDescription = loadingDesc },
                    strokeWidth = 2.dp,
                    color = KumoColor.AkatsukiRedVibrant,
                    trackColor = KumoColor.WhiteHairlineSubtle
                )
            }
        }
    }
}

@Composable
fun KumoSettingsDivider() {
    HorizontalDivider(
        thickness = KumoBorder.hairline,
        color = KumoColor.WhiteHairlineSubtle,
        modifier = Modifier.padding(horizontal = KumoSpacing.lg)
    )
}

@Composable
fun KumoCollapsibleSectionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    headerTestTag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(KumoMotion.StandardMs),
        label = "kumoSectionChevron"
    )
    val stateLabel = stringResource(
        if (expanded) R.string.kumo_acc_section_expanded else R.string.kumo_acc_section_collapsed
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .kumoCard(shape = KumoRadius.cardShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag(headerTestTag)
                .semantics(mergeDescendants = true) {
                    stateDescription = stateLabel
                }
                .appleClickable(
                    scaleDown = 0.99f,
                    alphaDown = 0.88f,
                    shape = KumoRadius.cardShape,
                    role = Role.Button,
                    onClick = onToggleExpand
                )
                .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = KumoColor.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(KumoSpacing.sm))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                KumoSettingsDivider()
                content()
            }
        }
    }
}

@Composable
fun KumoSettingSwitchRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .testTag(testTag)
            .alpha(if (enabled) 1f else 0.42f)
            .semantics(mergeDescendants = true) {}
            .kumoToggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                shape = KumoRadius.controlShape,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = KumoSpacing.lg, vertical = KumoSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = KumoColor.TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = KumoColor.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(KumoSpacing.md))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = KumoColor.AkatsukiRed,
                uncheckedThumbColor = KumoColor.TextSecondary,
                uncheckedTrackColor = KumoColor.ElevatedSurface,
                uncheckedBorderColor = KumoColor.WhiteHairline,
                disabledCheckedThumbColor = Color.White,
                disabledCheckedTrackColor = KumoColor.AkatsukiRed,
                disabledUncheckedThumbColor = KumoColor.TextSecondary,
                disabledUncheckedTrackColor = KumoColor.ElevatedSurface,
                disabledUncheckedBorderColor = KumoColor.WhiteHairline
            )
        )
    }
}

@Composable
fun KumoSettingActionRow(
    title: String,
    testTag: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .testTag(testTag)
            .alpha(if (enabled) 1f else 0.42f)
            .semantics(mergeDescendants = true) {}
            .appleClickable(
                enabled = enabled,
                scaleDown = 0.99f,
                alphaDown = 0.88f,
                shape = KumoRadius.controlShape,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick
            )
            .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = KumoColor.TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = KumoColor.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(KumoSpacing.sm))
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun KumoSettingValueRow(
    title: String,
    value: String,
    testTag: String,
    onClick: () -> Unit,
    placeholder: String = stringResource(R.string.kumo_settings_value_default),
    enabled: Boolean = true,
    isTabular: Boolean = false
) {
    val isEmpty = value.isBlank()
    val shownText = if (isEmpty) placeholder else value
    val valueStyle = if (isTabular) {
        MaterialTheme.typography.bodySmall.tabular()
    } else {
        MaterialTheme.typography.bodySmall
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .testTag(testTag)
            .alpha(if (enabled) 1f else 0.42f)
            .semantics(mergeDescendants = true) {}
            .appleClickable(
                enabled = enabled,
                scaleDown = 0.99f,
                alphaDown = 0.88f,
                shape = KumoRadius.controlShape,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = KumoSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = KumoColor.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = shownText,
                style = valueStyle,
                color = if (isEmpty) KumoColor.TextTertiary else KumoColor.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(KumoSpacing.sm))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = KumoColor.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
