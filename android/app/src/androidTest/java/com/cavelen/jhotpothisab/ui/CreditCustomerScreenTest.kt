package com.cavelen.jhotpothisab.ui

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.ui.calculator.CreditSaleDialog
import com.cavelen.jhotpothisab.ui.credit.CustomerLedgerScreen
import com.cavelen.jhotpothisab.ui.credit.LocalCustomers
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import com.cavelen.jhotpothisab.viewmodel.CustomerLedgerViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CreditCustomerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun storageWith(vararg sales: Triple<String, String, String>): InMemoryBillStorage = runBlocking {
        InMemoryBillStorage().apply {
            sales.forEachIndexed { index, (name, total, paid) ->
                val amount = BigDecimal(total)
                val paidAmount = BigDecimal(paid)
                insertForTest(
                    CompletedBill(
                        createdAtEpochMillis = 1_763_800_000_000L + index * 60_000L,
                        items = listOf(BillItem("i$index", BigDecimal.ONE, "1", UnitType.PCS, amount, total, amount)),
                        totalAmount = amount,
                        paidAmount = paidAmount,
                        changeAmount = BigDecimal.ZERO,
                        status = if (paidAmount < amount) PaymentStatus.ON_CREDIT else PaymentStatus.EXACT,
                        customerName = name
                    )
                )
            }
        }
    }

    @Composable
    private fun Localized(language: AppLanguage, content: @Composable () -> Unit) {
        val base = LocalContext.current
        // Same as MainActivity: keep the Activity in the chain for the PDF save launcher.
        val localized = ContextThemeWrapper(base, 0).apply {
            applyOverrideConfiguration(Configuration(base.resources.configuration).apply { setLocale(Locale(language.code)) })
        }
        CompositionLocalProvider(
            LocalContext provides localized,
            LocalConfiguration provides localized.resources.configuration
        ) {
            JhotpotHisabTheme(themeMode = ThemeMode.DARK, content = content)
        }
    }

    @Test
    fun typingFirstLetterSuggestsSavedCustomersWithDueAndAddsToTheirTotal() {
        val ledger = CustomerLedgerViewModel(
            storageWith(
                Triple("Tanvir", "500.00", "0.00"),
                Triple("Tania", "80.00", "80.00"),
                Triple("Rahim", "40.00", "0.00")
            )
        )
        var saved: Pair<String, BigDecimal>? = null
        composeRule.setContent {
            Localized(AppLanguage.ENGLISH) {
                CompositionLocalProvider(LocalCustomers provides ledger.customers) {
                    CreditSaleDialog(
                        evaluation = HisabCalculator.evaluatePayment(BigDecimal("300.00"), "100"),
                        currency = BillCurrency.BDT,
                        saving = false,
                        saveFailed = false,
                        onSave = { name, previousDue -> saved = name to previousDue },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("credit_bill_due").assertTextContains("৳200", substring = true)
        composeRule.onNodeWithTag("customer_name_input").performTextInput("t")
        composeRule.onNodeWithTag("customer_suggestion_tanvir").assertIsDisplayed()
            .assertTextContains("Due ৳500", substring = true)
        composeRule.onNodeWithTag("customer_suggestion_tania").assertTextContains("No due", substring = true)
        composeRule.onNodeWithTag("customer_suggestion_rahim").assertDoesNotExist()

        composeRule.onNodeWithTag("customer_suggestion_tanvir").performClick()
        composeRule.onNodeWithTag("customer_suggestions").assertDoesNotExist()
        composeRule.onNodeWithText("Total due with this bill", substring = true).assertTextContains("৳700", substring = true)
        composeRule.onNode(hasText("Save on credit") and hasAnyAncestor(isDialog())).performClick()

        assertEquals("Tanvir" to BigDecimal("500.00"), saved)
    }

    @Test
    fun banglaNameWithDifferentCaseOrSpacesIsSavedWithTheKnownSpelling() {
        val ledger = CustomerLedgerViewModel(storageWith(Triple("রিমা আক্তার", "120.00", "20.00")))
        var saved: Pair<String, BigDecimal>? = null
        composeRule.setContent {
            Localized(AppLanguage.BANGLA) {
                CompositionLocalProvider(LocalCustomers provides ledger.customers) {
                    CreditSaleDialog(
                        evaluation = HisabCalculator.evaluatePayment(BigDecimal("50.00"), "0"),
                        currency = BillCurrency.BDT,
                        saving = false,
                        saveFailed = false,
                        onSave = { name, previousDue -> saved = name to previousDue },
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("customer_name_input").performTextInput("রি")
        composeRule.onNodeWithTag("customer_suggestion_রিমা আক্তার").assertTextContains("বাকি ৳100", substring = true)
        composeRule.onNodeWithTag("customer_name_input").performTextInput("মা  আক্তার ")
        composeRule.onNodeWithText("বাকি রাখুন").performClick()

        assertEquals("রিমা আক্তার" to BigDecimal("100.00"), saved)
    }

    @Test
    fun ledgerShowsWhoOwesAndReceivingAPaymentLowersTheirDue() {
        val storage = storageWith(
            Triple("Tanvir", "500.00", "200.00"),
            Triple("Tanvir", "100.00", "0.00"),
            Triple("Rima", "60.00", "60.00")
        )
        val ledger = CustomerLedgerViewModel(storage)
        composeRule.setContent {
            Localized(AppLanguage.ENGLISH) {
                val customers by ledger.customers.collectAsStateWithLifecycle()
                CustomerLedgerScreen(customers = customers, onReceivePayment = ledger::receivePayment, onBack = {})
            }
        }

        composeRule.onNodeWithTag("ledger_total_due").assertTextContains("৳400", substring = true)
        composeRule.onNodeWithTag("ledger_customer_tanvir").assertTextContains("৳400", substring = true)
        composeRule.onNodeWithTag("ledger_customer_rima").assertTextContains("No due", substring = true)

        composeRule.onNodeWithTag("ledger_customer_tanvir").performClick()
        composeRule.onNodeWithTag("customer_total_due").assertTextContains("৳400", substring = true)
        composeRule.onNodeWithTag("receive_payment_button").performClick()
        composeRule.onNodeWithTag("receive_amount_input").performTextInput("৩৫০")
        composeRule.onNodeWithText("Due after this: ৳50").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_receive_payment").performClick()

        composeRule.waitUntil(5_000) {
            runBlocking { storage.observeCompletedBills().first() }.count { it.status == PaymentStatus.ON_CREDIT } == 1
        }
        composeRule.onNodeWithTag("customer_total_due").assertTextContains("৳50", substring = true)
        val stillOwed = runBlocking { storage.observeCompletedBills().first() }.single { it.status == PaymentStatus.ON_CREDIT }
        assertEquals(BigDecimal("50.00"), stillOwed.dueAmount)
        assertNull(runBlocking { storage.observeCompletedBills().first() }.firstOrNull { it.dueAmount.signum() < 0 })
    }
}
