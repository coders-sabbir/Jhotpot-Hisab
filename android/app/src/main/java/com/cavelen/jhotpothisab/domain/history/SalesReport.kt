package com.cavelen.jhotpothisab.domain.history

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import java.math.BigDecimal
import java.math.RoundingMode

enum class SalesReportPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

data class DateRange(
    val startEpochMillis: Long,
    val endEpochMillis: Long
) {
    init {
        require(endEpochMillis >= startEpochMillis) {
            "endEpochMillis ($endEpochMillis) must be >= startEpochMillis ($startEpochMillis)"
        }
    }

    fun contains(timestampEpochMillis: Long): Boolean {
        return timestampEpochMillis >= startEpochMillis && timestampEpochMillis < endEpochMillis
    }
}

data class SalesReport(
    val periodStart: Long,
    val periodEnd: Long,
    val totalSales: BigDecimal,
    val totalBills: Int,
    val totalItems: Int,
    val bills: List<CompletedBill>,
    val currency: BillCurrency = BillCurrency.BDT
)

object SalesReportCalculator {
    private val ZERO_MONEY: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun buildReport(
        bills: List<CompletedBill>,
        periodStart: Long,
        periodEnd: Long,
        currency: BillCurrency = BillCurrency.BDT
    ): SalesReport {
        val sortedFiltered = bills
            .asSequence()
            .filter { it.currency == currency }
            .filter { it.createdAtEpochMillis >= periodStart && it.createdAtEpochMillis < periodEnd }
            .sortedWith(
                compareByDescending<CompletedBill> { it.createdAtEpochMillis }
                    .thenByDescending { it.id }
            )
            .toList()

        val totalSales = sortedFiltered.fold(ZERO_MONEY) { acc, bill ->
            acc.add(bill.totalAmount.setScale(2, RoundingMode.HALF_UP))
        }
        val totalBills = sortedFiltered.size
        val totalItems = sortedFiltered.sumOf { it.items.size }

        return SalesReport(
            periodStart = periodStart,
            periodEnd = periodEnd,
            totalSales = totalSales,
            totalBills = totalBills,
            totalItems = totalItems,
            currency = currency,
            bills = sortedFiltered
        )
    }
}
