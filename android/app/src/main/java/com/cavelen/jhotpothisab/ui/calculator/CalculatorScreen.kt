package com.cavelen.jhotpothisab.ui.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError
import com.cavelen.jhotpothisab.ui.adaptive.AdaptiveUiSpec
import com.cavelen.jhotpothisab.ui.adaptive.HeightBucket
import com.cavelen.jhotpothisab.ui.adaptive.WidthBucket
import com.cavelen.jhotpothisab.ui.adaptive.computeAdaptiveUiSpec
import com.cavelen.jhotpothisab.ui.adaptive.rememberFoldablePosture
import com.cavelen.jhotpothisab.ui.components.ProductBadge
import com.cavelen.jhotpothisab.ui.components.BillingDisplayCard
import com.cavelen.jhotpothisab.ui.components.ConfirmActionDialog
import com.cavelen.jhotpothisab.ui.components.CustomCalculatorKeyboard
import com.cavelen.jhotpothisab.ui.components.JhotpotTopAppBar
import com.cavelen.jhotpothisab.ui.components.UnitSelector
import com.cavelen.jhotpothisab.ui.components.labelRes
import com.cavelen.jhotpothisab.ui.components.toMessageRes
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import com.cavelen.jhotpothisab.viewmodel.CalculatorUiState
import java.math.BigDecimal

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onSelectActiveInput: (ActiveInput) -> Unit,
    onChangeUnit: (UnitType) -> Unit,
    onKeypadAction: (KeypadAction) -> Unit,
    onQuickCash: (String) -> Unit,
    onEnterPressed: () -> Unit,
    onAddButtonPressed: () -> Unit,
    onCompleteSaleOrFocusPayment: () -> Unit,
    onEditItem: (BillItem) -> Unit,
    onProductNameChange: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAllItems: () -> Unit,
    onResetBill: () -> Unit,
    onConsumeSaleSaved: () -> Unit,
    onSaveCredit: (String) -> Unit,
    onDismissCredit: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLedger: () -> Unit = {}
) {
    var showNewBillConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val saleSavedMsg = stringResource(R.string.sale_saved_msg)
    val foldablePosture by rememberFoldablePosture()
    val density = LocalDensity.current
    val context = LocalContext.current
    val currency = LocalBillCurrency.current
    // What the customer owed before the credit sale being saved, for the confirmation message.
    var creditPreviousDue by remember { mutableStateOf(BigDecimal.ZERO) }

    LaunchedEffect(uiState.saleSavedEvent) {
        if (uiState.saleSavedEvent) {
            val creditCustomer = uiState.savedCreditCustomer
            val message = if (creditCustomer != null) {
                val totalDue = creditPreviousDue.add(uiState.savedCreditDue ?: BigDecimal.ZERO)
                context.getString(R.string.credit_saved_msg, creditCustomer, HisabCalculator.formatCurrency(totalDue, currency))
            } else {
                saleSavedMsg
            }
            snackbarHostState.showSnackbar(message)
            onConsumeSaleSaved()
        }
    }

    val requestNewBill: () -> Unit = {
        val hasDraft = uiState.items.isNotEmpty() ||
            uiState.quantityInput.isNotEmpty() ||
            uiState.rateInput.isNotEmpty() ||
            uiState.paidInput.isNotEmpty()
        if (hasDraft) {
            showNewBillConfirm = true
        } else {
            onResetBill()
        }
    }

    val requestClearAll: () -> Unit = {
        if (uiState.items.isNotEmpty()) {
            showClearAllConfirm = true
        }
    }

    val colors = JhotpotTheme.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appBackground)
    ) {
        val spec = remember(maxWidth, maxHeight, density.fontScale, foldablePosture) {
            computeAdaptiveUiSpec(
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                fontScale = density.fontScale,
                foldablePosture = foldablePosture
            )
        }

        if (spec.useTwoPane) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.appBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TwoPaneCalculatorLayout(
                        uiState = uiState,
                        spec = spec,
                        onSelectActiveInput = onSelectActiveInput,
                        onChangeUnit = onChangeUnit,
                        onKeypadAction = onKeypadAction,
                        onQuickCash = onQuickCash,
                        onEnterPressed = onEnterPressed,
                        onAddButtonPressed = onAddButtonPressed,
                        onCompleteSaleOrFocusPayment = onCompleteSaleOrFocusPayment,
                        onEditItem = onEditItem,
                        onProductNameChange = onProductNameChange,
                        onCancelEdit = onCancelEdit,
                        onDeleteItem = onDeleteItem,
                        onRequestClearAll = requestClearAll,
                        onRequestNewBill = requestNewBill,
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                        onOpenLedger = onOpenLedger
                    )
                }
            }
        } else {
            SinglePaneCalculatorLayout(
                uiState = uiState,
                spec = spec,
                snackbarHostState = snackbarHostState,
                onSelectActiveInput = onSelectActiveInput,
                onChangeUnit = onChangeUnit,
                onKeypadAction = onKeypadAction,
                onQuickCash = onQuickCash,
                onEnterPressed = onEnterPressed,
                onAddButtonPressed = onAddButtonPressed,
                onCompleteSaleOrFocusPayment = onCompleteSaleOrFocusPayment,
                onEditItem = onEditItem,
                onProductNameChange = onProductNameChange,
                onCancelEdit = onCancelEdit,
                onDeleteItem = onDeleteItem,
                onRequestClearAll = requestClearAll,
                onRequestNewBill = requestNewBill,
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
                onOpenLedger = onOpenLedger
            )
        }
    }

    if (uiState.awaitingCreditName) {
        CreditSaleDialog(
            evaluation = uiState.paymentEvaluation,
            currency = currency,
            saving = uiState.isSavingSale,
            saveFailed = uiState.databaseError,
            onSave = { name, previousDue ->
                creditPreviousDue = previousDue
                onSaveCredit(name)
            },
            onDismiss = onDismissCredit
        )
    }

    if (showNewBillConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_new_bill_title),
            body = stringResource(R.string.confirm_new_bill_body),
            onConfirm = {
                showNewBillConfirm = false
                onResetBill()
            },
            onDismiss = { showNewBillConfirm = false }
        )
    }

    if (showClearAllConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_clear_all_title),
            body = stringResource(R.string.confirm_clear_all_body),
            onConfirm = {
                showClearAllConfirm = false
                onClearAllItems()
            },
            onDismiss = { showClearAllConfirm = false }
        )
    }
}

