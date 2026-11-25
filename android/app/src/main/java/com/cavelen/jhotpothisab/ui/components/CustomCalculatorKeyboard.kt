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
    isCreditPayment: Boolean,
    keyMinHeight: Dp,
    spacing: Dp,
    onKeypadAction: (KeypadAction) -> Unit,
    onEnterPressed: () -> Unit,
    onCompleteSaleOrFocusPayment: () -> Unit,
    modifier: Modifier = Modifier,
    compactLandscape: Boolean = false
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
        showCompleteSalePrimary && isCreditPayment -> stringResource(R.string.record_credit)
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
        val rows = if (compactLandscape) landscapeRows else standardRows
        rows.forEachIndexed { index, row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                for (action in row) {
                    KeypadButton(action, allowDecimal, keyMinHeight, Modifier.weight(1f)) { press(action) }
                }
                if (index == rows.lastIndex) {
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
                            .weight(if (compactLandscape) 3f else 2f)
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
    }
}

private val digitRows = listOf(
    listOf(KeypadAction.DIGIT_1, KeypadAction.DIGIT_2, KeypadAction.DIGIT_3),
    listOf(KeypadAction.DIGIT_4, KeypadAction.DIGIT_5, KeypadAction.DIGIT_6),
    listOf(KeypadAction.DIGIT_7, KeypadAction.DIGIT_8, KeypadAction.DIGIT_9)
)
private val standardRows = digitRows + listOf(
    listOf(KeypadAction.CLEAR, KeypadAction.DIGIT_0, KeypadAction.BACKSPACE), listOf(KeypadAction.DECIMAL)
)
private val landscapeRows = listOf(
    digitRows[0] + KeypadAction.CLEAR, digitRows[1] + KeypadAction.BACKSPACE,
    digitRows[2] + KeypadAction.DECIMAL, listOf(KeypadAction.DIGIT_0)
)

@Composable
private fun KeypadButton(
    action: KeypadAction, allowDecimal: Boolean, minHeight: Dp, modifier: Modifier, onClick: () -> Unit
) {
    val colors = JhotpotTheme.colors
    val label = when (action) {
        KeypadAction.CLEAR -> "C"
        KeypadAction.DECIMAL -> "."
        KeypadAction.BACKSPACE -> ""
        else -> action.name.removePrefix("DIGIT_")
    }
    val tag = when (action) {
        KeypadAction.CLEAR -> "key_clear"
        KeypadAction.DECIMAL -> "key_dot"
        KeypadAction.BACKSPACE -> "key_backspace"
        else -> "key_$label"
    }
    val enabled = allowDecimal || action != KeypadAction.DECIMAL
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = minHeight).testTag(tag),
        shape = JhotpotShapes.Button,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.secondarySurface,
            disabledContainerColor = colors.secondarySurface.copy(alpha = 0.5f)
        ),
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        if (action == KeypadAction.BACKSPACE) {
            Icon(Icons.AutoMirrored.Rounded.Backspace, stringResource(R.string.keypad_backspace),
                tint = colors.primaryText, modifier = Modifier.size(JhotpotDimens.IconMedium))
        } else {
            Text(
                text = label,
                fontSize = when (action) {
                    KeypadAction.CLEAR -> 18.sp
                    KeypadAction.DECIMAL -> 22.sp
                    else -> 20.sp
                },
                fontWeight = if (action == KeypadAction.CLEAR || action == KeypadAction.DECIMAL) FontWeight.Bold else FontWeight.SemiBold,
                color = when {
                    !enabled -> colors.secondaryText.copy(alpha = 0.4f)
                    action == KeypadAction.CLEAR -> colors.errorColor
                    else -> colors.primaryText
                },
                maxLines = 1
            )
        }
    }
}
