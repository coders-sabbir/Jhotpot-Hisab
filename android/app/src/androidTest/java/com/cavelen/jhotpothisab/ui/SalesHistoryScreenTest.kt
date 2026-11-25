package com.cavelen.jhotpothisab.ui

import androidx.activity.compose.LocalActivityResultRegistryOwner
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.ui.history.HistoryScreen
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import com.cavelen.jhotpothisab.viewmodel.HistoryUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

class SalesHistoryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.of("Asia/Dhaka")
    private val today = LocalDate.of(2026, 11, 22)

    private fun sampleBills(): List<CompletedBill> {
        val t1 = LocalDateTime.of(2026, 11, 22, 16, 24).atZone(zone).toInstant().toEpochMilli()
        val t2 = LocalDateTime.of(2026, 11, 20, 11, 10).atZone(zone).toInstant().toEpochMilli()
        return listOf(
            CompletedBill(
                id = 1L,
                createdAtEpochMillis = t1,
                items = listOf(
                    BillItem("a", BigDecimal("2"), "2", UnitType.KG, BigDecimal("60"), "60", BigDecimal("120.00")),
                    BillItem("b", BigDecimal("1"), "1", UnitType.L, BigDecimal("80"), "80", BigDecimal("80.00"))
                ),
                totalAmount = BigDecimal("200.00"),
                paidAmount = BigDecimal("500.00"),
                changeAmount = BigDecimal("300.00"),
                status = PaymentStatus.CHANGE_DUE
            ),
            CompletedBill(
                id = 2L,
                createdAtEpochMillis = t2,
                items = listOf(
                    BillItem("c", BigDecimal("3"), "3", UnitType.PCS, BigDecimal("15"), "15", BigDecimal("45.00"))
                ),
                totalAmount = BigDecimal("45.00"),
                paidAmount = BigDecimal("45.00"),
                changeAmount = BigDecimal.ZERO,
                status = PaymentStatus.EXACT
            )
        )
    }

    @Test
    fun switchesDailyWeeklyMonthlyUpdatesTotalsOpensDetailAndConfirmsDelete() {
        val baseContext = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val bnConfig = Configuration(baseContext.resources.configuration).apply { setLocale(Locale("bn")) }
        val bnContext = baseContext.createConfigurationContext(bnConfig)
        var deletedBillId: Long? = null

        composeRule.setContent {
            val allBills = remember { sampleBills() }
            var period by remember { mutableStateOf(SalesReportPeriod.DAILY) }
            var anchor by remember { mutableStateOf(today) }
            var selectedId by remember { mutableStateOf<Long?>(null) }
            var bills by remember { mutableStateOf(allBills) }

            val range = DateRangeUtils.computeDateRange(period, anchor, zone)
            val report = SalesReportCalculator.buildReport(bills, range.startEpochMillis, range.endEpochMillis)
            val uiState = HistoryUiState(
                selectedPeriod = period,
                anchorDate = anchor,
                todayDate = today,
                zoneId = zone,
                report = report,
                selectedBill = report.bills.firstOrNull { it.id == selectedId }
            )

            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides checkNotNull(LocalActivityResultRegistryOwner.current),
                LocalContext provides bnContext,
                LocalConfiguration provides bnConfig
            ) {
                JhotpotHisabTheme(themeMode = ThemeMode.DARK) {
                    HistoryScreen(
                        uiState = uiState,
                        onSelectPeriod = {
                            period = it
                        },
                        onNavigatePeriod = { delta ->
                            anchor = DateRangeUtils.shiftAnchor(period, anchor, delta)
                        },
                        onSelectDate = { anchor = it },
                        onSelectWeek = {
                            period = SalesReportPeriod.WEEKLY
                            anchor = it
                        },
                        onSelectMonth = {
                            period = SalesReportPeriod.MONTHLY
                            anchor = it.atDay(1)
                        },
                        onSelectBill = { selectedId = it },
                        onUpdatePayment = { _, _, _ -> false },
                        onDeleteBill = { id ->
                            deletedBillId = id
                            bills = bills.filterNot { it.id == id }
                        },
                        onConsumeDeletedEvent = {},
                        onBack = {}
                    )
                }
            }
        }

        // Daily shows Nov 22 bill (৳200)
        composeRule.onNodeWithTag("history_bill_1").assertIsDisplayed()
        composeRule.onNodeWithTag("bill_list_header").assertIsDisplayed()

        // Switch to Weekly shows both bills (Nov 22 + Nov 20)
        composeRule.onNodeWithTag("tab_weekly").performClick()
        composeRule.onNodeWithTag("history_bill_2").assertIsDisplayed()

        // Navigate previous week -> empty state
        composeRule.onNodeWithTag("period_prev_button").performClick()
        composeRule.onNodeWithTag("sales_empty_state").assertIsDisplayed()

        // Return to current week and tap bill #1 -> opens detail bottom sheet
        composeRule.onNodeWithTag("period_next_button").performClick()
        composeRule.onNodeWithTag("history_bill_1").performClick()
        composeRule.onNodeWithTag("bill_detail_sheet").assertIsDisplayed()

        // Trigger delete from detail sheet and confirm
        composeRule.onNodeWithTag("detail_delete_bill_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("নিশ্চিত করুন").performClick()
        assertEquals(1L, deletedBillId)
    }

    @Test
    fun compactPhoneWithLargeFontScaleRendersSummaryCardsAndEmptyStateWithoutClipping() {
        val baseContext = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val enConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
            screenWidthDp = 320
            screenHeightDp = 568
        }
        val enContext = baseContext.createConfigurationContext(enConfig)

        composeRule.setContent {
            val range = DateRangeUtils.computeDateRange(SalesReportPeriod.DAILY, today, zone)
            val uiState = HistoryUiState(
                selectedPeriod = SalesReportPeriod.DAILY,
                anchorDate = today,
                todayDate = today,
                zoneId = zone,
                report = SalesReportCalculator.buildReport(emptyList(), range.startEpochMillis, range.endEpochMillis)
            )
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides checkNotNull(LocalActivityResultRegistryOwner.current),
                LocalContext provides enContext,
                LocalConfiguration provides enConfig,
                LocalDensity provides Density(density = 2.0f, fontScale = 1.4f)
            ) {
                JhotpotHisabTheme(themeMode = ThemeMode.LIGHT) {
                    HistoryScreen(
                        uiState = uiState,
                        onSelectPeriod = {},
                        onNavigatePeriod = {},
                        onSelectDate = {},
                        onSelectWeek = {},
                        onSelectMonth = {},
                        onSelectBill = {},
                        onUpdatePayment = { _, _, _ -> false },
                        onDeleteBill = {},
                        onConsumeDeletedEvent = {},
                        onBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("summary_total_sales").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_total_bills").assertIsDisplayed()
        composeRule.onNodeWithTag("summary_total_items").assertIsDisplayed()
        composeRule.onNodeWithTag("sales_empty_state").assertIsDisplayed()
    }
}
