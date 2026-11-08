package com.cavelen.jhotpothisab.ui.components

import androidx.annotation.StringRes
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError

@StringRes
fun ValidationError.toMessageRes(): Int = when (this) {
    ValidationError.EMPTY_QUANTITY -> R.string.err_empty_qty
    ValidationError.EMPTY_RATE -> R.string.err_empty_rate
    ValidationError.ZERO_QUANTITY -> R.string.err_zero_qty
    ValidationError.NEGATIVE_VALUE -> R.string.err_negative
    ValidationError.INVALID_NUMBER -> R.string.err_invalid_number
    ValidationError.NON_INTEGER_PIECES -> R.string.err_non_integer_pcs
    ValidationError.NUMBER_TOO_LARGE -> R.string.err_too_large
    ValidationError.EMPTY_PAYMENT -> R.string.err_empty_payment
    ValidationError.INSUFFICIENT_PAYMENT -> R.string.err_insufficient_payment
}

@StringRes
fun UnitType.labelRes(): Int = when (this) {
    UnitType.KG -> R.string.unit_kg
    UnitType.G -> R.string.unit_g
    UnitType.L -> R.string.unit_l
    UnitType.PCS -> R.string.unit_pcs
}

@StringRes
fun UnitType.rateSuffixRes(): Int = when (this) {
    UnitType.KG, UnitType.G -> R.string.per_kg
    UnitType.L -> R.string.per_litre
    UnitType.PCS -> R.string.per_piece
}
