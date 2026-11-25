package com.cavelen.jhotpothisab.viewmodel

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.repository.BillStorage
import com.cavelen.jhotpothisab.data.repository.DraftBillSnapshot
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.history.SalesReport
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CalculatorMode
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default unit is KG and active input starts on QUANTITY`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())
        assertEquals(UnitType.KG, vm.uiState.value.unit)
        assertEquals(ActiveInput.QUANTITY, vm.uiState.value.activeInput)
    }

    @Test
    fun `enter on valid quantity moves focus to RATE without adding item or clearing quantity`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onKeypadAction(KeypadAction.DECIMAL)
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onEnterPressed()

        val state = vm.uiState.value
        assertEquals(ActiveInput.RATE, state.activeInput)
        assertEquals("2.5", state.quantityInput)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun `enter on valid rate adds item clears inputs returns to QUANTITY and preserves unit`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        vm.changeUnit(UnitType.G)
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()

        assertEquals(ActiveInput.RATE, vm.uiState.value.activeInput)

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()

        val state = vm.uiState.value
        assertEquals(1, state.items.size)
        assertEquals(BigDecimal("100.00"), state.items.first().total)
        assertEquals(BigDecimal("100.00"), state.totalBill)
        assertEquals("", state.quantityInput)
        assertEquals("", state.rateInput)
        assertEquals(ActiveInput.QUANTITY, state.activeInput)
        assertEquals(UnitType.G, state.unit)
    }

    @Test
    fun `invalid quantity stays on QUANTITY and sets error without advancing`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        vm.onEnterPressed()
        assertEquals(ActiveInput.QUANTITY, vm.uiState.value.activeInput)
        assertEquals(ValidationError.EMPTY_QUANTITY, vm.uiState.value.validationError)

        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()
        assertEquals(ActiveInput.QUANTITY, vm.uiState.value.activeInput)
        assertEquals(ValidationError.ZERO_QUANTITY, vm.uiState.value.validationError)
    }

    @Test
    fun `invalid rate does not add item and stays on RATE`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onEnterPressed()
        assertEquals(ActiveInput.RATE, vm.uiState.value.activeInput)

        vm.onEnterPressed()
        assertEquals(ActiveInput.RATE, vm.uiState.value.activeInput)
        assertEquals(ValidationError.EMPTY_RATE, vm.uiState.value.validationError)
        assertTrue(vm.uiState.value.items.isEmpty())
    }

    @Test
    fun `pcs unit disables decimal input and strips fractional quantity`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        vm.changeUnit(UnitType.PCS)
        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onKeypadAction(KeypadAction.DECIMAL)
        vm.onKeypadAction(KeypadAction.DIGIT_5)

        assertEquals("25", vm.uiState.value.quantityInput)
    }

    @Test
    fun `product name follows the edited item through draft restore cancel and checkout`() = runTest {
        val storage = InMemoryBillStorage()
        val vm = CalculatorViewModel(storage = storage)
        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onEnterPressed()
        val item = vm.uiState.value.items.single()
        vm.startEditItem(item)
        vm.setEditingProductName("  দুধ  ")

        val restored = CalculatorViewModel(storage = storage)
        assertEquals(item.id, restored.uiState.value.editingItemId)
        restored.onAddButtonPressed()
        val named = restored.uiState.value.items.single()
        assertEquals(item.copy(productName = "দুধ"), named)

        restored.startEditItem(named)
        restored.setEditingProductName("Milk")
        restored.cancelEdit()
        assertEquals(named, restored.uiState.value.items.single())
        restored.setQuickCash("10")
        restored.completeSale()
        assertEquals(named, storage.observeCompletedBills().first().single().items.single())
    }

    @Test
    fun `zero payment saves a named credit bill only after confirmation`() = runTest {
        val storage = InMemoryBillStorage()
        val vm = CalculatorViewModel(storage = storage)
        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onEnterPressed()
        vm.selectActiveInput(ActiveInput.PAYMENT)
        assertFalse(vm.uiState.value.canCompleteSale)

        vm.setQuickCash("5")
        // Paying part of the bill now leaves the rest on credit.
        assertTrue(vm.uiState.value.isCreditPayment)
        assertTrue(vm.uiState.value.canCompleteSale)
        vm.onKeypadAction(KeypadAction.CLEAR)
        repeat(2) { vm.onKeypadAction(KeypadAction.DIGIT_0) }
        assertTrue(vm.uiState.value.canCompleteSale)
        vm.completeSaleOrFocusPayment(BillCurrency.EUR)
        assertTrue(vm.uiState.value.awaitingCreditName)
        vm.completeSale(BillCurrency.EUR, "  ")
        vm.dismissCreditForm()
        assertFalse(vm.uiState.value.awaitingCreditName)
        assertTrue(storage.observeCompletedBills().first().isEmpty())
        assertEquals(1, vm.uiState.value.items.size)

        vm.onEnterPressed(BillCurrency.EUR)
        vm.completeSale(BillCurrency.EUR, "  রিমা  ")
        vm.completeSale(BillCurrency.EUR, "রিমা")
        val bill = storage.observeCompletedBills().first().single()
        assertEquals("রিমা", bill.customerName)
        assertEquals(PaymentStatus.ON_CREDIT, bill.status)
        assertEquals(BillCurrency.EUR, bill.currency)
        assertEquals(BigDecimal("10.00"), bill.totalAmount)
        assertEquals(0, bill.paidAmount.signum())
        assertEquals(0, bill.changeAmount.signum())
        assertFalse(vm.uiState.value.awaitingCreditName)
    }

    @Test
    fun `payment mode computes change and completes sale into storage`() = runTest {
        val storage = InMemoryBillStorage()
        val vm = CalculatorViewModel(storage = storage)

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_6)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()

        assertEquals(BigDecimal("120.00"), vm.uiState.value.totalBill)

        vm.switchMode(CalculatorMode.PAYMENT)
        assertEquals(ActiveInput.PAYMENT, vm.uiState.value.activeInput)

        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)

        assertEquals(PaymentStatus.CHANGE_DUE, vm.uiState.value.paymentEvaluation.status)
        assertEquals(BigDecimal("380.00"), vm.uiState.value.paymentEvaluation.changeAmount)

        vm.onEnterPressed()
        val savedBills = storage.observeCompletedBills().first()
        assertEquals(1, savedBills.size)
        assertEquals(BigDecimal("120.00"), savedBills.first().totalAmount)
        assertEquals(UnitType.KG, vm.uiState.value.unit)
        assertEquals(ActiveInput.QUANTITY, vm.uiState.value.activeInput)
    }

    @Test
    fun `resetNewBill restores default KG unit and QUANTITY focus`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())
        vm.changeUnit(UnitType.L)
        vm.onKeypadAction(KeypadAction.DIGIT_3)
        vm.onEnterPressed()
        vm.resetNewBill()

        assertEquals(UnitType.KG, vm.uiState.value.unit)
        assertEquals(ActiveInput.QUANTITY, vm.uiState.value.activeInput)
        assertEquals("", vm.uiState.value.quantityInput)
        assertTrue(vm.uiState.value.items.isEmpty())
    }

    @Test
    fun `onAddButtonPressed moves from QUANTITY to RATE or adds item when both present`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())
        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onAddButtonPressed()
        assertEquals(ActiveInput.RATE, vm.uiState.value.activeInput)

        vm.onKeypadAction(KeypadAction.DIGIT_6)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onAddButtonPressed()
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(BigDecimal("120.00"), vm.uiState.value.totalBill)
    }

    @Test
    fun `clearAllItems removes all items while preserving unit`() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())
        vm.changeUnit(UnitType.G)
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_1)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()
        assertEquals(1, vm.uiState.value.items.size)

        vm.clearAllItems()
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals(BigDecimal("0.00"), vm.uiState.value.totalBill)
        assertEquals(UnitType.G, vm.uiState.value.unit)
    }

    @Test
    fun `completeSaleOrFocusPayment focuses PAYMENT when paid is empty then completes sale when paid entered`() = runTest {
        val storage = InMemoryBillStorage()
        val vm = CalculatorViewModel(storage = storage)

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()

        vm.completeSaleOrFocusPayment()
        assertEquals(ActiveInput.PAYMENT, vm.uiState.value.activeInput)

        vm.onKeypadAction(KeypadAction.DIGIT_2)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.completeSaleOrFocusPayment()

        val savedBills = storage.observeCompletedBills().first()
        assertEquals(1, savedBills.size)
        assertEquals(BigDecimal("100.00"), savedBills.first().totalAmount)
    }

    @Test
    fun `rapid repeated completeSale calls persist only a single bill while in flight`() = runTest {
        val schedulerDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(schedulerDispatcher)
        try {
            val gate = CompletableDeferred<Result<Long>>()
            var saveCalls = 0
            val gatedStorage = object : BillStorage {
                private val bills = MutableStateFlow<List<CompletedBill>>(emptyList())
                override fun observeCompletedBills(): Flow<List<CompletedBill>> = bills
                override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long, currency: BillCurrency): Flow<SalesReport> =
                    bills.map { SalesReportCalculator.buildReport(it, startEpochMillis, endEpochMillis, currency) }
                override suspend fun saveCompletedSale(
                    items: List<BillItem>,
                    totalAmount: BigDecimal,
                    paidAmount: BigDecimal,
                    changeAmount: BigDecimal,
                    status: PaymentStatus,
                    currency: BillCurrency,
                    customerName: String?
                ): Result<Long> {
                    saveCalls++
                    return gate.await()
                }
                override suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String) = error("Unexpected history edit")
                override suspend fun receiveCustomerPayment(dueBills: List<CompletedBill>, amount: BigDecimal) = error("Unexpected payment")
                override suspend fun deleteCompletedBill(billId: Long): Result<Unit> = Result.success(Unit)
                override suspend fun saveDraft(snapshot: DraftBillSnapshot) {}
                override suspend fun loadDraft(): DraftBillSnapshot? = null
                override suspend fun clearDraft() {}
            }

            val vm = CalculatorViewModel(storage = gatedStorage)
            advanceUntilIdle()

            vm.onKeypadAction(KeypadAction.DIGIT_2)
            vm.onEnterPressed()
            vm.onKeypadAction(KeypadAction.DIGIT_5)
            vm.onKeypadAction(KeypadAction.DIGIT_0)
            vm.onEnterPressed()
            vm.setQuickCash("100")

            vm.completeSale()
            assertTrue(vm.uiState.value.isSavingSale)
            vm.completeSale()
            vm.onEnterPressed()
            advanceUntilIdle()

            assertEquals(1, saveCalls)

            gate.complete(Result.success(1L))
            advanceUntilIdle()
            assertFalse(vm.uiState.value.isSavingSale)
            assertTrue(vm.uiState.value.saleSavedEvent)
        } finally {
            Dispatchers.setMain(testDispatcher)
        }
    }

    @Test
    fun `failed saveCompletedSale clears isSavingSale and surfaces databaseError for retry`() = runTest {
        var shouldFail = true
        val failingStorage = object : BillStorage {
            private val bills = MutableStateFlow<List<CompletedBill>>(emptyList())
            override fun observeCompletedBills(): Flow<List<CompletedBill>> = bills
            override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long, currency: BillCurrency): Flow<SalesReport> =
                bills.map { SalesReportCalculator.buildReport(it, startEpochMillis, endEpochMillis, currency) }
            override suspend fun saveCompletedSale(
                items: List<BillItem>,
                totalAmount: BigDecimal,
                paidAmount: BigDecimal,
                changeAmount: BigDecimal,
                status: PaymentStatus,
                currency: BillCurrency,
                customerName: String?
            ): Result<Long> = if (shouldFail) Result.failure(IllegalStateException("Disk full")) else Result.success(42L)
            override suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String) = error("Unexpected history edit")
            override suspend fun receiveCustomerPayment(dueBills: List<CompletedBill>, amount: BigDecimal) = error("Unexpected payment")
            override suspend fun deleteCompletedBill(billId: Long): Result<Unit> = Result.success(Unit)
            override suspend fun saveDraft(snapshot: DraftBillSnapshot) {}
            override suspend fun loadDraft(): DraftBillSnapshot? = null
            override suspend fun clearDraft() {}
        }

        val vm = CalculatorViewModel(storage = failingStorage)
        vm.onKeypadAction(KeypadAction.DIGIT_1)
        vm.onEnterPressed()
        vm.onKeypadAction(KeypadAction.DIGIT_5)
        vm.onKeypadAction(KeypadAction.DIGIT_0)
        vm.onEnterPressed()
        vm.setQuickCash("50")

        vm.completeSale()
        assertFalse(vm.uiState.value.isSavingSale)
        assertTrue(vm.uiState.value.databaseError)
        assertFalse(vm.uiState.value.saleSavedEvent)

        shouldFail = false
        vm.completeSale()
        assertFalse(vm.uiState.value.databaseError)
        assertTrue(vm.uiState.value.saleSavedEvent)
    }
}
