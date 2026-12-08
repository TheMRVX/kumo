package com.v2ray.ang.ui.kumo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.KumoTheme

class KumoAdvancedSettingsActivity : HelperBaseComponentActivity() {

    @Composable
    override fun ScreenContent() {
        KumoTheme {
            KumoAdvancedSettingsScreen(
                onNavigateBack = { finish() }
            )
        }
    }
}

@Composable
fun KumoAdvancedSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val backIconSize = 22.dp
    val backIconOpticalInset = (KumoLayout.MinTouchTarget - backIconSize) / 2

    Scaffold(
        containerColor = KumoColor.PureBlack,
        topBar = {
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
                            .testTag("kumo_advanced_settings_back_button")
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
                        text = stringResource(R.string.kumo_advanced_settings),
                        style = MaterialTheme.typography.titleLarge,
                        color = KumoColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kumo_advanced_settings_title")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = KumoLayout.SheetMaxWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KumoSpacing.xxl, vertical = KumoSpacing.lg)
                    .testTag("kumo_advanced_settings_list"),
                verticalArrangement = Arrangement.spacedBy(KumoSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kumo_advanced_settings_empty_card")
                        .kumoCard(shape = KumoRadius.cardShape)
                        .padding(horizontal = KumoSpacing.xl, vertical = KumoSpacing.section),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(KumoColor.ElevatedSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = KumoColor.AkatsukiRedVibrant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(KumoSpacing.lg))

                    Text(
                        text = stringResource(R.string.kumo_advanced_settings),
                        style = MaterialTheme.typography.titleMedium,
                        color = KumoColor.TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(KumoSpacing.sm))

                    Text(
                        text = stringResource(R.string.kumo_advanced_settings_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KumoColor.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
