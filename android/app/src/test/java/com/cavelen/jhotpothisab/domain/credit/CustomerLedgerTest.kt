package com.cavelen.jhotpothisab.domain.credit

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CustomerLedgerTest {

    private fun bill(
        id: Long,
        name: String?,
        total: String,
        paid: String = "0.00",
        status: PaymentStatus = PaymentStatus.ON_CREDIT,
        at: Long = id * 1_000,
        currency: BillCurrency = BillCurrency.BDT
    ) = CompletedBill(
        id = id,
        createdAtEpochMillis = at,
        items = listOf(
            BillItem("i$id", BigDecimal.ONE, "1", UnitType.PCS, BigDecimal(total), total, BigDecimal(total))
        ),
        totalAmount = BigDecimal(total),
        paidAmount = BigDecimal(paid),
        changeAmount = BigDecimal.ZERO,
        status = status,
        currency = currency,
        customerName = name
    )

    @Test
    fun `same customer typed differently adds up under one name`() {
        // "য়" typed as one code point or as য + nukta is the same letter.
        val composed = "Raয়han"
        val decomposed = "Raয়han"
        val customers = CustomerLedger.summarize(
            listOf(
                bill(1, "Tanvir", "100.00"),
                bill(2, "  tanvir  ", "250.00", paid = "50.00"),
                bill(3, "TANVIR", "40.00"),
                bill(4, composed, "10.00"),
                bill(5, decomposed, "15.00")
            ),
            BillCurrency.BDT
        )

        assertEquals(2, customers.size)
        val tanvir = customers.single { it.key == "tanvir" }
        assertEquals("TANVIR", tanvir.name) // latest spelling
        assertEquals(BigDecimal("340.00"), tanvir.totalDue)
        assertEquals(listOf(1L, 2L, 3L), tanvir.dueBills.map { it.id })
        assertEquals(BigDecimal("25.00"), customers.single { it.key != "tanvir" }.totalDue)
    }

    @Test
    fun `paid customers stay known with no due and dues count only the selected currency`() {
        val customers = CustomerLedger.summarize(
            listOf(
                bill(1, "Rima", "80.00", paid = "80.00", status = PaymentStatus.EXACT),
                bill(2, "Karim", "60.00", currency = BillCurrency.USD),
                bill(3, "Karim", "30.00"),
                bill(4, null, "500.00", paid = "500.00", status = PaymentStatus.EXACT)
            ),
            BillCurrency.BDT
        )

        assertEquals(listOf("Karim", "Rima"), customers.map { it.name })
        assertEquals(BigDecimal("30.00"), customers[0].totalDue)
        assertTrue(customers[0].hasDue)
        assertFalse(customers[1].hasDue)
        assertTrue(customers[1].dueBills.isEmpty())
    }

    @Test
    fun `typing a letter suggests names starting with it, then later words`() {
        val customers = CustomerLedger.summarize(
            listOf(
                bill(1, "Tanvir", "10.00"),
                bill(2, "Abdul Tarek", "20.00"),
                bill(3, "Tania", "30.00", paid = "30.00", status = PaymentStatus.EXACT),
                bill(4, "Rahim", "40.00"),
                bill(5, "তানিয়া", "50.00")
            ),
            BillCurrency.BDT
        )

        assertEquals(listOf("Tanvir", "Tania", "Abdul Tarek"), CustomerLedger.suggestions("t", customers).map { it.name })
        assertEquals(listOf("Tanvir", "Tania"), CustomerLedger.suggestions(" TAN ", customers).map { it.name })
        assertEquals(listOf("তানিয়া"), CustomerLedger.suggestions("তা", customers).map { it.name })
        assertTrue(CustomerLedger.suggestions("  ", customers).isEmpty())
        assertEquals(1, CustomerLedger.suggestions("t", customers, limit = 1).size)
        assertEquals("Rahim", CustomerLedger.find("rahim ", customers)?.name)
        assertNull(CustomerLedger.find("Rahima", customers))
    }

    @Test
    fun `a collected payment settles the oldest bills first`() {
        val dueBills = listOf(
            bill(2, "Rima", "300.00", paid = "100.00", at = 2_000),
            bill(1, "Rima", "150.00", at = 1_000),
            bill(3, "Rima", "50.00", at = 3_000)
        )

        val updates = CustomerLedger.allocatePayment(dueBills, BigDecimal("250"))!!

        assertEquals(listOf(1L, 2L), updates.map { it.first.id })
        val (first, second) = updates.map { it.second }
        assertEquals(PaymentStatus.EXACT, first.status)
        assertEquals(BigDecimal("150.00"), first.paidAmount)
        assertEquals(PaymentStatus.ON_CREDIT, second.status)
        assertEquals(BigDecimal("200.00"), second.paidAmount)
        assertEquals(BigDecimal("100.00"), second.dueAmount)
    }

    @Test
    fun `payments above the due or not positive are refused`() {
        val dueBills = listOf(bill(1, "Rima", "100.00", paid = "40.00"))

        assertNull(CustomerLedger.allocatePayment(dueBills, BigDecimal("60.01")))
        assertNull(CustomerLedger.allocatePayment(dueBills, BigDecimal.ZERO))
        val all = CustomerLedger.allocatePayment(dueBills, BigDecimal("60"))!!.single().second
        assertEquals(PaymentStatus.EXACT, all.status)
        assertEquals(BigDecimal("100.00"), all.paidAmount)
        assertEquals(0, all.dueAmount.signum())
    }

    @Test
    fun `renaming a part paid credit bill keeps what was paid`() {
        val partPaid = bill(1, "Rima", "100.00", paid = "40.00")

        val renamed = partPaid.editPayment(paid = false, name = "  Rima   Akter ")
        assertEquals("Rima Akter", renamed.customerName)
        assertEquals(BigDecimal("40.00"), renamed.paidAmount)
        assertEquals(BigDecimal("60.00"), renamed.dueAmount)

        val paidBill = bill(2, null, "100.00", paid = "100.00", status = PaymentStatus.EXACT)
        val onCredit = paidBill.editPayment(paid = false, name = "Rima")
        assertEquals(0, onCredit.paidAmount.signum())
        assertEquals(BigDecimal("100.00"), onCredit.dueAmount)
    }

    @Test
    fun `customer names are cleaned and keyed the same way`() {
        assertEquals("Abdul Karim", CustomerNames.clean("  Abdul \t Karim "))
        assertEquals("abdul karim", CustomerNames.key("ABDUL  KARIM"))
    }
}
