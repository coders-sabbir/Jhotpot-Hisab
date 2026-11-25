package com.cavelen.jhotpothisab.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.ui.credit.CustomerNameField
import com.cavelen.jhotpothisab.ui.credit.LocalCustomers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun EditPaymentDialog(
    bill: CompletedBill,
    onSave: suspend (CompletedBill, Boolean, String) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val customers = LocalCustomers.current.collectAsStateWithLifecycle().value.orEmpty()
    val original = remember(bill.id) { bill }
    val wasPaid = original.status != PaymentStatus.ON_CREDIT
    var paid by rememberSaveable { mutableStateOf(wasPaid) }
    var name by rememberSaveable { mutableStateOf(original.customerName.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val changed = paid != wasPaid || (!paid && CustomerNames.clean(name) != original.customerName)
    // Reuse a saved customer's spelling so their dues stay under one name.
    val savedName = CustomerLedger.find(name, customers)?.name ?: name
    // A part-paid credit bill keeps what was paid when only its name changes.
    val dueAfterEdit = if (wasPaid) original.totalAmount else original.dueAmount

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(context.getString(R.string.edit_payment)) },
        text = {
          // Dialog content gets the system context; keep the app language for the name field.
          CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paid, onClick = { paid = true }, enabled = !saving,
                        label = { Text(context.getString(R.string.status_paid)) })
                    FilterChip(selected = !paid, onClick = { paid = false }, enabled = !saving,
                        label = { Text(context.getString(R.string.unpaid)) })
                }
                if (!paid) {
                    CustomerNameField(
                        name = name,
                        onNameChange = { name = it },
                        customers = customers,
                        currency = original.currency,
                        enabled = !saving,
                        onDone = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (changed) {
                    Text(context.getString(if (paid) R.string.paid_after_edit else R.string.due_after_edit,
                        HisabCalculator.formatCurrency(if (paid) original.totalAmount else dueAfterEdit, original.currency)))
                }
                if (failed) Text(context.getString(R.string.payment_edit_failed))
            }
          }
        },
        confirmButton = {
            Button(enabled = changed && !saving && (paid || name.isNotBlank()), onClick = {
                if (saving) return@Button
                saving = true
                scope.launch {
                    try {
                        if (onSave(original, paid, savedName)) onDismiss() else failed = true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        failed = true
                    } finally {
                        saving = false
                    }
                }
            }) { Text(context.getString(R.string.save_changes)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(context.getString(R.string.cancel)) }
        }
    )
}