@Composable
private fun SinglePaneCalculatorLayout(
    uiState: CalculatorUiState,
    spec: AdaptiveUiSpec,
    snackbarHostState: SnackbarHostState,
    onSelectActiveInput: (ActiveInput) -> Unit,
    onChangeUnit: (UnitType) -> Unit,
    onKeypadAction: (KeypadAction) -> Unit,
    onQuickCash: (String) -> Unit,
    onEnterPressed: () -> Unit,
    onAddButtonPressed: () -> Unit,
    onCompleteSaleOrFocusPayment: () -> Unit,
    onEditItem: (BillItem) -> Unit,
    onProductNameChange: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    onRequestNewBill: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLedger: () -> Unit
) {
    val isUltraCompact = spec.heightBucket == HeightBucket.ULTRA_COMPACT
    val isNarrow = spec.widthBucket == WidthBucket.COMPACT_NARROW
    val colors = JhotpotTheme.colors
    val cardSurfaceColor = colors.cardSurface
    val cardBorderColor = colors.cardBorder

    val itemListState = rememberLazyListState()
    LaunchedEffect(uiState.editingItemId) {
        // The edit controls follow the billing summary at the top of this list.
        if (uiState.editingItemId != null) itemListState.scrollToItem(1)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.appBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Surface(
                color = colors.appBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fixed_top_navbar")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                        .padding(
                            start = spec.outerHorizontalPadding,
                            end = spec.outerHorizontalPadding,
                            top = spec.outerVerticalPadding,
                            bottom = spec.sectionSpacing / 2
                        )
                ) {
                    JhotpotTopAppBar(
                        isNarrowWidth = isNarrow,
                        compact = spec.compactHeader,
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                        onRequestNewBill = onRequestNewBill,
                        onOpenLedger = onOpenLedger
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = colors.appBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fixed_bottom_keyboard")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = colors.dividerColor
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                )
                            )
                            .padding(
                                start = spec.outerHorizontalPadding,
                                end = spec.outerHorizontalPadding,
                                top = spec.sectionSpacing,
                                bottom = spec.outerVerticalPadding
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CustomCalculatorKeyboard(
                            activeInput = uiState.activeInput,
                            allowDecimal = uiState.allowDecimal,
                            isEditing = uiState.editingItemId != null,
                            hasItems = uiState.items.isNotEmpty(),
                            isDraftBlank = uiState.quantityInput.isEmpty() && uiState.rateInput.isEmpty(),
                            canCompleteSale = uiState.canCompleteSale,
                            isCreditPayment = uiState.isCreditPayment,
                            keyMinHeight = spec.keypadKeyMinHeight,
                            spacing = spec.keypadSpacing,
                            onKeypadAction = onKeypadAction,
                            onEnterPressed = onEnterPressed,
                            onCompleteSaleOrFocusPayment = onCompleteSaleOrFocusPayment
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = itemListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = spec.outerHorizontalPadding)
                .testTag("bill_items_list"),
            contentPadding = PaddingValues(
                top = spec.sectionSpacing / 2,
                bottom = spec.sectionSpacing
            )
        ) {
            item(key = "billing_summary") {
                BillingDisplayCard(
                    totalBill = uiState.totalBill,
                    paidInput = uiState.paidInput,
                    paymentEvaluation = uiState.paymentEvaluation,
                    hasItems = uiState.items.isNotEmpty(),
                    isPaidActive = uiState.activeInput == ActiveInput.PAYMENT,
                    compact = spec.compactHeader,
                    ultraCompact = isUltraCompact,
                    isNarrowWidth = isNarrow,
                    totalBillFontSize = spec.totalBillFontSize,
                    onSelectPaidInput = { onSelectActiveInput(ActiveInput.PAYMENT) },
                    onQuickCash = onQuickCash
                )
                Spacer(modifier = Modifier.height(spec.sectionSpacing))
            }

            uiState.editingItemId?.let { id ->
                item(key = "product_name_$id") {
                    ProductNameField(uiState.editingProductName, onProductNameChange)
                    Spacer(modifier = Modifier.height(spec.sectionSpacing))
                }
            }
            item(key = "unit_qty_rate_inputs") {
                UnitQuantityRateRow(
                    unit = uiState.unit,
                    quantity = uiState.quantityInput,
                    rate = uiState.rateInput,
                    activeInput = uiState.activeInput,
                    wrapInputRow = spec.wrapInputRow,
                    isNarrow = isNarrow,
                    minFieldHeight = spec.inputFieldMinHeight,
                    onChangeUnit = onChangeUnit,
                    onSelectActiveInput = onSelectActiveInput
                )
                Spacer(modifier = Modifier.height(spec.sectionSpacing))
            }

            item(key = "add_item_button") {
                AddToListButtonRow(
                    currentItemPreview = uiState.currentItemPreview,
                    isEditing = uiState.editingItemId != null,
                    compact = spec.compactHeader || isUltraCompact,
                    onAddClick = onAddButtonPressed,
                    onCancelEdit = onCancelEdit
                )
                Spacer(modifier = Modifier.height(spec.sectionSpacing))
            }

            if (uiState.validationError != null || uiState.databaseError) {
                item(key = "validation_error_banner") {
                    ValidationErrorBanner(
                        validationError = uiState.validationError,
                        databaseError = uiState.databaseError
                    )
                    Spacer(modifier = Modifier.height(spec.sectionSpacing))
                }
            }

            billItemListLazyItems(
                items = uiState.items,
                editingItemId = uiState.editingItemId,
                compact = spec.compactHeader || isUltraCompact,
                cardBackground = cardSurfaceColor,
                cardBorderColor = cardBorderColor,
                onEditItem = onEditItem,
                onDeleteItem = onDeleteItem,
                onRequestClearAll = onRequestClearAll
            )
        }
    }
}

