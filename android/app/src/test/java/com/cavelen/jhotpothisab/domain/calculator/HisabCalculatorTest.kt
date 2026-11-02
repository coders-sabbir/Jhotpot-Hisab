package com.cavelen.jhotpothisab.domain.calculator

import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class HisabCalculatorTest {

    @Test
    fun `exactly four internal unit types KG G L PCS exist`() {
        assertEquals(
            listOf(UnitType.KG, UnitType.G, UnitType.L, UnitType.PCS),
            UnitType.entries.toList()
        )
    }

    @Test
    fun `kg calculation computes exact total`() {
        val result = HisabCalculator.calculateItemTotal("2.5", UnitType.KG, "60")
        assertTrue(result is CalculationOutcome.Success)
        assertEquals(BigDecimal("150.00"), (result as CalculationOutcome.Success).amount)
    }

    @Test
    fun `g unit calculates based on price per kg`() {
        val result = HisabCalculator.calculateItemTotal("250", UnitType.G, "200")
        assertTrue(result is CalculationOutcome.Success)
        assertEquals(BigDecimal("50.00"), (result as CalculationOutcome.Success).amount)
    }

    @Test
    fun `L unit calculation computes exact total`() {
        val result = HisabCalculator.calculateItemTotal("2", UnitType.L, "120")
        assertTrue(result is CalculationOutcome.Success)
        assertEquals(BigDecimal("240.00"), (result as CalculationOutcome.Success).amount)
    }

    @Test
    fun `pcs calculation enforces whole numbers and rejects fractions`() {
        val ok = HisabCalculator.calculateItemTotal("3", UnitType.PCS, "15")
        assertTrue(ok is CalculationOutcome.Success)
        assertEquals(BigDecimal("45.00"), (ok as CalculationOutcome.Success).amount)

        val bad = HisabCalculator.calculateItemTotal("2.5", UnitType.PCS, "15")
        assertTrue(bad is CalculationOutcome.Failure)
        assertEquals(ValidationError.NON_INTEGER_PIECES, (bad as CalculationOutcome.Failure).error)
    }

    @Test
    fun `decimal rounding uses HALF_UP to 2 decimal places`() {
        val r1 = HisabCalculator.calculateItemTotal("333", UnitType.G, "100")
        assertEquals(BigDecimal("33.30"), (r1 as CalculationOutcome.Success).amount)

        val r2 = HisabCalculator.calculateItemTotal("5", UnitType.G, "1")
        assertEquals(BigDecimal("0.01"), (r2 as CalculationOutcome.Success).amount)
    }

    @Test
    fun `zero rate is valid while negative or empty rate fails`() {
        val zeroRate = HisabCalculator.calculateItemTotal("2", UnitType.KG, "0")
        assertTrue(zeroRate is CalculationOutcome.Success)
        assertEquals(BigDecimal("0.00"), (zeroRate as CalculationOutcome.Success).amount)

        assertEquals(
            ValidationError.EMPTY_RATE,
            (HisabCalculator.validateRate("") as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.NEGATIVE_VALUE,
            (HisabCalculator.validateRate("-10") as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.INVALID_NUMBER,
            (HisabCalculator.validateRate("12..5") as FieldValidation.Invalid).error
        )
    }

    @Test
    fun `multiple item totals sum accurately`() {
        val items = listOf(
            BillItem("1", BigDecimal("2.5"), "2.5", UnitType.KG, BigDecimal("60"), "60", BigDecimal("150.00")),
            BillItem("2", BigDecimal("500"), "500", UnitType.G, BigDecimal("200"), "200", BigDecimal("100.00")),
            BillItem("3", BigDecimal("2"), "2", UnitType.L, BigDecimal("120"), "120", BigDecimal("240.00")),
            BillItem("4", BigDecimal("3"), "3", UnitType.PCS, BigDecimal("15"), "15", BigDecimal("45.00"))
        )
        assertEquals(BigDecimal("535.00"), HisabCalculator.calculateBillTotal(items))
    }

    @Test
    fun `quantity validation rejects empty zero negative and invalid values`() {
        assertEquals(
            ValidationError.EMPTY_QUANTITY,
            (HisabCalculator.validateQuantity("", UnitType.KG) as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.ZERO_QUANTITY,
            (HisabCalculator.validateQuantity("0", UnitType.KG) as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.NEGATIVE_VALUE,
            (HisabCalculator.validateQuantity("-1", UnitType.KG) as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.INVALID_NUMBER,
            (HisabCalculator.validateQuantity("2..5", UnitType.KG) as FieldValidation.Invalid).error
        )
    }

    @Test
    fun `payment evaluation calculates remaining due exact and change accurately`() {
        val due = HisabCalculator.evaluatePayment(BigDecimal("435.00"), "300")
        assertEquals(PaymentStatus.INSUFFICIENT, due.status)
        assertEquals(BigDecimal("135.00"), due.remainingDue)
        assertFalse(due.isSufficient)

        val exact = HisabCalculator.evaluatePayment(BigDecimal("435.00"), "435")
        assertEquals(PaymentStatus.EXACT, exact.status)
        assertEquals(BigDecimal("0.00"), exact.changeAmount)
        assertTrue(exact.isSufficient)

        val change = HisabCalculator.evaluatePayment(BigDecimal("435.00"), "500")
        assertEquals(PaymentStatus.CHANGE_DUE, change.status)
        assertEquals(BigDecimal("65.00"), change.changeAmount)
        assertTrue(change.isSufficient)
    }

    @Test
    fun `keypad input prevents leading zeros and duplicate decimals`() {
        var text = ""
        text = HisabCalculator.applyKeypadInput(text, KeypadAction.DIGIT_0, allowDecimal = true)
        text = HisabCalculator.applyKeypadInput(text, KeypadAction.DIGIT_0, allowDecimal = true)
        assertEquals("0", text)
        text = HisabCalculator.applyKeypadInput(text, KeypadAction.DIGIT_5, allowDecimal = true)
        assertEquals("5", text)
        text = HisabCalculator.applyKeypadInput(text, KeypadAction.DECIMAL, allowDecimal = true)
        text = HisabCalculator.applyKeypadInput(text, KeypadAction.DECIMAL, allowDecimal = true)
        assertEquals("5.", text)
        assertEquals("5", HisabCalculator.applyKeypadInput("5", KeypadAction.DECIMAL, allowDecimal = false))
    }

    @Test
    fun `rejects scientific notation injection strings and overly large item totals`() {
        assertEquals(
            ValidationError.INVALID_NUMBER,
            (HisabCalculator.validateQuantity("1e5", UnitType.KG) as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.INVALID_NUMBER,
            (HisabCalculator.validateQuantity("10; DROP TABLE bills", UnitType.KG) as FieldValidation.Invalid).error
        )
        assertEquals(
            ValidationError.INVALID_NUMBER,
            (HisabCalculator.validateRate("+100") as FieldValidation.Invalid).error
        )
        val overflow = HisabCalculator.calculateItemTotal("999999999", UnitType.KG, "99")
        assertTrue(overflow is CalculationOutcome.Failure)
        assertEquals(ValidationError.NUMBER_TOO_LARGE, (overflow as CalculationOutcome.Failure).error)
    }

    @Test
    fun `keypad caps integer digits at 9 and fraction digits at 3`() {
        var intText = ""
        repeat(12) {
            intText = HisabCalculator.applyKeypadInput(intText, KeypadAction.DIGIT_9, allowDecimal = true)
        }
        assertEquals("999999999", intText)

        var fracText = "1."
        repeat(6) {
            fracText = HisabCalculator.applyKeypadInput(fracText, KeypadAction.DIGIT_5, allowDecimal = true)
        }
        assertEquals("1.555", fracText)
    }

    @Test
    fun `formatCurrency formats integers decimals and negative amounts consistently`() {
        assertEquals("৳1,500", HisabCalculator.formatCurrency(BigDecimal("1500.00")))
        assertEquals("৳1,500.75", HisabCalculator.formatCurrency(BigDecimal("1500.75")))
        assertEquals("-৳25.50", HisabCalculator.formatCurrency(BigDecimal("-25.50")))
    }
}
