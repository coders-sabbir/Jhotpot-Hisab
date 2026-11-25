package com.cavelen.jhotpothisab.domain.calculator

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.PaymentEvaluation
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

sealed interface CalculationOutcome {
    data class Success(val amount: BigDecimal) : CalculationOutcome
    data class Failure(val error: ValidationError) : CalculationOutcome
}

sealed interface FieldValidation {
    data class Valid(val value: BigDecimal) : FieldValidation
    data class Invalid(val error: ValidationError) : FieldValidation
}

enum class KeypadAction {
    DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4,
    DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9,
    DECIMAL, CLEAR, BACKSPACE
}

object HisabCalculator {
    private val THOUSAND = BigDecimal("1000")
    private val MAX_ALLOWED_TOTAL = BigDecimal("999999999.99")
    val MAX_ALLOWED_BILL_TOTAL = BigDecimal("9999999999.99")
    private const val MAX_INTEGER_DIGITS = 9
    private const val MAX_FRACTION_DIGITS = 3

    private val INTEGER_CURRENCY_FORMAT: ThreadLocal<DecimalFormat> = ThreadLocal.withInitial {
        DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }

    private val DECIMAL_CURRENCY_FORMAT: ThreadLocal<DecimalFormat> = ThreadLocal.withInitial {
        DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    }

    fun validateQuantity(quantityRaw: String, unit: UnitType): FieldValidation {
        val qtyStr = quantityRaw.trim()
        if (qtyStr.isEmpty()) return FieldValidation.Invalid(ValidationError.EMPTY_QUANTITY)
        if (qtyStr.startsWith("-")) return FieldValidation.Invalid(ValidationError.NEGATIVE_VALUE)

        val quantity = parseBigDecimalStrict(qtyStr)
            ?: return FieldValidation.Invalid(ValidationError.INVALID_NUMBER)

        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return FieldValidation.Invalid(ValidationError.ZERO_QUANTITY)
        }

        if (unit == UnitType.PCS && !isWholeNumber(quantity)) {
            return FieldValidation.Invalid(ValidationError.NON_INTEGER_PIECES)
        }