@Composable
private fun TwoPaneCalculatorLayout(
    uiState: CalculatorUiState,
    spec: AdaptiveUiSpec,
    onSelectActiveInput: (ActiveInput) -> Unit,
    onChangeUnit: (UnitType) -> Unit,
    onKeypadAction: (KeypadAction) -> Unit,
    onQuickCash: (String) -> Unit,
    onEnterPressed: () -> Unit,
    onAddButtonPressed: () -> Unit,
    onCompleteSaleOrFocusPayment: () -> Unit,
    onEditItem: (BillItem) -> Unit,
    onProductNameChange: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onDeleteItem: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    onRequestNewBill: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLedger: () -> Unit
) {
    val hinge = spec.foldablePosture
    val paneGap = if (hinge.hasVerticalHinge) hinge.hingeGapDp else 16.dp
    val colors = JhotpotTheme.colors
    val cardSurfaceColor = colors.cardSurface
    val cardBorderColor = colors.cardBorder

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = spec.outerHorizontalPadding,
                vertical = spec.outerVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 1120.dp)
                .fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(paneGap)
        ) {
            // Left Pane: Fixed Top Bar + Scrollable Summary Card & Item List
            val leftPaneModifier = if (hinge.hasVerticalHinge && hinge.hingeBoundsLeftDp > 220.dp) {
                Modifier
                    .width((hinge.hingeBoundsLeftDp - spec.outerHorizontalPadding).coerceAtLeast(220.dp))
                    .fillMaxHeight()
            } else {
                Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
            }
            Column(
                modifier = leftPaneModifier.testTag("bill_items_pane"),
                verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing)
            ) {
                JhotpotTopAppBar(
                    isNarrowWidth = false,
                    compact = spec.heightBucket != HeightBucket.STANDARD,
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                    onRequestNewBill = onRequestNewBill,
                    onOpenLedger = onOpenLedger,
                    modifier = Modifier.testTag("fixed_top_navbar")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("bill_items_list"),
                    contentPadding = PaddingValues(bottom = spec.sectionSpacing)
                ) {
                    item(key = "billing_summary") {
                        BillingDisplayCard(
                            totalBill = uiState.totalBill,
                            paidInput = uiState.paidInput,
                            paymentEvaluation = uiState.paymentEvaluation,
                            hasItems = uiState.items.isNotEmpty(),
                            isPaidActive = uiState.activeInput == ActiveInput.PAYMENT,
                            compact = spec.heightBucket != HeightBucket.STANDARD,
                            ultraCompact = spec.heightBucket == HeightBucket.ULTRA_COMPACT,
                            isNarrowWidth = false,
                            totalBillFontSize = spec.totalBillFontSize,
                            onSelectPaidInput = { onSelectActiveInput(ActiveInput.PAYMENT) },
                            onQuickCash = onQuickCash
                        )
                        Spacer(modifier = Modifier.height(spec.sectionSpacing))
                    }

                    billItemListLazyItems(
                        items = uiState.items,
                        editingItemId = uiState.editingItemId,
                        compact = spec.heightBucket != HeightBucket.STANDARD,
                        cardBackground = cardSurfaceColor,
                        cardBorderColor = cardBorderColor,
                        onEditItem = onEditItem,
                        onDeleteItem = onDeleteItem,
                        onRequestClearAll = onRequestClearAll
                    )
                }
            }

            // Right Pane: Scrollable Inputs + Add Button, Fixed Custom Calculator Keyboard at Bottom
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .widthIn(max = 460.dp)
                    .fillMaxHeight()
                    .testTag("controls_pane"),
                shape = JhotpotShapes.StandardCard,
                color = colors.cardSurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (spec.heightBucket == HeightBucket.ULTRA_COMPACT) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = true)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing)
                    ) {
                        if (uiState.editingItemId != null) {
                            ProductNameField(uiState.editingProductName, onProductNameChange)
                        }
                        UnitQuantityRateRow(
                            unit = uiState.unit,
                            quantity = uiState.quantityInput,
                            rate = uiState.rateInput,
                            activeInput = uiState.activeInput,
                            wrapInputRow = spec.wrapInputRow,
                            isNarrow = false,
                            minFieldHeight = spec.inputFieldMinHeight,
                            onChangeUnit = onChangeUnit,
                            onSelectActiveInput = onSelectActiveInput
                        )

                        AddToListButtonRow(
                            currentItemPreview = uiState.currentItemPreview,
                            isEditing = uiState.editingItemId != null,
                            compact = spec.heightBucket == HeightBucket.ULTRA_COMPACT,
                            onAddClick = onAddButtonPressed,
                            onCancelEdit = onCancelEdit
                        )

                        ValidationErrorBanner(
                            validationError = uiState.validationError,
                            databaseError = uiState.databaseError
                        )
                    }

                    CustomCalculatorKeyboard(
                        activeInput = uiState.activeInput,
                        allowDecimal = uiState.allowDecimal,
                        isEditing = uiState.editingItemId != null,
                        hasItems = uiState.items.isNotEmpty(),
                        isDraftBlank = uiState.quantityInput.isEmpty() && uiState.rateInput.isEmpty(),
                        canCompleteSale = uiState.canCompleteSale,
                        isCreditPayment = uiState.isCreditPayment,
                        keyMinHeight = spec.keypadKeyMinHeight,
                        spacing = spec.keypadSpacing,
                        onKeypadAction = onKeypadAction,
                        onEnterPressed = onEnterPressed,
                        onCompleteSaleOrFocusPayment = onCompleteSaleOrFocusPayment,
                        compactLandscape = spec.heightBucket == HeightBucket.ULTRA_COMPACT,
                        modifier = Modifier.testTag("fixed_bottom_keyboard")
                    )
                }
            }
        }
    }
}

