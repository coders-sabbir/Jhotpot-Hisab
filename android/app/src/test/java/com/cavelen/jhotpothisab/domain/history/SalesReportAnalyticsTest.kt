package com.cavelen.jhotpothisab.domain.history

import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.viewmodel.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class SalesReportAnalyticsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dhakaZone = ZoneId.of("Asia/Dhaka")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0, zone: ZoneId = dhakaZone): Long {
        return LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    private fun sampleItem(id: String, total: String): BillItem {
        return BillItem(
            id = id,
            quantity = BigDecimal("1"),
            quantityDisplay = "1",
            unit = UnitType.KG,
            rate = BigDecimal(total),
            rateDisplay = total,
            total = BigDecimal(total)
        )
    }

    private fun sampleBill(
        id: Long,
        createdAtMillis: Long,
        itemTotals: List<String>,
        status: PaymentStatus = PaymentStatus.EXACT
    ): CompletedBill {
        val items = itemTotals.mapIndexed { idx, amt -> sampleItem("i-$id-$idx", amt) }
        val total = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.total) }
        return CompletedBill(
            id = id,
            createdAtEpochMillis = createdAtMillis,
            items = items,
            totalAmount = total,
            paidAmount = total,
            changeAmount = BigDecimal.ZERO,
            status = status
        )
    }

    @Test
    fun dailyRangeExcludesExactMidnightOfNextDay() {
        val anchor = LocalDate.of(2026, 11, 22)
        val range = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, anchor, dhakaZone)
        val insideEnd = millisAt(2026, 11, 22, 23, 59)
        val exactNextMidnight = millisAt(2026, 11, 23, 0, 0)

        assertTrue(range.contains(range.startEpochMillis))
        assertTrue(range.contains(insideEnd))
        assertFalse(range.contains(exactNextMidnight))
    }

    @Test
    fun weeklyRangeStartsMondayAndEndsSundayExclusiveNextMonday() {
        // 2026-11-22 is a Sunday; week should be Mon Nov 16 .. Sun Nov 22
        val sunday = LocalDate.of(2026, 11, 22)
        val weekStart = DateRangeUtils.weekStartFor(sunday)
        val weekEnd = DateRangeUtils.weekEndInclusiveFor(sunday)
        assertEquals(LocalDate.of(2026, 11, 16), weekStart)
        assertEquals(LocalDate.of(2026, 11, 22), weekEnd)

        val range = DateRangeUtils.computeDateRange(SalesReportPeriod.WEEKLY, sunday, dhakaZone)
        assertTrue(range.contains(millisAt(2026, 11, 16, 0, 0)))
        assertTrue(range.contains(millisAt(2026, 11, 22, 23, 59)))
        assertFalse(range.contains(millisAt(2026, 11, 15, 23, 59)))
        assertFalse(range.contains(millisAt(2026, 11, 23, 0, 0)))
    }

    @Test
    fun monthlyAndYearTransitionsNavigateAccurately() {
        val dec2026 = LocalDate.of(2026, 12, 15)
        val jan2027 = DateRangeUtils.shiftAnchor(SalesReportPeriod.MONTHLY, dec2026, +1)
        assertEquals(LocalDate.of(2027, 1, 1), jan2027)

        val backToDec2026 = DateRangeUtils.shiftAnchor(SalesReportPeriod.MONTHLY, jan2027, -1)
        assertEquals(LocalDate.of(2026, 12, 1), backToDec2026)

        val febLeap = DateRangeUtils.computeDateRange(SalesReportPeriod.MONTHLY, LocalDate.of(2024, 2, 10), dhakaZone)
        assertTrue(febLeap.contains(millisAt(2024, 2, 29, 22, 0)))
        assertFalse(febLeap.contains(millisAt(2024, 3, 1, 0, 0)))
    }

    @Test
    fun timezoneDifferenceShiftsLocalDayGroupingCorrectly() {
        // 2026-11-22 20:00 UTC is 2026-11-23 02:00 in Asia/Dhaka (+06:00)
        val utcInstant = Instant.parse("2026-11-22T20:00:00Z").toEpochMilli()
        val utcNov22 = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, LocalDate.of(2026, 11, 22), ZoneId.of("UTC"))
        val dhakaNov22 = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, LocalDate.of(2026, 11, 22), dhakaZone)
        val dhakaNov23 = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, LocalDate.of(2026, 11, 23), dhakaZone)

        assertTrue(utcNov22.contains(utcInstant))
        assertFalse(dhakaNov22.contains(utcInstant))
        assertTrue(dhakaNov23.contains(utcInstant))
    }

    @Test
    fun salesReportAggregatesBigDecimalTotalsBillCountAndLineItemCount() {
        val bills = listOf(
            sampleBill(1L, millisAt(2026, 11, 22, 9, 15), listOf("35.50", "34.50")),
            sampleBill(2L, millisAt(2026, 11, 22, 16, 24), listOf("120.25", "80.25", "50.00")),
            sampleBill(3L, millisAt(2026, 11, 21, 23, 50), listOf("500.00"))
        )
        val range = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, LocalDate.of(2026, 11, 22), dhakaZone)
        val report = SalesReportCalculator.buildReport(bills, range.startEpochMillis, range.endEpochMillis)

        assertEquals(BigDecimal("320.50"), report.totalSales)
        assertEquals(2, report.totalBills)
        assertEquals(5, report.totalItems)
        assertEquals(listOf(2L, 1L), report.bills.map { it.id })
    }

    @Test
    fun emptyPeriodReturnsZeroTotalsAndEmptyList() {
        val range = DateRangeUtils.computeDateRange(SalesReportPeriod.MONTHLY, LocalDate.of(2026, 1, 1), dhakaZone)
        val report = SalesReportCalculator.buildReport(emptyList(), range.startEpochMillis, range.endEpochMillis)

        assertEquals(BigDecimal("0.00"), report.totalSales)
        assertEquals(0, report.totalBills)
        assertEquals(0, report.totalItems)
        assertTrue(report.bills.isEmpty())
    }

    @Test
    fun banglaAndEnglishPeriodFormattingUsesCorrectNumeralsAndLabels() {
        val today = LocalDate.of(2026, 11, 22)
        val bnDaily = DateRangeUtils.formatPeriodLabel(SalesReportPeriod.DAILY, today, today, "আজ", Locale("bn"))
        val enDaily = DateRangeUtils.formatPeriodLabel(SalesReportPeriod.DAILY, today, today, "Today", Locale.ENGLISH)
        val bnWeekly = DateRangeUtils.formatPeriodLabel(SalesReportPeriod.WEEKLY, today, today, "আজ", Locale("bn"))
        val bnMonthly = DateRangeUtils.formatPeriodLabel(SalesReportPeriod.MONTHLY, today, today, "আজ", Locale("bn"))

        assertEquals("২২ নভেম্বর, ২০২৬ (আজ)", bnDaily)
        assertEquals("22 November, 2026 (Today)", enDaily)
        assertEquals("১৬–২২ নভেম্বর, ২০২৬", bnWeekly)
        assertEquals("নভেম্বর ২০২৬", bnMonthly)
    }

    @Test
    fun viewModelSwitchesPeriodsNavigatesAndRefreshesTotalsOnDelete() = runTest {
        val storage = InMemoryBillStorage()
        storage.insertForTest(sampleBill(10L, millisAt(2026, 11, 22, 10, 0), listOf("100.00", "50.00")))
        storage.insertForTest(sampleBill(11L, millisAt(2026, 11, 20, 15, 0), listOf("200.00")))
        storage.insertForTest(sampleBill(12L, millisAt(2026, 11, 3, 11, 0), listOf("300.00")))

        val fixedClock = Clock.fixed(Instant.ofEpochMilli(millisAt(2026, 11, 22, 12, 0)), dhakaZone)
        val viewModel = HistoryViewModel(storage = storage, clock = fixedClock)
        val collector = launch { viewModel.uiState.collect { } }
        advanceUntilIdle()

        // Default: DAILY (Nov 22) -> 1 bill, 2 items, 150.00
        assertEquals(SalesReportPeriod.DAILY, viewModel.uiState.value.selectedPeriod)
        assertEquals(BigDecimal("150.00"), viewModel.uiState.value.report.totalSales)
        assertEquals(1, viewModel.uiState.value.report.totalBills)
        assertEquals(2, viewModel.uiState.value.report.totalItems)

        // WEEKLY (Nov 16 - Nov 22) -> 2 bills, 3 items, 350.00
        viewModel.selectPeriod(SalesReportPeriod.WEEKLY)
        advanceUntilIdle()
        assertEquals(BigDecimal("350.00"), viewModel.uiState.value.report.totalSales)
        assertEquals(2, viewModel.uiState.value.report.totalBills)
        assertEquals(3, viewModel.uiState.value.report.totalItems)

        // MONTHLY (Nov 2026) -> 3 bills, 4 items, 650.00
        viewModel.selectPeriod(SalesReportPeriod.MONTHLY)
        advanceUntilIdle()
        assertEquals(BigDecimal("650.00"), viewModel.uiState.value.report.totalSales)
        assertEquals(3, viewModel.uiState.value.report.totalBills)
        assertEquals(4, viewModel.uiState.value.report.totalItems)

        // Select Bill #10 for detail sheet, then delete it
        viewModel.selectBill(10L)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.selectedBill)

        viewModel.deleteBill(10L)
        advanceUntilIdle()
        assertEquals(BigDecimal("500.00"), viewModel.uiState.value.report.totalSales)
        assertEquals(2, viewModel.uiState.value.report.totalBills)
        assertEquals(2, viewModel.uiState.value.report.totalItems)
        assertTrue(viewModel.uiState.value.billDeletedEvent)

        // Previous month (Oct 2026) -> empty
        viewModel.selectMonth(YearMonth.of(2026, 10))
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.report.totalBills)
        assertEquals(BigDecimal("0.00"), viewModel.uiState.value.report.totalSales)

        collector.cancel()
    }
}