        return FieldValidation.Valid(quantity)
    }

    fun validateRate(rateRaw: String): FieldValidation {
        val rateStr = rateRaw.trim()
        if (rateStr.isEmpty()) return FieldValidation.Invalid(ValidationError.EMPTY_RATE)
        if (rateStr.startsWith("-")) return FieldValidation.Invalid(ValidationError.NEGATIVE_VALUE)

        val rate = parseBigDecimalStrict(rateStr)
            ?: return FieldValidation.Invalid(ValidationError.INVALID_NUMBER)

        if (rate < BigDecimal.ZERO) {
            return FieldValidation.Invalid(ValidationError.NEGATIVE_VALUE)
        }

        return FieldValidation.Valid(rate)
    }

    fun calculateItemTotal(
        quantityRaw: String,
        unit: UnitType,
        rateRaw: String
    ): CalculationOutcome {
        val qtyValidation = validateQuantity(quantityRaw, unit)
        if (qtyValidation is FieldValidation.Invalid) {
            return CalculationOutcome.Failure(qtyValidation.error)
        }
        val quantity = (qtyValidation as FieldValidation.Valid).value

        val rateValidation = validateRate(rateRaw)
        if (rateValidation is FieldValidation.Invalid) {
            return CalculationOutcome.Failure(rateValidation.error)
        }
        val rate = (rateValidation as FieldValidation.Valid).value

        val effectiveQuantity = when (unit) {
            UnitType.KG, UnitType.L, UnitType.PCS -> quantity
            UnitType.G -> quantity.divide(THOUSAND, 6, RoundingMode.HALF_UP)
        }

        val total = effectiveQuantity
            .multiply(rate)
            .setScale(2, RoundingMode.HALF_UP)

        if (total > MAX_ALLOWED_TOTAL) {
            return CalculationOutcome.Failure(ValidationError.NUMBER_TOO_LARGE)
        }

        return CalculationOutcome.Success(total)
    }

    fun calculateBillTotal(items: List<BillItem>): BigDecimal {
        return items.fold(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)) { acc, item ->
            acc.add(item.total.setScale(2, RoundingMode.HALF_UP))
        }
    }

    fun evaluatePayment(totalAmount: BigDecimal, paidRaw: String): PaymentEvaluation {
        val total = totalAmount.setScale(2, RoundingMode.HALF_UP)
        val trimmed = paidRaw.trim()
        if (trimmed.isEmpty()) {
            return PaymentEvaluation(
                totalAmount = total,
                paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                changeAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                remainingDue = total,
                isSufficient = false,
                status = PaymentStatus.EMPTY
            )
        }

        val paid = parseBigDecimalStrict(trimmed)?.setScale(2, RoundingMode.HALF_UP)
            ?: return PaymentEvaluation(
                totalAmount = total,
                paidAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                changeAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                remainingDue = total,
                isSufficient = false,
                status = PaymentStatus.EMPTY
            )

        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            return PaymentEvaluation(
                totalAmount = total,
                paidAmount = paid,
                changeAmount = paid,
                remainingDue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                isSufficient = false,
                status = PaymentStatus.EMPTY
            )
        }

        val cmp = paid.compareTo(total)
        return when {
            cmp < 0 -> PaymentEvaluation(
                totalAmount = total,
                paidAmount = paid,
                changeAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                remainingDue = total.subtract(paid).setScale(2, RoundingMode.HALF_UP),
                isSufficient = false,
                status = PaymentStatus.INSUFFICIENT
            )
            cmp == 0 -> PaymentEvaluation(
                totalAmount = total,
                paidAmount = paid,
                changeAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                remainingDue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                isSufficient = true,
                status = PaymentStatus.EXACT
            )
            else -> PaymentEvaluation(
                totalAmount = total,
                paidAmount = paid,
                changeAmount = paid.subtract(total).setScale(2, RoundingMode.HALF_UP),
                remainingDue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                isSufficient = true,
                status = PaymentStatus.CHANGE_DUE
            )
        }
    }

    fun applyKeypadInput(
        current: String,
        action: KeypadAction,
        allowDecimal: Boolean
    ): String {
        return when (action) {
            KeypadAction.CLEAR -> ""
            KeypadAction.BACKSPACE -> if (current.isNotEmpty()) current.dropLast(1) else ""
            KeypadAction.DECIMAL -> {
                if (!allowDecimal || current.contains(".")) return current
                if (current.isEmpty()) "0." else "$current."
            }
            else -> {
                val digit = action.name.removePrefix("DIGIT_")
                if (current.contains(".")) {
                    val frac = current.substringAfter(".", "")
                    if (frac.length >= MAX_FRACTION_DIGITS) current else "$current$digit"
                } else {
                    if (current.length >= MAX_INTEGER_DIGITS) return current
                    when (current) {
                        "0" -> if (digit == "0") "0" else digit
                        else -> "$current$digit"
                    }
                }
            }
        }
    }

    fun normalizeQuantityForUnit(quantity: String, unit: UnitType): String {
        if (unit != UnitType.PCS || !quantity.contains(".")) return quantity
        val intPart = quantity.substringBefore(".")
        return if (intPart == "0" && quantity == "0.") "" else intPart
    }

    fun normalizeDisplayNumber(raw: String): String {
        val bd = parseBigDecimalStrict(raw.trim()) ?: return "0"
        val stripped = bd.stripTrailingZeros()
        return if (stripped.scale() < 0) {
            stripped.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
        } else {
            stripped.toPlainString()
        }
    }

    fun formatCurrency(amount: BigDecimal, currency: BillCurrency = BillCurrency.BDT): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val hasCents = scaled.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0
        val formatter = if (hasCents) {
            DECIMAL_CURRENCY_FORMAT.get() ?: DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
        } else {
            INTEGER_CURRENCY_FORMAT.get() ?: DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
        }
        val absFormatted = formatter.format(scaled.abs())
        return if (scaled < BigDecimal.ZERO) "-${currency.symbol}$absFormatted" else "${currency.symbol}$absFormatted"
    }

    private fun parseBigDecimalStrict(value: String): BigDecimal? {
        if (value.isEmpty() || value == ".") return null
        if (!Regex("""^\d+(\.\d+)?$""").matches(value)) return null
        return runCatching { BigDecimal(value) }.getOrNull()
    }

    private fun isWholeNumber(value: BigDecimal): Boolean {
        return value.stripTrailingZeros().scale() <= 0
    }
}
