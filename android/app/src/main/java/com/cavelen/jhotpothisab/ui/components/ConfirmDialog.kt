package com.cavelen.jhotpothisab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme

@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = JhotpotTheme.colors
    val confirmLabel = stringResource(R.string.confirm)
    val cancelLabel = stringResource(R.string.cancel)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = JhotpotShapes.StandardCard,
        containerColor = colors.cardSurface,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorColor,
                    contentColor = colors.onErrorColor
                )
            ) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface,
                    contentColor = colors.primaryText
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
            ) {
                Text(
                    text = cancelLabel,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    )
}