@Composable
private fun AddToListButtonRow(
    currentItemPreview: BigDecimal?,
    isEditing: Boolean,
    compact: Boolean,
    onAddClick: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val colors = JhotpotTheme.colors
    val buttonHeight = if (compact) 40.dp else JhotpotDimens.MinTouchTarget
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onAddClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = buttonHeight)
                .testTag("add_to_list_button"),
            shape = JhotpotShapes.Button,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryButton,
                contentColor = colors.onPrimaryButton
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = JhotpotDimens.SpaceSm)
        ) {
            Icon(
                imageVector = Icons.Rounded.AddCircleOutline,
                contentDescription = null,
                modifier = Modifier.size(JhotpotDimens.IconMedium)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(if (isEditing) R.string.update_item else R.string.add_to_list),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (currentItemPreview != null) {
                Spacer(modifier = Modifier.width(JhotpotDimens.SpaceSm))
                Box(
                    modifier = Modifier
                        .clip(JhotpotShapes.Pill)
                        .background(colors.onPrimaryButton.copy(alpha = 0.2f))
                        .padding(horizontal = JhotpotDimens.SpaceSm, vertical = 2.dp)
                ) {
                    Text(
                        text = HisabCalculator.formatCurrency(currentItemPreview, LocalBillCurrency.current),
                        color = colors.onPrimaryButton,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.testTag("current_item_price")
                    )
                }
            }
        }

        if (isEditing) {
            OutlinedButton(
                onClick = onCancelEdit,
                modifier = Modifier
                    .heightIn(min = buttonHeight)
                    .testTag("cancel_edit_button"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                contentPadding = PaddingValues(horizontal = JhotpotDimens.SpaceMd, vertical = JhotpotDimens.SpaceSm)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cancel_edit),
                    tint = colors.secondaryText,
                    modifier = Modifier.size(JhotpotDimens.IconSmall)
                )
            }
        }
    }
}

