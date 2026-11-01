package com.cavelen.jhotpothisab.domain.model

import java.math.BigDecimal

enum class UnitType {
    KG,
    G,
    L,
    PCS
}

enum class ActiveInput {
    QUANTITY,
    RATE,
    PAYMENT
}

enum class CalculatorMode {
    ADD_ITEMS,
    PAYMENT
}

enum class AppLanguage(val code: String) {
    BANGLA("bn"),
    ENGLISH("en")
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class PaymentStatus {
    EMPTY,
    INSUFFICIENT,
    EXACT,
    CHANGE_DUE
}

enum class ValidationError {
    EMPTY_QUANTITY,
    EMPTY_RATE,
    ZERO_QUANTITY,
    NEGATIVE_VALUE,
    INVALID_NUMBER,
    NON_INTEGER_PIECES,
    NUMBER_TOO_LARGE,
    EMPTY_PAYMENT,
    INSUFFICIENT_PAYMENT
}

data class BillItem(
    val id: String,
    val quantity: BigDecimal,
    val quantityDisplay: String,
    val unit: UnitType,
    val rate: BigDecimal,
    val rateDisplay: String,
    val total: BigDecimal
)

data class CompletedBill(
    val id: Long = 0L,
    val createdAtEpochMillis: Long,
    val items: List<BillItem>,
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val changeAmount: BigDecimal,
    val status: PaymentStatus
)

data class PaymentEvaluation(
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val changeAmount: BigDecimal,
    val remainingDue: BigDecimal,
    val isSufficient: Boolean,
    val status: PaymentStatus
)

data class AppPreferences(
    val language: AppLanguage = AppLanguage.BANGLA,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val currencyCode: String = "BDT",
    val updateNotificationsEnabled: Boolean = false,
    val fcmTopicSubscribed: Boolean = false,
    val pendingTopicUnsubscribe: Boolean = false,
    val notificationPermissionAsked: Boolean = false
)
