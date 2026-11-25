package com.cavelen.jhotpothisab.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.BillCurrency

val LocalBillCurrency = staticCompositionLocalOf { BillCurrency.BDT }

@Composable
fun BillCurrency.displayLabel(): String {
    val title = when (this) {
        BillCurrency.BDT -> R.string.currency_bdt
        BillCurrency.EUR -> R.string.currency_eur
        BillCurrency.USD -> R.string.currency_usd
        BillCurrency.CNY -> R.string.currency_cny
    }
    return "${stringResource(title)} — $name ($symbol)"
}
