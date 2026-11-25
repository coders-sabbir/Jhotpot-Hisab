package com.cavelen.jhotpothisab.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.util.Locale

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

enum class BillCurrency(val symbol: String) {
    BDT("৳"), EUR("€"), USD("$"), CNY("¥")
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
    CHANGE_DUE,
    ON_CREDIT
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
    val total: BigDecimal,
    val productName: String = ""
)

data class CompletedBill(
    val id: Long = 0L,
    val createdAtEpochMillis: Long,
    val items: List<BillItem>,
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val changeAmount: BigDecimal,
    val status: PaymentStatus,
    val currency: BillCurrency = BillCurrency.BDT,
    val customerName: String? = null
) {
    /** What the customer still owes on this bill; zero unless it is on credit. */
    val dueAmount: BigDecimal
        get() = if (status == PaymentStatus.ON_CREDIT) {
            totalAmount.subtract(paidAmount).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }

    fun editPayment(paid: Boolean, name: String): CompletedBill {
        if (paid && status != PaymentStatus.ON_CREDIT) return this
        if (paid) return copy(status = PaymentStatus.EXACT, paidAmount = totalAmount, changeAmount = BigDecimal.ZERO)
        val cleanName = CustomerNames.clean(name)
        require(cleanName.isNotEmpty() && totalAmount.signum() > 0)
        return copy(
            status = PaymentStatus.ON_CREDIT,
            customerName = cleanName,
            // Renaming a part-paid credit bill keeps what was already paid.
            paidAmount = if (status == PaymentStatus.ON_CREDIT) paidAmount else BigDecimal.ZERO,
            changeAmount = BigDecimal.ZERO
        )
    }

    /** Applies [amount] collected later against this credit bill; settles it when nothing is left. */
    fun receive(amount: BigDecimal): CompletedBill {
        require(status == PaymentStatus.ON_CREDIT && amount.signum() > 0 && amount <= dueAmount)
        val newPaid = paidAmount.add(amount).setScale(2, RoundingMode.HALF_UP)
        return if (newPaid >= totalAmount) {
            copy(status = PaymentStatus.EXACT, paidAmount = totalAmount, changeAmount = BigDecimal.ZERO)
        } else {
            copy(paidAmount = newPaid, changeAmount = BigDecimal.ZERO)
        }
    }
}

object CustomerNames {
    private val SPACES = Regex("\\s+")

    /** Trims, collapses inner spaces and unifies Unicode forms so a typed name is stored one way. */
    fun clean(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFC).trim().replace(SPACES, " ")

    /** Matching key: the same person typed as "Tanvir", "tanvir " or with another Bangla encoding. */
    fun key(name: String): String = clean(name).lowercase(Locale.ROOT)
}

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
    val currency: BillCurrency = BillCurrency.BDT,
    val updateNotificationsEnabled: Boolean = false,
    val fcmTopicSubscribed: Boolean = false,
    val pendingTopicUnsubscribe: Boolean = false,
    val notificationPermissionAsked: Boolean = false,
    /** Optional shop identity printed on bills, reports and shared summaries. */
    val shopName: String = "",
    val shopPhone: String = ""
)
