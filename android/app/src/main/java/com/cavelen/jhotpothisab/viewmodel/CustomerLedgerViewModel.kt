package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cavelen.jhotpothisab.data.repository.BillStorage
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.credit.CustomerSummary
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal

/** Customers who bought on credit, with their dues in the selected currency. */
class CustomerLedgerViewModel(
    private val storage: BillStorage,
    selectedCurrency: Flow<BillCurrency> = flowOf(BillCurrency.BDT)
) : ViewModel() {

    /** Null until the first read from storage, so screens can tell "loading" from "no customers". */
    val customers: StateFlow<List<CustomerSummary>?> =
        combine(storage.observeNamedBills(), selectedCurrency) { bills, currency ->
            CustomerLedger.summarize(bills, currency)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    /** Records [amount] the customer paid against what they owe; false if it could not be saved. */
    suspend fun receivePayment(customer: CustomerSummary, amount: BigDecimal): Boolean =
        storage.receiveCustomerPayment(customer.dueBills, amount)
}
