package com.cavelen.jhotpothisab.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/** The shop's own name and phone from Settings; blank until the shopkeeper sets them. */
data class ShopProfile(val name: String = "", val phone: String = "")

val LocalShopProfile = staticCompositionLocalOf { ShopProfile() }
