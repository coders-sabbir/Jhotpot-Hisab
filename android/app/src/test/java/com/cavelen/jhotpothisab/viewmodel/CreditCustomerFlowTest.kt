package com.cavelen.jhotpothisab.viewmodel

import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CreditCustomerFlowTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Adds one item of [quantity] kg at [rate] and enters [paid] as the amount received. */
    private fun CalculatorViewModel.ring(quantity: Int, rate: Int, paid: String) {
        quantity.toString().forEach { onKeypadAction(KeypadAction.valueOf("DIGIT_$it")) }
        onEnterPressed()
        rate.toString().forEach { onKeypadAction(KeypadAction.valueOf("DIGIT_$it")) }
        onEnterPressed()
        selectActiveInput(ActiveInput.PAYMENT)
        paid.forEach { onKeypadAction(KeypadAction.valueOf("DIGIT_$it")) }
    }

    @Test
    fun `part payment saves the rest on credit and repeat customers add up`() = runTest {
        val storage = InMemoryBillStorage()
        val calculator = CalculatorViewModel(storage = storage)
        val ledger = CustomerLedgerViewModel(storage = storage)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { ledger.customers.collect {} }

        calculator.ring(quantity = 2, rate = 500, paid = "300")
        assertTrue(calculator.uiState.value.isCreditPayment)
        calculator.completeSaleOrFocusPayment()
        assertTrue(calculator.uiState.value.awaitingCreditName)
        calculator.completeSale(customerName = "  Tanvir  ")

        val first = storage.observeCompletedBills().first().single()
        assertEquals(PaymentStatus.ON_CREDIT, first.status)
        assertEquals("Tanvir", first.customerName)
        assertEquals(BigDecimal("300.00"), first.paidAmount)
        assertEquals(BigDecimal("700.00"), first.dueAmount)
        assertEquals("Tanvir", calculator.uiState.value.savedCreditCustomer)
        assertEquals(BigDecimal("700.00"), calculator.uiState.value.savedCreditDue)
        calculator.consumeSaleSavedEvent()
        assertNull(calculator.uiState.value.savedCreditCustomer)

        // Same person again, nothing paid this time.
        calculator.ring(quantity = 1, rate = 50, paid = "0")
        calculator.completeSaleOrFocusPayment()
        calculator.completeSale(customerName = "Tanvir")

        val tanvir = ledger.customers.value!!.single()
        assertEquals("Tanvir", tanvir.name)
        assertEquals(BigDecimal("750.00"), tanvir.totalDue)
        assertEquals(2, tanvir.dueBills.size)
    }

    @Test
    fun `a cash sale does not carry a credit customer`() = runTest {
        val calculator = CalculatorViewModel(storage = InMemoryBillStorage())
        calculator.ring(quantity = 1, rate = 20, paid = "50")
        calculator.completeSaleOrFocusPayment()

        assertTrue(calculator.uiState.value.saleSavedEvent)
        assertFalse(calculator.uiState.value.awaitingCreditName)
        assertNull(calculator.uiState.value.savedCreditCustomer)
    }

    @Test
    fun `receiving a payment lowers the customer's due oldest bill first`() = runTest {
        val storage = InMemoryBillStorage()
        val calculator = CalculatorViewModel(storage = storage)
        val ledger = CustomerLedgerViewModel(storage = storage)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { ledger.customers.collect {} }
        repeat(2) {
            calculator.ring(quantity = 1, rate = 100, paid = "0")
            calculator.completeSaleOrFocusPayment()
            calculator.completeSale(customerName = "Rima")
        }
        val rima = ledger.customers.value!!.single()
        assertEquals(BigDecimal("200.00"), rima.totalDue)

        assertFalse(ledger.receivePayment(rima, BigDecimal("200.01")))
        assertTrue(ledger.receivePayment(rima, BigDecimal("150")))

        val after = ledger.customers.value!!.single()
        assertEquals(BigDecimal("50.00"), after.totalDue)
        val bills = storage.observeCompletedBills().first().sortedBy { it.id }
        assertEquals(PaymentStatus.EXACT, bills[0].status)
        assertEquals(PaymentStatus.ON_CREDIT, bills[1].status)
        assertEquals(BigDecimal("50.00"), bills[1].paidAmount)

        // The old snapshot no longer matches storage, so it cannot be applied twice.
        assertFalse(ledger.receivePayment(rima, BigDecimal("10")))
        assertTrue(ledger.receivePayment(after, BigDecimal("50")))
        assertFalse(ledger.customers.value!!.single().hasDue)
        assertEquals("Rima", ledger.customers.value!!.single().name)
    }
}