@Composable
private fun ValidationErrorBanner(
    validationError: ValidationError?,
    databaseError: Boolean
) {
    if (validationError == null && !databaseError) return
    val colors = JhotpotTheme.colors
    val errorText = if (databaseError) {
        stringResource(R.string.err_database)
    } else if (validationError == ValidationError.EMPTY_RATE) {
        stringResource(R.string.err_empty_rate, LocalBillCurrency.current.symbol)
    } else {
        stringResource(validationError!!.toMessageRes())
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("validation_error_banner"),
        shape = JhotpotShapes.Input,
        color = colors.errorColor.copy(alpha = 0.12f),
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.errorColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = JhotpotDimens.SpaceMd, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = colors.errorColor,
                modifier = Modifier.size(JhotpotDimens.IconSmall)
            )
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.errorColor
            )
        }
    }
}

@Composable
private fun UnitQuantityRateRow(
    unit: UnitType,
    quantity: String,
    rate: String,
    activeInput: ActiveInput,
    wrapInputRow: Boolean,
    isNarrow: Boolean,
    minFieldHeight: Dp,
    onChangeUnit: (UnitType) -> Unit,
    onSelectActiveInput: (ActiveInput) -> Unit
) {
    if (wrapInputRow) {
        // Adaptive 2-row fallback on <360dp phones or large accessibility fonts, preserving UNIT -> QUANTITY -> RATE order
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unit_quantity_rate_row"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnitSelector(
                    selectedUnit = unit,
                    onSelectUnit = onChangeUnit,
                    minHeight = minFieldHeight,
                    modifier = Modifier.weight(0.9f)
                )
                InputSelectorBox(
                    label = stringResource(R.string.quantity_label),
                    value = quantity.ifEmpty { "0" },
                    isPlaceholder = quantity.isEmpty(),
                    isActive = activeInput == ActiveInput.QUANTITY,
                    hideEditIcon = isNarrow,
                    minHeight = minFieldHeight,
                    onClick = { onSelectActiveInput(ActiveInput.QUANTITY) },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("field_quantity")
                )
            }
            InputSelectorBox(
                label = stringResource(R.string.rate_label, LocalBillCurrency.current.symbol),
                value = rate.ifEmpty { "0" },
                isPlaceholder = rate.isEmpty(),
                isActive = activeInput == ActiveInput.RATE,
                hideEditIcon = false,
                minHeight = minFieldHeight,
                onClick = { onSelectActiveInput(ActiveInput.RATE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("field_rate")
            )
        }
    } else {
        // Single horizontal row: UNIT -> QUANTITY -> RATE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unit_quantity_rate_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitSelector(
                selectedUnit = unit,
                onSelectUnit = onChangeUnit,
                minHeight = minFieldHeight,
                modifier = Modifier.weight(0.95f)
            )

            InputSelectorBox(
                label = stringResource(R.string.quantity_label),
                value = quantity.ifEmpty { "0" },
                isPlaceholder = quantity.isEmpty(),
                isActive = activeInput == ActiveInput.QUANTITY,
                hideEditIcon = false,
                minHeight = minFieldHeight,
                onClick = { onSelectActiveInput(ActiveInput.QUANTITY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("field_quantity")
            )

            InputSelectorBox(
                label = stringResource(R.string.rate_label, LocalBillCurrency.current.symbol),
                value = rate.ifEmpty { "0" },
                isPlaceholder = rate.isEmpty(),
                isActive = activeInput == ActiveInput.RATE,
                hideEditIcon = false,
                minHeight = minFieldHeight,
                onClick = { onSelectActiveInput(ActiveInput.RATE) },
                modifier = Modifier
                    .weight(1.05f)
                    .testTag("field_rate")
            )
        }
    }
}

