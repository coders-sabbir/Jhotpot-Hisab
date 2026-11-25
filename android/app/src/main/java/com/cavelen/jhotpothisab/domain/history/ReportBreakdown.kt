package com.cavelen.jhotpothisab.domain.history

import com.cavelen.jhotpothisab.domain.model.CompletedBill
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One day of a weekly or monthly report. */
data class DailySalesRow(
    val date: LocalDate,
    val bills: Int,
    val sales: BigDecimal,
    val due: BigDecimal
)

/**
 * Figures for a printed report, derived from the same [SalesReport] the history screen shows.
 * Sales are bill totals (the app's definition); due is what is still unpaid on those bills now.
 */
data class ReportFigures(
    val sales: BigDecimal,
    val bills: Int,
    val items: Int,
    val due: BigDecimal,
    val firstDay: LocalDate,
    val lastDay: LocalDate,
    val days: List<DailySalesRow>,
    /** Oldest first, the order a printed list is read in. */
    val billsInOrder: List<CompletedBill>
)

object ReportBreakdown {
    private val ZERO_MONEY: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun figures(report: SalesReport, zone: ZoneId): ReportFigures {
        val ordered = report.bills.sortedWith(compareBy<CompletedBill> { it.createdAtEpochMillis }.thenBy { it.id })
        val days = ordered
            .groupBy { Instant.ofEpochMilli(it.createdAtEpochMillis).atZone(zone).toLocalDate() }
            .map { (date, bills) ->
                DailySalesRow(
                    date = date,
                    bills = bills.size,
                    sales = bills.fold(ZERO_MONEY) { acc, bill -> acc.add(bill.totalAmount.setScale(2, RoundingMode.HALF_UP)) },
                    due = bills.fold(ZERO_MONEY) { acc, bill -> acc.add(bill.dueAmount) }.setScale(2, RoundingMode.HALF_UP)
                )
            }
            .sortedBy { it.date }
        return ReportFigures(
            sales = report.totalSales,
            bills = report.totalBills,
            items = report.totalItems,
            due = report.bills.fold(ZERO_MONEY) { acc, bill -> acc.add(bill.dueAmount) }.setScale(2, RoundingMode.HALF_UP),
            firstDay = Instant.ofEpochMilli(report.periodStart).atZone(zone).toLocalDate(),
            // The period end is exclusive: the last day is the one just before it.
            lastDay = Instant.ofEpochMilli(maxOf(report.periodStart, report.periodEnd - 1)).atZone(zone).toLocalDate(),
            days = days,
            billsInOrder = ordered
        )
    }
}
