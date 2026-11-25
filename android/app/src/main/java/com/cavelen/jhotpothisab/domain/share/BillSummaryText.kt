package com.cavelen.jhotpothisab.domain.share

import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.credit.CustomerSummary
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Words used in a shared summary, already in the app language. */
data class SummaryLabels(
    val bill: String,
    val customer: String,
    val total: String,
    val paid: String,
    val due: String,
    val change: String,
    val totalDue: String,
    val thanks: String
)

/**
 * Short plain-text bill summaries for SMS and messaging apps. Deliberately separate from PDF
 * generation: no items, links or files, only the amounts the customer needs.
 */
object BillSummaryText {

    fun forBill(
        bill: CompletedBill,
        shopName: String?,
        labels: SummaryLabels,
        locale: Locale,
        zone: ZoneId
    ): String {
        fun money(value: BigDecimal) = formatMoney(value, bill.currency, locale)
        val date = DateRangeUtils.formatSingleDate(
            Instant.ofEpochMilli(bill.createdAtEpochMillis).atZone(zone).toLocalDate(), locale, shortMonth = false
        )
        val due = bill.dueAmount
        return buildList {
            shopName?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            add("${labels.bill}: #${DateRangeUtils.formatCount(bill.id, locale)} | $date")
            bill.customerName?.takeIf { it.isNotBlank() }?.let { add("${labels.customer}: $it") }
            add("${labels.total}: ${money(bill.totalAmount)}")
            add("${labels.paid}: ${money(bill.paidAmount)}")
            when {
                due.signum() > 0 -> add("${labels.due}: ${money(due)}")
                bill.changeAmount.signum() > 0 -> add("${labels.change}: ${money(bill.changeAmount)}")
            }
            add(labels.thanks)
        }.joinToString("\n")
    }

    /** What one customer owes in total, for the credit ledger. */
    fun forCustomerDues(
        customer: CustomerSummary,
        currency: BillCurrency,
        shopName: String?,
        unpaidBillsLine: String,
        labels: SummaryLabels,
        locale: Locale
    ): String = buildList {
        shopName?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
        add("${labels.customer}: ${customer.name}")
        add("${labels.totalDue}: ${formatMoney(customer.totalDue, currency, locale)}")
        if (customer.dueBills.isNotEmpty()) add(unpaidBillsLine)
        add(labels.thanks)
    }.joinToString("\n")

    private fun formatMoney(value: BigDecimal, currency: BillCurrency, locale: Locale): String =
        DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(value, currency), locale)
}
