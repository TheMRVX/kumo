package com.v2ray.ang.ui.kumo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.appleClickable
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing

/**
 * Dialog specification opened from Advanced Settings value/picker rows.
 */
sealed interface AdvancedSettingDialog {
    data class Picker(
        val title: String,
        val entries: List<String>,
        val values: List<String>,
        val selectedValue: String,
        val onSelect: (String) -> Unit
    ) : AdvancedSettingDialog

    data class TextInput(
        val title: String,
        val initialValue: String,
        val placeholder: String? = null,
        val isNumber: Boolean = false,
        val allowNegative: Boolean = false,
        val isPassword: Boolean = false,
        val onConfirm: (String) -> Unit
    ) : AdvancedSettingDialog
}

@Composable
fun KumoListPickerDialog(
    title: String,
    entries: List<String>,
    values: List<String>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KumoSpacing.xxl)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .kumoCard(
                        shape = KumoRadius.cardShape,
                        backgroundColor = KumoColor.ObsidianCard,
                        borderColor = KumoColor.WhiteHairlineHover
                    )
                    .padding(vertical = KumoSpacing.lg)
                    .testTag("kumo_setting_picker_dialog")
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KumoColor.TextPrimary,
                    modifier = Modifier.padding(horizontal = KumoSpacing.xl)
                )

                Spacer(modifier = Modifier.height(KumoSpacing.md))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    entries.forEachIndexed { index, label ->
                        val optionValue = values.getOrNull(index) ?: label
                        val isSelected = optionValue == selectedValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = KumoLayout.MinTouchTarget)
                                .testTag("kumo_setting_picker_option_$index")
                                .semantics(mergeDescendants = true) {}
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(optionValue)
                                        onDismiss()
                                    }
                                )
                                .background(
                                    if (isSelected) KumoColor.ElevatedSurface else Color.Transparent
                                )
                                .padding(horizontal = KumoSpacing.xl, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) KumoColor.TextPrimary else KumoColor.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(KumoSpacing.sm))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = KumoColor.AkatsukiRedVibrant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(KumoSpacing.sm))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KumoSpacing.lg),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_setting_dialog_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.kumo_cancel),
                            color = KumoColor.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KumoTextEditDialog(
    title: String,
    initialValue: String,
    placeholder: String? = null,
    isNumber: Boolean = false,
    allowNegative: Boolean = false,
    isPassword: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by rememberSaveable(title, initialValue) { mutableStateOf(initialValue) }
    var passwordVisible by rememberSaveable(title) { mutableStateOf(false) }

    val keyboardType = when {
        isPassword -> KeyboardType.Password
        isNumber && !allowNegative -> KeyboardType.Number
        else -> KeyboardType.Ascii
    }

    val visualTransformation = if (isPassword && !passwordVisible) {
        PasswordVisualTransformation()
    } else {
        VisualTransformation.None
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KumoSpacing.xxl)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .kumoCard(
                        shape = KumoRadius.cardShape,
                        backgroundColor = KumoColor.ObsidianCard,
                        borderColor = KumoColor.WhiteHairlineHover
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(KumoSpacing.xl)
                    .testTag("kumo_setting_text_dialog")
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KumoColor.TextPrimary
                )

                Spacer(modifier = Modifier.height(KumoSpacing.lg))

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = placeholder?.let { hint ->
                        {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KumoColor.TextTertiary
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onConfirm(draft)
                            onDismiss()
                        }
                    ),
                    trailingIcon = {
                        when {
                            isPassword -> {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.testTag("kumo_setting_password_visibility_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = stringResource(
                                            if (passwordVisible) {
                                                R.string.kumo_acc_hide_password
                                            } else {
                                                R.string.kumo_acc_show_password
                                            }
                                        ),
                                        tint = KumoColor.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            draft.isNotEmpty() -> {
                                IconButton(onClick = { draft = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.kumo_acc_clear_input),
                                        tint = KumoColor.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = KumoColor.TextPrimary,
                        unfocusedTextColor = KumoColor.TextPrimary,
                        focusedContainerColor = KumoColor.ElevatedSurface,
                        unfocusedContainerColor = KumoColor.ElevatedSurface,
                        focusedBorderColor = KumoColor.WhiteHairlineFocus,
                        unfocusedBorderColor = KumoColor.WhiteHairline,
                        cursorColor = KumoColor.TextPrimary
                    ),
                    shape = KumoRadius.controlShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kumo_setting_dialog_input")
                )

                Spacer(modifier = Modifier.height(KumoSpacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_setting_dialog_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.kumo_cancel),
                            color = KumoColor.TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(KumoSpacing.sm))

                    Box(
                        modifier = Modifier
                            .heightIn(min = KumoLayout.MinTouchTarget)
                            .testTag("kumo_setting_dialog_save")
                            .clip(KumoRadius.controlShape)
                            .background(KumoColor.AkatsukiRed, KumoRadius.controlShape)
                            .border(KumoBorder.hairline, Color.Transparent, KumoRadius.controlShape)
                            .appleClickable(
                                shape = KumoRadius.controlShape,
                                role = Role.Button,
                                onClick = {
                                    onConfirm(draft)
                                    onDismiss()
                                }
                            )
                            .padding(horizontal = KumoSpacing.xl, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.routing_settings_save),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
