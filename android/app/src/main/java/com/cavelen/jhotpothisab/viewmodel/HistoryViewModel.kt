package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.repository.BillStorage
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.history.SalesReport
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class HistoryUiState(
    val selectedPeriod: SalesReportPeriod = SalesReportPeriod.DAILY,
    val anchorDate: LocalDate = LocalDate.now(),
    val todayDate: LocalDate = LocalDate.now(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val report: SalesReport = SalesReport(
        periodStart = 0L,
        periodEnd = 0L,
        totalSales = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
        totalBills = 0,
        totalItems = 0,
        bills = emptyList()
    ),
    val selectedBill: CompletedBill? = null,
    val errorOccurred: Boolean = false,
    val billDeletedEvent: Boolean = false
) {
    val bills: List<CompletedBill> get() = report.bills
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val storage: BillStorage,
    private val clock: Clock = Clock.systemDefaultZone(),
    selectedCurrency: Flow<BillCurrency> = flowOf(BillCurrency.BDT)
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(SalesReportPeriod.DAILY)
    val selectedPeriod: StateFlow<SalesReportPeriod> = _selectedPeriod.asStateFlow()

    private val _anchorDate = MutableStateFlow(LocalDate.now(clock))
    val anchorDate: StateFlow<LocalDate> = _anchorDate.asStateFlow()

    private val selectedBillId = MutableStateFlow<Long?>(null)
    private val errorOccurred = MutableStateFlow(false)
    private val billDeletedEvent = MutableStateFlow(false)

    private val periodAndRange = combine(_selectedPeriod, _anchorDate) { period, anchor ->
        val normalized = DateRangeUtils.normalizeAnchor(period, anchor)
        val range = DateRangeUtils.computeDateRange(period, normalized, clock.zone)
        Triple(period, normalized, range)
    }

    private val reportFlow = combine(periodAndRange, selectedCurrency) { selection, currency ->
        selection to currency
    }.flatMapLatest { (selection, currency) ->
        val (period, anchor, range) = selection
        storage.observeSalesReport(range.startEpochMillis, range.endEpochMillis, currency).map { report ->
            HistoryUiState(
                selectedPeriod = period,
                anchorDate = anchor,
                todayDate = LocalDate.now(clock),
                zoneId = clock.zone,
                report = report
            )
        }
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        reportFlow,
        selectedBillId,
        errorOccurred,
        billDeletedEvent
    ) { state, selectedId, hasError, deletedFlag ->
        state.copy(
            selectedBill = state.report.bills.firstOrNull { it.id == selectedId },
            errorOccurred = hasError,
            billDeletedEvent = deletedFlag
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(
            anchorDate = LocalDate.now(clock),
            todayDate = LocalDate.now(clock),
            zoneId = clock.zone
        )
    )

    fun selectPeriod(period: SalesReportPeriod) {
        _selectedPeriod.value = period
        selectedBillId.value = null
    }

    fun navigatePeriod(delta: Int) {
        val period = _selectedPeriod.value
        _anchorDate.value = DateRangeUtils.shiftAnchor(period, _anchorDate.value, delta)
        selectedBillId.value = null
    }

    fun selectDate(date: LocalDate) {
        _anchorDate.value = DateRangeUtils.normalizeAnchor(_selectedPeriod.value, date)
        selectedBillId.value = null
    }

    fun selectWeek(weekStart: LocalDate) {
        _selectedPeriod.value = SalesReportPeriod.WEEKLY
        _anchorDate.value = DateRangeUtils.weekStartFor(weekStart)
        selectedBillId.value = null
    }

    fun selectMonth(yearMonth: YearMonth) {
        _selectedPeriod.value = SalesReportPeriod.MONTHLY
        _anchorDate.value = yearMonth.atDay(1)
        selectedBillId.value = null
    }

    fun jumpToToday() {
        val today = LocalDate.now(clock)
        _anchorDate.value = DateRangeUtils.normalizeAnchor(_selectedPeriod.value, today)
        selectedBillId.value = null
    }

    fun selectBill(billId: Long?) {
        selectedBillId.value = billId
    }

    suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String): Boolean =
        storage.updatePayment(bill, paid, name)

    fun deleteBill(billId: Long) {
        viewModelScope.launch {
            val result = storage.deleteCompletedBill(billId)
            if (result.isSuccess) {
                if (selectedBillId.value == billId) {
                    selectedBillId.value = null
                }
                errorOccurred.value = false
                billDeletedEvent.value = true
            } else {
                errorOccurred.value = true
            }
        }
    }

    fun consumeBillDeletedEvent() {
        billDeletedEvent.value = false
    }
}