@Composable
private fun InputSelectorBox(
    label: String,
    value: String,
    isPlaceholder: Boolean,
    isActive: Boolean,
    hideEditIcon: Boolean,
    minHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JhotpotTheme.colors

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(JhotpotDimens.SpaceXs))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clickable(onClick = onClick),
            shape = JhotpotShapes.Input,
            color = if (isActive) colors.selectedSurface else colors.cardSurface,
            border = BorderStroke(
                width = if (isActive) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
                color = if (isActive) colors.primaryAccent else colors.cardBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .padding(horizontal = 10.dp, vertical = JhotpotDimens.SpaceSm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPlaceholder) colors.secondaryText else colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!hideEditIcon) {
                    Spacer(modifier = Modifier.width(JhotpotDimens.SpaceXs))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = if (isActive) colors.highlightText else colors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private fun LazyListScope.billItemListLazyItems(
    items: List<BillItem>,
    editingItemId: String?,
    compact: Boolean,
    cardBackground: Color,
    cardBorderColor: Color,
    onEditItem: (BillItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRequestClearAll: () -> Unit
) {
    item(key = "bill_items_header") {
        val colors = JhotpotTheme.colors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .billCardSegment(
                    isFirst = true,
                    isLast = false,
                    backgroundColor = cardBackground,
                    borderColor = cardBorderColor
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = JhotpotDimens.SpaceMd,
                        vertical = if (compact) 7.dp else 10.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = null,
                        tint = colors.highlightText,
                        modifier = Modifier.size(JhotpotDimens.IconMedium)
                    )
                    Text(
                        text = stringResource(R.string.item_list_title, items.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = if (compact) 13.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("bill_items_count")
                    )
                }

                if (items.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(JhotpotDimens.SpaceSm))
                            .clickable(onClick = onRequestClearAll)
                            .padding(horizontal = 6.dp, vertical = JhotpotDimens.SpaceXs)
                            .testTag("clear_all_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceXs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.errorColor,
                            modifier = Modifier.size(JhotpotDimens.IconSmall)
                        )
                        Text(
                            text = stringResource(R.string.clear_all),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.errorColor,
                            maxLines = 1
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.dividerColor)
        }
    }

    if (items.isEmpty()) {
        item(key = "bill_items_empty") {
            val colors = JhotpotTheme.colors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .billCardSegment(
                        isFirst = false,
                        isLast = true,
                        backgroundColor = cardBackground,
                        borderColor = cardBorderColor
                    )
                    .padding(horizontal = 14.dp, vertical = if (compact) 18.dp else 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!compact) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBasket,
                        contentDescription = null,
                        tint = colors.secondaryText.copy(alpha = 0.75f),
                        modifier = Modifier.size(JhotpotDimens.IconLarge)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = stringResource(R.string.empty_items_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = colors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        itemsIndexed(items, key = { _, item -> "bill_item_${item.id}" }) { index, item ->
            val colors = JhotpotTheme.colors
            val isLast = index == items.lastIndex
            val isBeingEdited = item.id == editingItemId
            val unitLabel = stringResource(item.unit.labelRes())
            var menuExpanded by remember(item.id) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .billCardSegment(
                        isFirst = false,
                        isLast = isLast,
                        backgroundColor = cardBackground,
                        borderColor = cardBorderColor
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isBeingEdited) colors.selectedSurface else Color.Transparent
                        )
                        .padding(
                            start = JhotpotDimens.SpaceMd,
                            end = JhotpotDimens.SpaceXs,
                            top = if (compact) 6.dp else JhotpotDimens.SpaceSm,
                            bottom = if (compact) 6.dp else JhotpotDimens.SpaceSm
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = JhotpotDimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 32.dp else JhotpotDimens.IconBadgeSmall)
                                .clip(JhotpotShapes.Input)
                                .background(
                                    if (isBeingEdited) colors.iconBadgeBg else colors.secondarySurface
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.productName.isNotBlank()) {
                                ProductBadge(item.productName)
                            } else Icon(
                                imageVector = unitIcon(item.unit),
                                contentDescription = null,
                                tint = if (isBeingEdited) colors.highlightText else colors.secondaryText,
                                modifier = Modifier.size(if (compact) JhotpotDimens.IconSmall else JhotpotDimens.IconMedium)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.productName.ifBlank { stringResource(R.string.item_row_title, index + 1) },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isBeingEdited) colors.highlightText else colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.quantityDisplay} $unitLabel × ${LocalBillCurrency.current.symbol}${item.rateDisplay}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = HisabCalculator.formatCurrency(item.total, LocalBillCurrency.current),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isBeingEdited) colors.highlightText else colors.primaryText,
                            maxLines = 1
                        )
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                                    .testTag("item_menu_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.more_options),
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(colors.cardSurface)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.edit),
                                            color = colors.primaryText
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = null,
                                            tint = colors.highlightText,
                                            modifier = Modifier.size(JhotpotDimens.IconSmall)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditItem(item)
                                    },
                                    modifier = Modifier.testTag("edit_item_$index")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.delete),
                                            color = colors.errorColor
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = colors.errorColor,
                                            modifier = Modifier.size(JhotpotDimens.IconSmall)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onDeleteItem(item.id)
                                    },
                                    modifier = Modifier.testTag("delete_item_$index")
                                )
                            }
                        }
                    }
                }
                if (!isLast) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = JhotpotDimens.SpaceMd),
                        color = colors.dividerColor
                    )
                }
            }
        }
    }
}

