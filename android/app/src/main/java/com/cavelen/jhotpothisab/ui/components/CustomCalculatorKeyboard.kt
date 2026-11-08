package com.cavelen.jhotpothisab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme

@Composable
fun CustomCalculatorKeyboard(
    activeInput: ActiveInput,
    allowDecimal: Boolean,
    isEditing: Boolean,
    hasItems: Boolean,
    isDraftBlank: Boolean,
    canCompleteSale: Boolean,
    keyMinHeight: Dp,
    spacing: Dp,
    onKeypadAction: (KeypadAction) -> Unit,
    onEnterPressed: () -> Unit,
    onCompleteSaleOrFocusPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val colors = JhotpotTheme.colors

    fun press(action: KeypadAction) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onKeypadAction(action)
    }

    val showCompleteSalePrimary = activeInput == ActiveInput.PAYMENT ||
        (hasItems && isDraftBlank && activeInput != ActiveInput.RATE && !isEditing)

    val primaryLabel = when {
        showCompleteSalePrimary -> stringResource(R.string.complete_sale)
        activeInput == ActiveInput.QUANTITY -> stringResource(R.string.enter_next_rate)
        isEditing -> stringResource(R.string.update_item)
        else -> stringResource(R.string.enter_add)
    }

    val primaryEnabled = if (activeInput == ActiveInput.PAYMENT) {
        canCompleteSale
    } else {
        true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitButton("7", "key_7", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_7) }
            DigitButton("8", "key_8", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_8) }
            DigitButton("9", "key_9", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_9) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitButton("4", "key_4", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_4) }
            DigitButton("5", "key_5", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_5) }
            DigitButton("6", "key_6", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_6) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            DigitButton("1", "key_1", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_1) }
            DigitButton("2", "key_2", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_2) }
            DigitButton("3", "key_3", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_3) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            OutlinedButton(
                onClick = { press(KeypadAction.CLEAR) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = keyMinHeight)
                    .testTag("key_clear"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "C",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.errorColor,
                    maxLines = 1
                )
            }

            DigitButton("0", "key_0", keyMinHeight, Modifier.weight(1f)) { press(KeypadAction.DIGIT_0) }

            OutlinedButton(
                onClick = { press(KeypadAction.BACKSPACE) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = keyMinHeight)
                    .testTag("key_backspace"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = stringResource(R.string.keypad_backspace),
                    tint = colors.primaryText,
                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            OutlinedButton(
                onClick = { press(KeypadAction.DECIMAL) },
                enabled = allowDecimal,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = keyMinHeight)
                    .testTag("key_dot"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface,
                    disabledContainerColor = colors.secondarySurface.copy(alpha = 0.5f)
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Text(
                    text = ".",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (allowDecimal) {
                        colors.primaryText
                    } else {
                        colors.secondaryText.copy(alpha = 0.4f)
                    },
                    maxLines = 1
                )
            }

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (showCompleteSalePrimary) {
                        onCompleteSaleOrFocusPayment()
                    } else {
                        onEnterPressed()
                    }
                },
                enabled = primaryEnabled,
                modifier = Modifier
                    .weight(2f)
                    .heightIn(min = keyMinHeight)
                    .testTag("key_enter"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryButton,
                    contentColor = colors.onPrimaryButton,
                    disabledContainerColor = colors.primaryButton.copy(alpha = 0.4f),
                    disabledContentColor = colors.onPrimaryButton.copy(alpha = 0.7f)
                ),
                contentPadding = PaddingValues(horizontal = JhotpotDimens.SpaceMd, vertical = JhotpotDimens.SpaceSm)
            ) {
                Text(
                    text = primaryLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showCompleteSalePrimary) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(JhotpotDimens.IconSmall)
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitButton(
    label: String,
    tag: String,
    minHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = JhotpotTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = minHeight)
            .testTag(tag),
        shape = JhotpotShapes.Button,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.secondarySurface
        ),
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
            maxLines = 1
        )
    }
}
