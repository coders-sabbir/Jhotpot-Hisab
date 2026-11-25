package com.cavelen.jhotpothisab.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.PaymentEvaluation
import com.cavelen.jhotpothisab.ui.credit.CustomerNameField
import com.cavelen.jhotpothisab.ui.credit.LocalCustomers
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import java.math.BigDecimal

/**
 * Asks who is buying on credit. Saved customers are suggested while typing; picking one adds this
 * bill to what they already owe, and the dialog shows their total due before saving.
 */
@Composable
internal fun CreditSaleDialog(
    evaluation: PaymentEvaluation,
    currency: BillCurrency,
    saving: Boolean,
    saveFailed: Boolean,
    onSave: (name: String, previousDue: BigDecimal) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = JhotpotTheme.colors
    val customers = LocalCustomers.current.collectAsStateWithLifecycle().value.orEmpty()
    var name by rememberSaveable { mutableStateOf("") }
    val existing = CustomerLedger.find(name, customers)
    val previousDue = existing?.totalDue ?: BigDecimal.ZERO
    fun money(value: BigDecimal) = HisabCalculator.formatCurrency(value, currency)
    val save = {
        // Reuse the saved spelling so the same person is never split into two names.
        if (name.isNotBlank() && !saving) onSave(existing?.name ?: name, previousDue)
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = colors.cardSurface,
        title = { Text(context.getString(R.string.credit_sales)) },
        text = {
          // Dialog content gets the system context; keep the app language for the name field.
          CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (evaluation.paidAmount.signum() > 0) {
                    AmountLine(context.getString(R.string.total_bill), money(evaluation.totalAmount), colors.secondaryText)
                    AmountLine(context.getString(R.string.paid_now), money(evaluation.paidAmount), colors.secondaryText)
                }
                AmountLine(
                    label = context.getString(R.string.this_bill_due),
                    value = money(evaluation.remainingDue),
                    color = colors.errorColor,
                    bold = true,
                    modifier = Modifier.testTag("credit_bill_due")
                )
                CustomerNameField(
                    name = name,
                    onNameChange = { name = it },
                    customers = customers,
                    currency = currency,
                    enabled = !saving,
                    onDone = save,
                    autoFocus = true
                )
                when {
                    existing != null -> Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("credit_customer_totals")
                    ) {
                        AmountLine(context.getString(R.string.previous_due), money(previousDue), colors.secondaryText)
                        HorizontalDivider(color = colors.dividerColor)
                        AmountLine(
                            label = context.getString(R.string.total_due_after),
                            value = money(previousDue.add(evaluation.remainingDue)),
                            color = colors.errorColor,
                            bold = true
                        )
                    }
                    name.isNotBlank() -> Text(
                        text = context.getString(R.string.new_customer),
                        color = colors.highlightText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (saveFailed) Text(context.getString(R.string.err_database), color = colors.errorColor)
            }
          }
        },
        confirmButton = {
            Button(onClick = save, enabled = name.isNotBlank() && !saving) {
                Text(context.getString(R.string.record_credit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(context.getString(R.string.cancel)) }
        }
    )
}

@Composable
private fun AmountLine(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    val colors = JhotpotTheme.colors
    Row(
        // Read label and amount together with a screen reader.
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (bold) colors.primaryText else colors.secondaryText,
            fontSize = if (bold) 14.sp else 13.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = value,
            color = color,
            fontSize = if (bold) 15.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
