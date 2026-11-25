package com.cavelen.jhotpothisab.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.AppLanguage
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.ui.calculator.CalculatorScreen
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import com.cavelen.jhotpothisab.viewmodel.CalculatorViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class CalculatorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun ResponsiveCalculatorHarness(
        viewModel: CalculatorViewModel,
        language: AppLanguage,
        width: Dp,
        height: Dp,
        fontScale: Float = 1.0f
    ) {
        val baseContext = LocalContext.current
        val baseDensity = LocalDensity.current
        val localizedContext = Configuration(baseContext.resources.configuration).run {
            setLocale(Locale(language.code))
            baseContext.createConfigurationContext(this)
        }
        key(language) {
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
    }

    @Test
    fun standardPhone393dp_singleRowOrderAddButtonSummaryAndBanglaSwitch() {
        val viewModel = CalculatorViewModel(storage = InMemoryBillStorage())
        var language by mutableStateOf(AppLanguage.ENGLISH)

        composeRule.setContent {
            ResponsiveCalculatorHarness(
                viewModel = viewModel,
                language = language,
                width = 393.dp,
                height = 851.dp
            )
        }

        // Top Bar New Bill button and UNIT -> QUANTITY -> RATE single horizontal row order
        composeRule.onNodeWithTag("new_bill_button").assertIsDisplayed()
        val unitBounds = composeRule.onNodeWithTag("unit_selector").getUnclippedBoundsInRoot()
        val qtyBounds = composeRule.onNodeWithTag("field_quantity").getUnclippedBoundsInRoot()
        val rateBounds = composeRule.onNodeWithTag("field_rate").getUnclippedBoundsInRoot()
        assertTrue(unitBounds.left < qtyBounds.left)
        assertTrue(qtyBounds.left < rateBounds.left)
        assertTrue(rateBounds.right <= 393.dp)

        // Step 1: 2.5 -> ENTER advances to Rate without adding item
        composeRule.onNodeWithText("Jhotpot Hisab").assertIsDisplayed()
        composeRule.onNodeWithText("kg").assertIsDisplayed()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_dot").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()

        // Step 2: 60 -> Add to List button adds item ৳150
        composeRule.onNodeWithTag("key_6").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        val list = composeRule.onNodeWithTag("bill_items_list")
        list.performScrollToNode(hasTestTag("add_to_list_button"))
        composeRule.onNodeWithTag("current_item_price", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("add_to_list_button").performClick()

        list.performScrollToNode(hasText("Item #1"))
        composeRule.onNodeWithText("Item #1").assertIsDisplayed()
        composeRule.onNodeWithText("2.5 kg × ৳60").assertIsDisplayed()

        // Tap Paid box inside Summary Card and calculate change
        list.performScrollToNode(hasTestTag("summary_paid_box"))
        composeRule.onNodeWithTag("summary_paid_box").performClick()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("change_amount_text", useUnmergedTree = true).assertIsDisplayed()

        // Immediate Bangla localization & pcs decimal lock
        composeRule.runOnIdle { language = AppLanguage.BANGLA }
        composeRule.onNodeWithText("ঝটপট হিসাব").assertIsDisplayed()
        composeRule.onNodeWithText("কেজি").assertIsDisplayed()
        composeRule.onNodeWithTag("unit_selector").performClick()
        composeRule.onNodeWithText("গ্রাম").assertIsDisplayed()
        composeRule.onNodeWithText("লিটার").assertIsDisplayed()
        composeRule.onNodeWithText("পিস").assertIsDisplayed()
        composeRule.onNodeWithText("ml").assertDoesNotExist()
        composeRule.onNodeWithText("পিস").performClick()
        composeRule.onNodeWithTag("key_dot").assertIsNotEnabled()
    }

    @Test
    fun namedItemCanBeEditedWithTextKeyboardAndSoldOnCredit() {
        val storage = InMemoryBillStorage()
        val viewModel = CalculatorViewModel(storage)
        composeRule.setContent {
            ResponsiveCalculatorHarness(viewModel, AppLanguage.ENGLISH, 393.dp, 851.dp)
        }
        for (key in listOf("1", "enter", "5", "enter")) {
            composeRule.onNodeWithTag("key_$key").performClick()
        }
        val items = composeRule.onNodeWithTag("bill_items_list")
        items.performScrollToNode(hasTestTag("item_menu_0"))
        composeRule.onNodeWithTag("item_menu_0").performClick()
        composeRule.onNodeWithTag("edit_item_0").performClick()
        items.performScrollToNode(hasTestTag("edit_product_name"))
        composeRule.onNodeWithTag("edit_product_name").performClick()
        composeRule.onNodeWithTag("product_name_input").performTextInput("ডিম")
        composeRule.onNodeWithTag("product_name_input").performImeAction()
        items.performScrollToNode(hasTestTag("add_to_list_button"))
        composeRule.onNodeWithTag("add_to_list_button").performClick()
        items.performScrollToNode(hasTestTag("summary_paid_box"))
        composeRule.onNodeWithTag("summary_paid_box").performClick()
        repeat(2) { composeRule.onNodeWithTag("key_0").performClick() }
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("রিমা")
        composeRule.onNode(hasText("Save on credit") and hasAnyAncestor(isDialog())).performClick()
        composeRule.runOnIdle {
            val bill = runBlocking { storage.observeCompletedBills().first() }.single()
            assertEquals(PaymentStatus.ON_CREDIT, bill.status)
            assertEquals("রিমা", bill.customerName)
            assertEquals("ডিম", bill.items.single().productName)
            assertEquals(0, bill.paidAmount.signum())
        }
    }

    @Test
    fun twentyPlusItemsScrollMiddleContent_keepsNavbarAndKeyboardFixed() {
        val viewModel = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            ResponsiveCalculatorHarness(
                viewModel = viewModel,
                language = AppLanguage.ENGLISH,
                width = 393.dp,
                height = 851.dp
            )
        }

        repeat(22) {
            composeRule.onNodeWithTag("key_1").performClick()
            composeRule.onNodeWithTag("key_enter").performClick()
            composeRule.onNodeWithTag("key_5").performClick()
            composeRule.onNodeWithTag("key_0").performClick()
            composeRule.onNodeWithTag("key_enter").performClick()
        }

        val navBefore = composeRule.onNodeWithTag("fixed_top_navbar").getUnclippedBoundsInRoot()
        val kbBefore = composeRule.onNodeWithTag("fixed_bottom_keyboard").getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag("bill_items_list").performScrollToIndex(25)
        composeRule.onNodeWithText("Item #22").assertIsDisplayed()

        val navAfter = composeRule.onNodeWithTag("fixed_top_navbar").getUnclippedBoundsInRoot()
        val kbAfter = composeRule.onNodeWithTag("fixed_bottom_keyboard").getUnclippedBoundsInRoot()

        assertEquals(navBefore.top, navAfter.top)
        assertEquals(navBefore.bottom, navAfter.bottom)
        assertEquals(kbBefore.top, kbAfter.top)
        assertEquals(kbBefore.bottom, kbAfter.bottom)
    }

    @Test
    fun compactPhone320dp_wrapsInputRowCleanlyWithoutOverflowOrHiddenKeypad() {
        val viewModel = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            ResponsiveCalculatorHarness(
                viewModel = viewModel,
                language = AppLanguage.ENGLISH,
                width = 320.dp,
                height = 568.dp
            )
        }

        val unitBounds = composeRule.onNodeWithTag("unit_selector").getUnclippedBoundsInRoot()
        val qtyBounds = composeRule.onNodeWithTag("field_quantity").getUnclippedBoundsInRoot()
        val rateBounds = composeRule.onNodeWithTag("field_rate").getUnclippedBoundsInRoot()
        val enterBounds = composeRule.onNodeWithTag("key_enter").getUnclippedBoundsInRoot()

        assertTrue(unitBounds.left < qtyBounds.left)
        assertTrue(rateBounds.top >= qtyBounds.bottom)
        assertTrue(qtyBounds.right <= 320.dp)
        assertTrue(rateBounds.right <= 320.dp)
        assertTrue(enterBounds.bottom <= 568.dp)

        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("total_bill_text").assertIsDisplayed()

        composeRule.onNodeWithTag("summary_paid_box").performClick()
        composeRule.onNodeWithTag("paid_amount_text", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun tablet840dp_usesTwoPaneLayoutAndBoundsKeypadWidth() {
        val viewModel = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            ResponsiveCalculatorHarness(
                viewModel = viewModel,
                language = AppLanguage.ENGLISH,
                width = 840.dp,
                height = 800.dp
            )
        }

        val itemsPane = composeRule.onNodeWithTag("bill_items_pane").getUnclippedBoundsInRoot()
        val controlsPane = composeRule.onNodeWithTag("controls_pane").getUnclippedBoundsInRoot()
        val enterBounds = composeRule.onNodeWithTag("key_enter").getUnclippedBoundsInRoot()

        assertTrue(itemsPane.right <= controlsPane.left)
        assertTrue((controlsPane.right - controlsPane.left) <= 460.dp)
        assertTrue(enterBounds.bottom <= 800.dp)

        composeRule.onNodeWithTag("key_3").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("key_4").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithText("Item #1").assertIsDisplayed()
    }

    @Test
    fun landscapeAndLargeFontScaling_keepsInputsTotalBillAndKeypadAccessible() {
        val viewModel = CalculatorViewModel(storage = InMemoryBillStorage())

        composeRule.setContent {
            ResponsiveCalculatorHarness(
                viewModel = viewModel,
                language = AppLanguage.ENGLISH,
                width = 640.dp,
                height = 360.dp,
                fontScale = 1.4f
            )
        }

        composeRule.onNodeWithTag("total_bill_text").assertIsDisplayed()
        composeRule.onNodeWithTag("unit_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("key_enter").assertIsDisplayed()

        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_enter").performClick()
        composeRule.onNodeWithText("Item #1").assertIsDisplayed()
    }
}
