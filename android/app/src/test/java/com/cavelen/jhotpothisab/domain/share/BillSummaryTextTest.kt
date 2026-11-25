package com.cavelen.jhotpothisab.domain.share

import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.history.ReportBreakdown
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class BillSummaryTextTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val english = SummaryLabels("Bill", "Customer", "Total", "Paid", "Due", "Change", "Total due", "Thank you.")
    private val bangla = SummaryLabels("বিল", "কাস্টমার", "মোট", "জমা", "বাকি", "ফেরত", "মোট বাকি", "ধন্যবাদ।")

    // 26 Nov 2026 10:30 in Dhaka.
    private val at = LocalDate.of(2026, 11, 26).atTime(10, 30).atZone(dhaka).toInstant().toEpochMilli()

    private fun bill(
        id: Long,
        total: String,
        paid: String,
        change: String = "0.00",
        status: PaymentStatus,
        name: String? = null,
        epochMillis: Long = at,
        items: Int = 1
    ) = CompletedBill(
        id = id,
        createdAtEpochMillis = epochMillis,
        items = List(items) { BillItem("i$it", BigDecimal.ONE, "1", UnitType.KG, BigDecimal("10"), "10", BigDecimal("10"), "চাল") },
        totalAmount = BigDecimal(total),
        paidAmount = BigDecimal(paid),
        changeAmount = BigDecimal(change),
        status = status,
        currency = BillCurrency.BDT,
        customerName = name
    )

    @Test
    fun `credit bill summary has the amounts the customer needs and nothing else`() {
        val text = BillSummaryText.forBill(
            bill(12, "1000.00", "300.00", status = PaymentStatus.ON_CREDIT, name = "Tanvir", items = 40),
            "Rahim Store", english, Locale.ENGLISH, dhaka
        )

        assertEquals(
            """
            Rahim Store
            Bill: #12 | 26 November, 2026
            Customer: Tanvir
            Total: ৳1,000
            Paid: ৳300
            Due: ৳700
            Thank you.
            """.trimIndent(),
            text
        )
    }

    @Test
    fun `cash bill shows change, Bangla uses Bangla digits, and an unset shop name is left out`() {
        val text = BillSummaryText.forBill(
            bill(7, "120.50", "500.00", change = "379.50", status = PaymentStatus.CHANGE_DUE),
            "  ", bangla, Locale("bn"), dhaka
        )

        assertEquals(
            """
            বিল: #৭ | ২৬ নভেম্বর, ২০২৬
            মোট: ৳১২০.৫০
            জমা: ৳৫০০
            ফেরত: ৳৩৭৯.৫০
            ধন্যবাদ।
            """.trimIndent(),
            text
        )
    }

    @Test
    fun `summaries are short plain text without links, items or files`() {
        val bills = listOf(
            bill(1, "99999999.99", "0.00", status = PaymentStatus.ON_CREDIT, name = "A very long customer name that keeps going", items = 500),
            bill(2, "50.00", "50.00", status = PaymentStatus.EXACT)
        )
        for (b in bills) {
            val text = BillSummaryText.forBill(b, "Shop", english, Locale.ENGLISH, dhaka)
            assertTrue(text.lines().size <= 7)
            assertFalse(text.contains("http", ignoreCase = true))
            assertFalse(text.contains(".pdf", ignoreCase = true))
            assertFalse(text.contains("চাল"))
        }
        val customer = CustomerLedger.summarize(bills, BillCurrency.BDT).single { it.hasDue }
        val dues = BillSummaryText.forCustomerDues(customer, BillCurrency.BDT, "Shop", "Unpaid bills: 1", english, Locale.ENGLISH)
        assertEquals(
            "Shop\nCustomer: A very long customer name that keeps going\nTotal due: ৳99,999,999.99\nUnpaid bills: 1\nThank you.",
            dues
        )
    }

    @Test
    fun `report figures match the history totals and split by day in the business time zone`() {
        val start = LocalDate.of(2026, 11, 20).atStartOfDay(dhaka).toInstant().toEpochMilli()
        val end = LocalDate.of(2026, 11, 27).atStartOfDay(dhaka).toInstant().toEpochMilli()
        // 23:59 on the 20th and 00:01 on the 21st in Dhaka are different days though close in UTC.
        val lateOn20 = LocalDate.of(2026, 11, 20).atTime(23, 59).atZone(dhaka).toInstant().toEpochMilli()
        val earlyOn21 = LocalDate.of(2026, 11, 21).atTime(0, 1).atZone(dhaka).toInstant().toEpochMilli()
        val report = SalesReportCalculator.buildReport(
            listOf(
                bill(3, "200.00", "50.00", status = PaymentStatus.ON_CREDIT, name = "Rima", epochMillis = earlyOn21, items = 2),
                bill(1, "100.00", "100.00", status = PaymentStatus.EXACT, epochMillis = lateOn20),
                bill(2, "40.00", "100.00", change = "60.00", status = PaymentStatus.CHANGE_DUE, epochMillis = lateOn20)
            ),
            start, end, BillCurrency.BDT
        )

        val figures = ReportBreakdown.figures(report, dhaka)

        assertEquals(report.totalSales, figures.sales)
        assertEquals(BigDecimal("340.00"), figures.sales)
        assertEquals(3, figures.bills)
        assertEquals(4, figures.items)
        assertEquals(BigDecimal("150.00"), figures.due)
        assertEquals(LocalDate.of(2026, 11, 20), figures.firstDay)
        assertEquals(LocalDate.of(2026, 11, 26), figures.lastDay)
        assertEquals(listOf(1L, 2L, 3L), figures.billsInOrder.map { it.id })
        assertEquals(listOf(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21)), figures.days.map { it.date })
        assertEquals(BigDecimal("140.00"), figures.days[0].sales)
        assertEquals(BigDecimal("150.00"), figures.days[1].due)
        assertEquals(figures.sales, figures.days.fold(BigDecimal.ZERO) { acc, day -> acc.add(day.sales) })
    }

    @Test
    fun `an empty period still has its exact dates`() {
        val start = LocalDate.of(2026, 11, 1).atStartOfDay(dhaka).toInstant().toEpochMilli()
        val end = LocalDate.of(2026, 12, 1).atStartOfDay(dhaka).toInstant().toEpochMilli()
        val figures = ReportBreakdown.figures(SalesReportCalculator.buildReport(emptyList(), start, end), dhaka)

        assertEquals(0, figures.bills)
        assertEquals(0, figures.sales.signum())
        assertEquals(LocalDate.of(2026, 11, 30), figures.lastDay)
        assertTrue(figures.days.isEmpty())
    }
}
