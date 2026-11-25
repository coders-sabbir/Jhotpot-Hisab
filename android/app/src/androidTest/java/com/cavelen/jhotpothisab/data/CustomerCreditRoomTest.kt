package com.cavelen.jhotpothisab.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cavelen.jhotpothisab.data.local.JhotpotHisabDatabase
import com.cavelen.jhotpothisab.data.repository.BillRepository
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class CustomerCreditRoomTest {

    private lateinit var db: JhotpotHisabDatabase
    private lateinit var repository: BillRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, JhotpotHisabDatabase::class.java).build()
        repository = BillRepository(db.billDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun sell(total: String, paid: String, name: String?) {
        val amount = BigDecimal(total)
        val paidAmount = BigDecimal(paid)
        val status = when {
            name != null -> PaymentStatus.ON_CREDIT
            paidAmount.compareTo(amount) == 0 -> PaymentStatus.EXACT
            else -> PaymentStatus.CHANGE_DUE
        }
        repository.saveCompletedSale(
            items = listOf(BillItem("i-$total-$paid", BigDecimal.ONE, "1", UnitType.PCS, amount, total, amount)),
            totalAmount = amount,
            paidAmount = paidAmount,
            changeAmount = if (status == PaymentStatus.CHANGE_DUE) paidAmount.subtract(amount) else BigDecimal("0.00"),
            status = status,
            currency = BillCurrency.BDT,
            customerName = name
        ).getOrThrow()
    }

    @Test
    fun partPaidCreditSalesAddUpPerCustomerAndPaymentsSettleOldestFirst() = runBlocking {
        sell("500.00", "200.00", "  Tanvir ")
        sell("100.00", "0.00", "tanvir")
        sell("80.00", "100.00", null)

        val named = repository.observeNamedBills().first()
        assertEquals(2, named.size)
        assertTrue(named.all { it.customerName == "Tanvir" || it.customerName == "tanvir" })

        val tanvir = CustomerLedger.summarize(named, BillCurrency.BDT).single()
        assertEquals(BigDecimal("400.00"), tanvir.totalDue)

        assertTrue(repository.receiveCustomerPayment(tanvir.dueBills, BigDecimal("350")))
        val afterBills = repository.observeNamedBills().first().sortedBy { it.id }
        assertEquals(PaymentStatus.EXACT, afterBills[0].status)
        assertEquals(BigDecimal("500.00"), afterBills[0].paidAmount)
        assertEquals(PaymentStatus.ON_CREDIT, afterBills[1].status)
        assertEquals(BigDecimal("50.00"), afterBills[1].paidAmount)
        assertEquals(
            BigDecimal("50.00"),
            CustomerLedger.summarize(afterBills, BillCurrency.BDT).single().totalDue
        )
    }

    @Test
    fun staleDuesAreRejectedWithoutChangingAnyBill() = runBlocking {
        sell("100.00", "0.00", "Rima")
        sell("60.00", "0.00", "Rima")
        val stale = CustomerLedger.summarize(repository.observeNamedBills().first(), BillCurrency.BDT).single()

        // The newer bill is paid elsewhere (history screen) before the ledger payment is saved.
        val newer = stale.dueBills.last()
        assertTrue(repository.updatePayment(newer, paid = true, name = "Rima"))

        // 130 would settle the first bill and touch the second, which changed: nothing is applied.
        assertFalse(repository.receiveCustomerPayment(stale.dueBills, BigDecimal("130")))
        val bills = repository.observeNamedBills().first().sortedBy { it.id }
        assertEquals(PaymentStatus.ON_CREDIT, bills[0].status)
        assertEquals(0, bills[0].paidAmount.signum())
        assertEquals(PaymentStatus.EXACT, bills[1].status)
    }

    @Test
    fun creditSaleCannotClaimMoreThanTheBill() = runBlocking {
        val result = repository.saveCompletedSale(
            items = listOf(BillItem("i", BigDecimal.ONE, "1", UnitType.PCS, BigDecimal.TEN, "10", BigDecimal.TEN)),
            totalAmount = BigDecimal("10.00"),
            paidAmount = BigDecimal("10.00"),
            changeAmount = BigDecimal("0.00"),
            status = PaymentStatus.ON_CREDIT,
            currency = BillCurrency.BDT,
            customerName = "Rima"
        )
        assertTrue(result.isFailure)
        assertTrue(repository.observeCompletedBills().first().isEmpty())
    }
}
