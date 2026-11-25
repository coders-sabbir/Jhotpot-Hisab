package com.cavelen.jhotpothisab.ui.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.model.PaymentEvaluation
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentSection(
    totalBill: BigDecimal,
    paidInput: String,
    evaluation: PaymentEvaluation,
    hasItems: Boolean,
    isActive: Boolean,
    onSelectPaidInput: () -> Unit,
    onQuickCash: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JhotpotTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelectPaidInput)
                .testTag("field_paid"),
            shape = JhotpotShapes.Input,
            color = if (isActive) colors.selectedSurface else colors.cardSurface,
            border = BorderStroke(
                width = if (isActive) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
                color = if (isActive) colors.primaryAccent else colors.cardBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.customer_paid, LocalBillCurrency.current.symbol),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${LocalBillCurrency.current.symbol}${paidInput.ifEmpty { "0" }}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (paidInput.isEmpty()) colors.secondaryText else colors.primaryText,
                        maxLines = 1,
                        modifier = Modifier.testTag("paid_amount_text")
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = colors.highlightText,
                    modifier = Modifier.size(JhotpotDimens.IconLarge)
                )
            }
        }

        // Responsive FlowRow so quick-cash notes never clip on 320dp or large font scaling
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("50", "100", "500", "1000").forEach { note ->
                OutlinedButton(
                    onClick = { onQuickCash(note) },
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("quick_cash_$note"),
                    shape = JhotpotShapes.Button,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.secondarySurface
                    ),
                    border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${LocalBillCurrency.current.symbol}$note",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        maxLines = 1
                    )
                }
            }
            if (hasItems && totalBill > BigDecimal.ZERO) {
                val exactRaw = HisabCalculator.normalizeDisplayNumber(totalBill.toPlainString())
                OutlinedButton(
                    onClick = { onQuickCash(exactRaw) },
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("quick_cash_exact"),
                    shape = JhotpotShapes.Button,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.selectedSurface
                    ),
                    border = BorderStroke(JhotpotDimens.BorderWidth, colors.primaryAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.exact_amount),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.highlightText,
                        maxLines = 1
                    )
                }
            }
        }

        val statusCardColor = when {
            !hasItems -> colors.cardSurface
            evaluation.status == PaymentStatus.INSUFFICIENT -> colors.errorColor.copy(alpha = 0.12f)
            evaluation.status == PaymentStatus.EXACT || evaluation.status == PaymentStatus.CHANGE_DUE ->
                colors.selectedSurface
            else -> colors.cardSurface
        }

        val statusBorderColor = when {
            !hasItems -> colors.cardBorder
            evaluation.status == PaymentStatus.INSUFFICIENT -> colors.errorColor.copy(alpha = 0.45f)
            evaluation.status == PaymentStatus.EXACT || evaluation.status == PaymentStatus.CHANGE_DUE ->
                colors.primaryAccent.copy(alpha = 0.55f)
            else -> colors.cardBorder
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payment_status_card"),
            shape = JhotpotShapes.StandardCard,
            color = statusCardColor,
            border = BorderStroke(JhotpotDimens.BorderWidth, statusBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasItems) {
                    Text(
                        text = stringResource(R.string.add_items_first),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                } else {
                    when (evaluation.status) {
                        PaymentStatus.EMPTY -> {
                            Text(
                                text = stringResource(R.string.enter_paid_prompt),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                        PaymentStatus.INSUFFICIENT, PaymentStatus.ON_CREDIT -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = colors.errorColor,
                                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                                )
                                Text(
                                    text = stringResource(R.string.remaining_due),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.errorColor
                                )
                            }
                            Text(
                                text = HisabCalculator.formatCurrency(evaluation.remainingDue, LocalBillCurrency.current),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.errorColor,
                                maxLines = 1,
                                modifier = Modifier.testTag("remaining_due_text")
                            )
                        }
                        PaymentStatus.EXACT -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.successColor,
                                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                                )
                                Text(
                                    text = stringResource(R.string.fully_paid_exact, LocalBillCurrency.current.symbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.successColor,
                                    modifier = Modifier.testTag("exact_paid_text")
                                )
                            }
                        }
                        PaymentStatus.CHANGE_DUE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.successColor,
                                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                                )
                                Text(
                                    text = stringResource(R.string.change_to_return),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.successColor
                                )
                            }
                            Text(
                                text = HisabCalculator.formatCurrency(evaluation.changeAmount, LocalBillCurrency.current),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.successColor,
                                maxLines = 1,
                                modifier = Modifier.testTag("change_amount_text")
                            )
                        }
                    }
                }
            }
        }
    }
}
