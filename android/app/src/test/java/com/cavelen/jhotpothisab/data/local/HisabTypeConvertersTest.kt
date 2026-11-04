package com.cavelen.jhotpothisab.data.local

import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class HisabTypeConvertersTest {

    private val converters = HisabTypeConverters()

    @Test
    fun `BigDecimal converter handles valid null and malformed database values safely`() {
        assertEquals("123.45", converters.fromBigDecimal(BigDecimal("123.45")))
        assertNull(converters.fromBigDecimal(null))
        assertEquals(BigDecimal("123.45"), converters.toBigDecimal("123.45"))
        assertNull(converters.toBigDecimal(null))
        assertEquals(BigDecimal.ZERO, converters.toBigDecimal("CORRUPT_VALUE"))
    }

    @Test
    fun `PaymentStatus converter handles valid and unrecognized database strings safely`() {
        assertEquals("EXACT", converters.fromPaymentStatus(PaymentStatus.EXACT))
        assertEquals(PaymentStatus.CHANGE_DUE, converters.toPaymentStatus("CHANGE_DUE"))
        assertEquals(PaymentStatus.EXACT, converters.toPaymentStatus("UNKNOWN_LEGACY_STATUS"))
    }

    @Test
    fun `UnitType converter maps legacy aliases and unknown values safely`() {
        assertEquals(UnitType.KG, converters.toUnitType("KG"))
        assertEquals(UnitType.G, converters.toUnitType("GRAM"))
        assertEquals(UnitType.L, converters.toUnitType("LITRE"))
        assertEquals(UnitType.PCS, converters.toUnitType("PIECES"))
        assertEquals(UnitType.KG, converters.toUnitType("UNKNOWN_UNIT"))
    }
}
