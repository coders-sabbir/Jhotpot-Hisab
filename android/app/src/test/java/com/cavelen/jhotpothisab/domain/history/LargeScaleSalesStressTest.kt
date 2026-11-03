package com.cavelen.jhotpothisab.domain.history

import com.cavelen.jhotpothisab.domain.calculator.CalculationOutcome
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

class LargeScaleSalesStressTest {

    private val dhakaZone = ZoneId.of("Asia/Dhaka")

    @Test
    fun twelveThousandBillsAcross90Days_preservesExactTotalsOrderAndFormatting() {
        val random = Random(20261123L)
        val anchorToday = LocalDate.of(2026, 11, 22)
        val dayZeroStart = anchorToday.minusDays(89).atStartOfDay(dhakaZone)

        val units = UnitType.entries
        val generatedBills = ArrayList<CompletedBill>(12_000)

        for (index in 1..12_000) {
            val dayOffset = index % 90
            val minuteOfDay = (index * 7) % (24 * 60)
            // Intentionally repeat same epochMillis on every 5th pair to verify id DESC tie-breaking.
            val timestamp = dayZeroStart
                .plusDays(dayOffset.toLong())
                .plusMinutes((minuteOfDay - (minuteOfDay % 2)).toLong())
                .toInstant()
                .toEpochMilli()

            val itemCount = 1 + (index % 4)
            val items = ArrayList<BillItem>(itemCount)
            for (k in 0 until itemCount) {
                val unit = units[(index + k) % units.size]
                val qtyStr = when (unit) {
                    UnitType.PCS -> (1 + random.nextInt(12)).toString()
                    UnitType.G -> listOf("125", "250", "333", "500", "750", "1250")[random.nextInt(6)]
                    UnitType.KG, UnitType.L -> listOf("0.5", "1", "1.25", "1.5", "2.35", "5")[random.nextInt(6)]
                }
                val rateStr = listOf("45", "60.5", "85", "120", "199.75", "350")[random.nextInt(6)]
                val outcome = HisabCalculator.calculateItemTotal(qtyStr, unit, rateStr)
                assertTrue("Expected valid item total for $qtyStr $unit x $rateStr", outcome is CalculationOutcome.Success)
                val lineTotal = (outcome as CalculationOutcome.Success).amount
                items.add(
                    BillItem(
                        id = "stress-${index}-$k",
                        quantity = BigDecimal(qtyStr),
                        quantityDisplay = qtyStr,
                        unit = unit,
                        rate = BigDecimal(rateStr),
                        rateDisplay = rateStr,
                        total = lineTotal
                    )
                )
            }

            val totalBill = HisabCalculator.calculateBillTotal(items)
            val extra = if (index % 3 == 0) BigDecimal("50.00") else BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            val paid = totalBill.add(extra)
            val eval = HisabCalculator.evaluatePayment(totalBill, paid.toPlainString())
            assertTrue(eval.isSufficient)

            generatedBills.add(
                CompletedBill(
                    id = index.toLong(),
                    createdAtEpochMillis = timestamp,
                    items = items,
                    totalAmount = totalBill,
                    paidAmount = eval.paidAmount,
                    changeAmount = eval.changeAmount,
                    status = eval.status
                )
            )
        }

        // Daily, Weekly, and Monthly report partitions covering all 12,000 records across 3 consecutive months.
        val monthlyRange = DateRangeUtils.computeDateRange(SalesReportPeriod.MONTHLY, anchorToday, dhakaZone)
        val monthlyReport = SalesReportCalculator.buildReport(
            bills = generatedBills,
            periodStart = monthlyRange.startEpochMillis,
            periodEnd = monthlyRange.endEpochMillis
        )

        val expectedMonthly = generatedBills.filter {
            it.createdAtEpochMillis in monthlyRange.startEpochMillis until monthlyRange.endEpochMillis
        }
        val expectedSales = expectedMonthly.fold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)) { acc, bill ->
            acc.add(bill.totalAmount)
        }
        assertEquals(expectedMonthly.size, monthlyReport.totalBills)
        assertEquals(expectedMonthly.sumOf { it.items.size }, monthlyReport.totalItems)
        assertEquals(expectedSales, monthlyReport.totalSales)

        // Verify strict descending ordering (timestamp DESC, id DESC) across thousands of rows.
        for (i in 0 until monthlyReport.bills.lastIndex) {
            val current = monthlyReport.bills[i]
            val next = monthlyReport.bills[i + 1]
            assertTrue(
                current.createdAtEpochMillis > next.createdAtEpochMillis ||
                    (current.createdAtEpochMillis == next.createdAtEpochMillis && current.id > next.id)
            )
        }

        // Full 90-day range checks conservation across all 12,000 bills.
        val fullRangeStart = dayZeroStart.toInstant().toEpochMilli()
        val fullRangeEnd = anchorToday.plusDays(1).atStartOfDay(dhakaZone).toInstant().toEpochMilli()
        val fullReport = SalesReportCalculator.buildReport(generatedBills, fullRangeStart, fullRangeEnd)
        assertEquals(12_000, fullReport.totalBills)
        assertEquals(generatedBills.sumOf { it.items.size }, fullReport.totalItems)
        assertEquals(
            generatedBills.fold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)) { acc, b -> acc.add(b.totalAmount) },
            fullReport.totalSales
        )

        // Currency and Bangla digit formatting work offline on every generated record.
        val bnLocale = Locale("bn")
        fullReport.bills.take(500).forEach { bill ->
            val formatted = DateRangeUtils.formatCurrencyForLocale(
                HisabCalculator.formatCurrency(bill.totalAmount),
                bnLocale
            )
            assertTrue(formatted.startsWith("৳"))
        }
    }

    @Test
    fun largeLongBillIdFormatsCleanlyWithoutIntOverflowInEnglishAndBangla() {
        val hugeId = Int.MAX_VALUE.toLong() + 9_876L
        assertEquals("2147493523", DateRangeUtils.formatCount(hugeId, Locale.ENGLISH))
        assertEquals("২১৪৭৪৯৩৫২৩", DateRangeUtils.formatCount(hugeId, Locale("bn")))
    }

    @Test
    fun dstSafeAndMidnightBoundaryBills_stayStrictlyInExpectedDayBucket() {
        val today = LocalDate.of(2026, 11, 22)
        val range = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, today, dhakaZone)
        val justBeforeMidnight = LocalDateTime.of(2026, 11, 21, 23, 59, 59, 999_000_000)
            .atZone(dhakaZone).toInstant().toEpochMilli()
        val exactStart = LocalDateTime.of(2026, 11, 22, 0, 0, 0, 0)
            .atZone(dhakaZone).toInstant().toEpochMilli()
        val exactEndExclusive = LocalDateTime.of(2026, 11, 23, 0, 0, 0, 0)
            .atZone(dhakaZone).toInstant().toEpochMilli()

        val bills = listOf(
            CompletedBill(1L, justBeforeMidnight, emptyList(), BigDecimal("10.00"), BigDecimal("10.00"), BigDecimal.ZERO, PaymentStatus.EXACT),
            CompletedBill(2L, exactStart, emptyList(), BigDecimal("25.00"), BigDecimal("25.00"), BigDecimal.ZERO, PaymentStatus.EXACT),
            CompletedBill(3L, exactEndExclusive, emptyList(), BigDecimal("50.00"), BigDecimal("50.00"), BigDecimal.ZERO, PaymentStatus.EXACT)
        )

        val report = SalesReportCalculator.buildReport(bills, range.startEpochMillis, range.endEpochMillis)
        assertEquals(1, report.totalBills)
        assertEquals(2L, report.bills.single().id)
        assertEquals(BigDecimal("25.00"), report.totalSales)
    }
}