private fun Modifier.billCardSegment(
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp = JhotpotDimens.RadiusStandardCard,
    backgroundColor: Color,
    borderColor: Color
): Modifier {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) cornerRadius else 0.dp,
        topEnd = if (isFirst) cornerRadius else 0.dp,
        bottomStart = if (isLast) cornerRadius else 0.dp,
        bottomEnd = if (isLast) cornerRadius else 0.dp
    )
    return this
        .clip(shape)
        .background(backgroundColor)
        .drawBehind {
            val strokePx = 1.dp.toPx()
            val half = strokePx / 2f
            val r = cornerRadius.toPx()
            val w = size.width
            val h = size.height

            val topY = if (isFirst) r else 0f
            val bottomY = if (isLast) h - r else h
            if (bottomY > topY) {
                drawLine(borderColor, Offset(half, topY), Offset(half, bottomY), strokePx)
                drawLine(borderColor, Offset(w - half, topY), Offset(w - half, bottomY), strokePx)
            }
            if (isFirst) {
                drawArc(
                    color = borderColor,
                    startAngle = 180f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(half, half),
                    size = Size(2 * r - strokePx, 2 * r - strokePx),
                    style = Stroke(width = strokePx)
                )
                drawLine(borderColor, Offset(r, half), Offset(w - r, half), strokePx)
                drawArc(
                    color = borderColor,
                    startAngle = 270f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w - 2 * r + half, half),
                    size = Size(2 * r - strokePx, 2 * r - strokePx),
                    style = Stroke(width = strokePx)
                )
            }
            if (isLast) {
                drawArc(
                    color = borderColor,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(half, h - 2 * r + half),
                    size = Size(2 * r - strokePx, 2 * r - strokePx),
                    style = Stroke(width = strokePx)
                )
                drawLine(borderColor, Offset(r, h - half), Offset(w - r, h - half), strokePx)
                drawArc(
                    color = borderColor,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w - 2 * r + half, h - 2 * r + half),
                    size = Size(2 * r - strokePx, 2 * r - strokePx),
                    style = Stroke(width = strokePx)
                )
            }
        }
}

private fun unitIcon(unit: UnitType): ImageVector = when (unit) {
    UnitType.KG -> Icons.Rounded.Scale
    UnitType.G -> Icons.Rounded.Inventory2
    UnitType.L -> Icons.Rounded.LocalDrink
    UnitType.PCS -> Icons.Rounded.GridView
}
