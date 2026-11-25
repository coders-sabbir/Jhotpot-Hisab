package com.cavelen.jhotpothisab.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.ui.adaptive.FoldablePosture
import com.cavelen.jhotpothisab.ui.adaptive.computeAdaptiveUiSpec
import com.cavelen.jhotpothisab.ui.calculator.CalculatorScreen
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import com.cavelen.jhotpothisab.viewmodel.CalculatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class LocalizationAccessibilityMatrixTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun MatrixCalculatorHarness(
        viewModel: CalculatorViewModel,
        language: AppLanguage,
        width: Dp,
        height: Dp,
        fontScale: Float
    ) {
        val baseContext = LocalContext.current
        val baseDensity = LocalDensity.current
        val localizedContext = Configuration(baseContext.resources.configuration).run {
            setLocale(Locale(language.code))
            baseContext.createConfigurationContext(this)
        }
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedContext.resources.configuration,
            LocalDensity provides Density(baseDensity.density, fontScale)
        ) {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            JhotpotHisabTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.width(width).height(height)) {
                    CalculatorScreen(
                        uiState = uiState,
                        onSelectActiveInput = viewModel::selectActiveInput,
                        onChangeUnit = viewModel::changeUnit,
                        onKeypadAction = viewModel::onKeypadAction,
                        onQuickCash = viewModel::setQuickCash,
                        onEnterPressed = viewModel::onEnterPressed,
                        onAddButtonPressed = viewModel::onAddButtonPressed,
                        onCompleteSaleOrFocusPayment = viewModel::completeSaleOrFocusPayment,
                        onEditItem = viewModel::startEditItem,
                        onProductNameChange = viewModel::setEditingProductName,
                        onCancelEdit = viewModel::cancelEdit,
                        onDeleteItem = viewModel::deleteItem,
                        onClearAllItems = viewModel::clearAllItems,
                        onResetBill = viewModel::resetNewBill,
                        onConsumeSaleSaved = viewModel::consumeSaleSavedEvent,
                        onSaveCredit = { name -> viewModel.completeSale(BillCurrency.BDT, name) },
                        onDismissCredit = viewModel::dismissCreditForm,
                        onOpenHistory = {},
                        onOpenSettings = {}
                    )
                }
            }
        }
    }

    @Test
    fun banglaCompactPhone320dpAnd150PercentFont_keepsSummaryInputsAndKeypadInsideBounds() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            MatrixCalculatorHarness(
                viewModel = vm,
                language = AppLanguage.BANGLA,
                width = 320.dp,
                height = 568.dp,
                fontScale = 1.5f
            )
        }

        composeRule.onNodeWithText("ঝটপট হিসাব").assertIsDisplayed()
        val navBounds = composeRule.onNodeWithTag("fixed_top_navbar").getUnclippedBoundsInRoot()
        val kbBounds = composeRule.onNodeWithTag("fixed_bottom_keyboard").getUnclippedBoundsInRoot()
        val totalBounds = composeRule.onNodeWithTag("total_bill_text").getUnclippedBoundsInRoot()
        val rateBounds = composeRule.onNodeWithTag("field_rate").getUnclippedBoundsInRoot()

        assertTrue(navBounds.right <= 320.dp)
        assertTrue(kbBounds.bottom <= 568.dp)
        assertTrue(totalBounds.right <= 320.dp)
        assertTrue(rateBounds.right <= 320.dp)

        // Interactive entry works cleanly under Bangla + 1.5x font scale.
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("bill_items_list").performScrollToNode(hasTestTag("bill_items_count"))
        composeRule.onNodeWithTag("bill_items_count").assertIsDisplayed()
    }

    @Test
    fun landscape640x360WithLargeFont_scrollsItemsWhileKeepingTopBarAndKeypadFixed() {
        val vm = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            MatrixCalculatorHarness(
                viewModel = vm,
                language = AppLanguage.BANGLA,
                width = 640.dp,
                height = 360.dp,
                fontScale = 1.4f
            )
        }

        repeat(12) {
            composeRule.onNodeWithTag("key_1").performClick()
            composeRule.onNodeWithTag("key_enter").performClick()
            composeRule.onNodeWithTag("key_5").performClick()
            composeRule.onNodeWithTag("key_0").performClick()
            composeRule.onNodeWithTag("key_enter").performClick()
        }

        val navBefore = composeRule.onNodeWithTag("fixed_top_navbar").getUnclippedBoundsInRoot()
        val kbBefore = composeRule.onNodeWithTag("fixed_bottom_keyboard").getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag("bill_items_list").performScrollToIndex(8)

        val navAfter = composeRule.onNodeWithTag("fixed_top_navbar").getUnclippedBoundsInRoot()
        val kbAfter = composeRule.onNodeWithTag("fixed_bottom_keyboard").getUnclippedBoundsInRoot()

        assertEquals(navBefore.top, navAfter.top)
        assertEquals(navBefore.bottom, navAfter.bottom)
        assertEquals(kbBefore.top, kbAfter.top)
        assertEquals(kbBefore.bottom, kbAfter.bottom)
    }

    @Test
    fun foldableVerticalHingeSpec_enablesTwoPaneLayoutWithRespectToHingeBounds() {
        val posture = FoldablePosture(
            hasVerticalHinge = true,
            hingeBoundsLeftDp = 408.dp,
            hingeGapDp = 24.dp
        )
        val spec = computeAdaptiveUiSpec(
            maxWidth = 840.dp,
            maxHeight = 760.dp,
            fontScale = 1.5f,
            foldablePosture = posture
        )
        assertTrue(spec.useTwoPane)
        assertTrue(spec.wrapInputRow)
    }
}
