package com.cavelen.jhotpothisab.domain.credit

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import java.math.BigDecimal
import java.math.RoundingMode

/** One customer who has bought on credit, with what they owe in one currency. */
data class CustomerSummary(
    val key: String,
    val name: String,
    val totalDue: BigDecimal,
    /** Unsettled credit bills in the selected currency, oldest first. */
    val dueBills: List<CompletedBill>,
    val creditBillCount: Int,
    val lastCreditAtEpochMillis: Long
) {
    val hasDue: Boolean get() = totalDue.signum() > 0
}

object CustomerLedger {
    private val ZERO_MONEY: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    private val ledgerOrder = compareByDescending<CustomerSummary> { it.hasDue }
        .thenByDescending { it.lastCreditAtEpochMillis }
        .thenBy { it.key }

    /**
     * Groups every named bill by customer. A name stays known after its bills are paid, so it is
     * still suggested; dues only count credit bills in [currency].
     */
    fun summarize(bills: List<CompletedBill>, currency: BillCurrency): List<CustomerSummary> {
        return bills
            .filter { !it.customerName.isNullOrBlank() }
            .groupBy { CustomerNames.key(it.customerName!!) }
            .map { (key, customerBills) ->
                val latest = customerBills.maxWith(compareBy<CompletedBill> { it.createdAtEpochMillis }.thenBy { it.id })
                val dueBills = customerBills
                    .filter { it.currency == currency && it.dueAmount.signum() > 0 }
                    .sortedWith(compareBy<CompletedBill> { it.createdAtEpochMillis }.thenBy { it.id })
                CustomerSummary(
                    key = key,
                    name = CustomerNames.clean(latest.customerName!!),
                    totalDue = dueBills.fold(ZERO_MONEY) { acc, bill -> acc.add(bill.dueAmount) }
                        .setScale(2, RoundingMode.HALF_UP),
                    dueBills = dueBills,
                    creditBillCount = customerBills.count { it.currency == currency },
                    lastCreditAtEpochMillis = latest.createdAtEpochMillis
                )
            }
            .sortedWith(ledgerOrder)
    }

    /** The saved customer a typed name refers to, if any. */
    fun find(name: String, customers: List<CustomerSummary>): CustomerSummary? {
        val key = CustomerNames.key(name)
        if (key.isEmpty()) return null
        return customers.firstOrNull { it.key == key }
    }

    /**
     * Names to offer while typing: names that start with the text first, then names with a later
     * word that starts with it ("ra" finds "Rahim" and "Abdur Rahman").
     */
    fun suggestions(query: String, customers: List<CustomerSummary>, limit: Int = 5): List<CustomerSummary> {
        val typed = CustomerNames.key(query)
        if (typed.isEmpty()) return emptyList()
        val startsWith = customers.filter { it.key.startsWith(typed) }
        val wordStarts = customers.filter { customer ->
            !customer.key.startsWith(typed) && customer.key.split(' ').any { it.startsWith(typed) }
        }
        return (startsWith.sortedWith(ledgerOrder) + wordStarts.sortedWith(ledgerOrder)).take(limit)
    }

    /**
     * Spreads a payment over the customer's unsettled bills, oldest first. Returns each bill with
     * its updated version, or null when the amount is not positive or exceeds what is owed.
     */
    fun allocatePayment(dueBills: List<CompletedBill>, amount: BigDecimal): List<Pair<CompletedBill, CompletedBill>>? {
        val payment = amount.setScale(2, RoundingMode.HALF_UP)
        val owed = dueBills.fold(BigDecimal.ZERO) { acc, bill -> acc.add(bill.dueAmount) }
        if (payment.signum() <= 0 || payment > owed) return null
        var left = payment
        val updates = mutableListOf<Pair<CompletedBill, CompletedBill>>()
        for (bill in dueBills.sortedWith(compareBy<CompletedBill> { it.createdAtEpochMillis }.thenBy { it.id })) {
            if (left.signum() <= 0) break
            val due = bill.dueAmount
            if (due.signum() <= 0) continue
            val applied = left.min(due)
            updates += bill to bill.receive(applied)
            left = left.subtract(applied)
        }
        return updates
    }
}
