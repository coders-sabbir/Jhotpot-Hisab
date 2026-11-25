package com.cavelen.jhotpothisab.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.ui.components.ConfirmActionDialog
import com.cavelen.jhotpothisab.ui.components.LocalShopProfile
import com.cavelen.jhotpothisab.ui.pdf.salesReportFileName
import com.cavelen.jhotpothisab.ui.pdf.writeSalesReportPdf
import com.cavelen.jhotpothisab.ui.share.PdfDownloadIconButton
import com.cavelen.jhotpothisab.ui.settings.rememberReducedMotion
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.LocalUseDarkTheme
import com.cavelen.jhotpothisab.viewmodel.HistoryUiState
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onSelectPeriod: (SalesReportPeriod) -> Unit,
    onNavigatePeriod: (Int) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSelectWeek: (LocalDate) -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectBill: (Long?) -> Unit,
    onDeleteBill: (Long) -> Unit,
    onUpdatePayment: suspend (CompletedBill, Boolean, String) -> Boolean,
    onConsumeDeletedEvent: () -> Unit,
    onBack: () -> Unit
) {
    val useDarkTheme = LocalUseDarkTheme.current
    val palette = remember(useDarkTheme) { salesHistoryPalette(useDarkTheme) }
    val reducedMotion = rememberReducedMotion()
    val locale = LocalConfiguration.current.locales[0] ?: java.util.Locale.getDefault()
    val density = LocalDensity.current

    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMsg = stringResource(R.string.bill_deleted_msg)
    LaunchedEffect(uiState.billDeletedEvent) {
        if (uiState.billDeletedEvent) {
            snackbarHostState.showSnackbar(deletedMsg)
            onConsumeDeletedEvent()
        }
    }

    val shop = LocalShopProfile.current
    var creditOnly by rememberSaveable { mutableStateOf(false) }
    val report = remember(uiState.report, creditOnly) {
        val period = uiState.report
        if (creditOnly) SalesReportCalculator.buildReport(
            period.bills.filter { it.status == PaymentStatus.ON_CREDIT },
            period.periodStart, period.periodEnd, period.currency
        ) else period
    }
    val totalSalesFormatted = remember(report, creditOnly, locale) {
        // The credit filter shows what is still owed, which is less than the bill total once part is paid.
        val amount = if (creditOnly) {
            report.bills.fold(BigDecimal.ZERO) { acc, bill -> acc.add(bill.dueAmount) }
        } else {
            report.totalSales
        }
        DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(amount, report.currency), locale)
    }
    val billsCountFormatted = stringResource(
        R.string.count_unit_suffix,
        DateRangeUtils.formatCount(report.totalBills, locale)
    )
    val itemsCountFormatted = stringResource(
        R.string.count_unit_suffix,
        DateRangeUtils.formatCount(report.totalItems, locale)
    )
    val todayLabel = stringResource(R.string.today_label)
    val fullPeriodLabel = remember(uiState.selectedPeriod, uiState.anchorDate, uiState.todayDate, todayLabel, locale) {
        DateRangeUtils.formatPeriodLabel(
            period = uiState.selectedPeriod,
            anchorDate = uiState.anchorDate,
            today = uiState.todayDate,
            todaySuffix = todayLabel,
            locale = locale
        )
    }

    val selectedRange = remember(uiState.selectedPeriod, uiState.anchorDate, uiState.zoneId) {
        DateRangeUtils.computeDateRange(uiState.selectedPeriod, uiState.anchorDate, uiState.zoneId)
    }
    val (prevDesc, nextDesc) = when (uiState.selectedPeriod) {
        SalesReportPeriod.DAILY -> stringResource(R.string.previous_day) to stringResource(R.string.next_day)
        SalesReportPeriod.WEEKLY -> stringResource(R.string.previous_week) to stringResource(R.string.next_week)
        SalesReportPeriod.MONTHLY -> stringResource(R.string.previous_month) to stringResource(R.string.next_month)
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SalesHistoryHeader(
                title = stringResource(R.string.history_title),
                subtitle = stringResource(R.string.history_subtitle),
                palette = palette,
                compact = false,
                onBack = onBack,
                onOpenCalendar = { showPicker = true },
                exportAction = {
                    val period = uiState.selectedPeriod
                    val zone = uiState.zoneId
                    PdfDownloadIconButton(
                        filename = salesReportFileName(period, creditOnly, report, zone),
                        // Only once the shown report matches the chosen period and currency.
                        enabled = report.currency == LocalBillCurrency.current &&
                            report.periodStart == selectedRange.startEpochMillis && report.periodEnd == selectedRange.endEpochMillis,
                        write = { context, output ->
                            writeSalesReportPdf(context, report, period, creditOnly, zone, shop, ZonedDateTime.now(zone), output)
                        }
                    )
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactPhone = maxWidth < 360.dp
            val stackSummaryTwoPlusOne = maxWidth < 350.dp || density.fontScale >= 1.3f
            val useSingleScrollFeed = maxHeight < 540.dp || density.fontScale >= 1.3f
            val horizontalPad = if (isCompactPhone) 12.dp else 16.dp
            val sectionGap = if (isCompactPhone) 10.dp else 12.dp

            if (useSingleScrollFeed) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .testTag("sales_history_list"),
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(sectionGap)
                ) {
                    item(key = "period_tabs") {
                        PeriodSegmentedTabs(
                            selectedPeriod = uiState.selectedPeriod,
                            palette = palette,
                            reducedMotion = reducedMotion,
                            compact = isCompactPhone,
                            onSelectPeriod = onSelectPeriod
                        )
                    }
                    item(key = "date_navigation") {
                        DateNavigationBar(
                            periodLabel = fullPeriodLabel,
                            previousDescription = prevDesc,
                            nextDescription = nextDesc,
                            palette = palette,
                            onPrevious = { onNavigatePeriod(-1) },
                            onNext = { onNavigatePeriod(1) },
                            onOpenPicker = { showPicker = true }
                        )
                    }
                    item(key = "summary_cards") {
                        SalesSummaryCardsSection(
                            creditOnly = creditOnly,
                            totalSalesFormatted = totalSalesFormatted,
                            totalBillsFormatted = billsCountFormatted,
                            totalItemsFormatted = itemsCountFormatted,
                            palette = palette,
                            stackTwoPlusOne = stackSummaryTwoPlusOne,
                            compact = isCompactPhone
                        )
                    }
                    item(key = "bill_list_header_row") {
                        BillListHeaderRow(
                            creditOnly = creditOnly,
                            onToggleCredit = { creditOnly = !creditOnly },
                            totalBills = report.totalBills,
                            locale = locale,
                            palette = palette
                        )
                    }
                    if (report.bills.isEmpty()) {
                        item(key = "empty_state") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = JhotpotShapes.StandardCard,
                                color = palette.cardBackground,
                                border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
                            ) {
                                EmptySalesHistoryState(
                                    creditOnly = creditOnly,
                                    palette = palette,
                                    modifier = Modifier.testTag("sales_empty_state")
                                )
                            }
                        }
                    } else {
                        items(report.bills, key = { it.id }) { bill ->
                            SalesHistoryItem(
                                bill = bill,
                                zoneId = uiState.zoneId,
                                locale = locale,
                                palette = palette,
                                compact = isCompactPhone,
                                onClick = { onSelectBill(bill.id) },
                                onDelete = { pendingDeleteId = bill.id }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .padding(horizontal = horizontalPad, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(sectionGap)
                ) {
                    PeriodSegmentedTabs(
                        selectedPeriod = uiState.selectedPeriod,
                        palette = palette,
                        reducedMotion = reducedMotion,
                        compact = isCompactPhone,
                        onSelectPeriod = onSelectPeriod
                    )

                    DateNavigationBar(
                        periodLabel = fullPeriodLabel,
                        previousDescription = prevDesc,
                        nextDescription = nextDesc,
                        palette = palette,
                        onPrevious = { onNavigatePeriod(-1) },
                        onNext = { onNavigatePeriod(1) },
                        onOpenPicker = { showPicker = true }
                    )

                    SalesSummaryCardsSection(
                        creditOnly = creditOnly,
                        totalSalesFormatted = totalSalesFormatted,
                        totalBillsFormatted = billsCountFormatted,
                        totalItemsFormatted = itemsCountFormatted,
                        palette = palette,
                        stackTwoPlusOne = stackSummaryTwoPlusOne,
                        compact = isCompactPhone
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(min = 160.dp),
                        shape = JhotpotShapes.StandardCard,
                        color = palette.cardBackground,
                        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (isCompactPhone) 10.dp else 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BillListHeaderRow(
                                creditOnly = creditOnly,
                                onToggleCredit = { creditOnly = !creditOnly },
                                totalBills = report.totalBills,
                                locale = locale,
                                palette = palette
                            )

                            if (report.bills.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptySalesHistoryState(
                                        creditOnly = creditOnly,
                                        palette = palette,
                                        modifier = Modifier.testTag("sales_empty_state")
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .testTag("sales_history_list"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(report.bills, key = { it.id }) { bill ->
                                        SalesHistoryItem(
                                            bill = bill,
                                            zoneId = uiState.zoneId,
                                            locale = locale,
                                            palette = palette,
                                            compact = isCompactPhone,
                                            onClick = { onSelectBill(bill.id) },
                                            onDelete = { pendingDeleteId = bill.id }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        when (uiState.selectedPeriod) {
            SalesReportPeriod.DAILY -> {
                DailyDatePickerDialog(
                    initialDate = uiState.anchorDate,
                    palette = palette,
                    onSelectDate = onSelectDate,
                    onDismiss = { showPicker = false }
                )
            }
            SalesReportPeriod.WEEKLY -> {
                WeeklyPickerDialog(
                    selectedAnchorDate = uiState.anchorDate,
                    todayDate = uiState.todayDate,
                    locale = locale,
                    palette = palette,
                    onSelectWeek = onSelectWeek,
                    onDismiss = { showPicker = false }
                )
            }
            SalesReportPeriod.MONTHLY -> {
                MonthlyPickerDialog(
                    selectedAnchorDate = uiState.anchorDate,
                    todayDate = uiState.todayDate,
                    locale = locale,
                    palette = palette,
                    onSelectMonth = onSelectMonth,
                    onDismiss = { showPicker = false }
                )
            }
        }
    }

    uiState.selectedBill?.let { bill ->
        val screenContext = LocalContext.current
        val configuration = LocalConfiguration.current
        ModalBottomSheet(
            onDismissRequest = { onSelectBill(null) },
            // Open fully so the bill, its actions and totals are visible without dragging.
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.cardBackground
        ) {
            CompositionLocalProvider(LocalContext provides screenContext, LocalConfiguration provides configuration) {
                BillDetailSheet(
                    bill = bill,
                    zoneId = uiState.zoneId,
                    locale = locale,
                    palette = palette,
                    onUpdatePayment = onUpdatePayment,
                    onDelete = {
                        onSelectBill(null)
                        pendingDeleteId = bill.id
                    }
                )
            }
        }
    }

    pendingDeleteId?.let { idToDelete ->
        val billToDelete = report.bills.firstOrNull { it.id == idToDelete }
        val amountText = billToDelete?.let {
            DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(it.totalAmount, it.currency), locale)
        } ?: ""
        val idText = stringResource(
            R.string.bill_id_label,
            DateRangeUtils.formatCount(idToDelete, locale)
        )
        val bodyText = if (amountText.isNotEmpty()) {
            "${stringResource(R.string.confirm_delete_bill_body)}\n${stringResource(R.string.confirm_delete_bill_amount, amountText, idText)}"
        } else {
            stringResource(R.string.confirm_delete_bill_body)
        }
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_bill_title),
            body = bodyText,
            onConfirm = {
                pendingDeleteId = null
                onDeleteBill(idToDelete)
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun BillListHeaderRow(
    creditOnly: Boolean,
    onToggleCredit: () -> Unit,
    totalBills: Int,
    locale: java.util.Locale,
    palette: SalesHistoryPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
            contentDescription = null,
            tint = palette.highlightGreen,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(
                R.string.bill_list_header,
                DateRangeUtils.formatCount(totalBills, locale)
            ),
            color = palette.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).testTag("bill_list_header")
        )
        FilterChip(
            selected = creditOnly,
            onClick = onToggleCredit,
            label = { Text(stringResource(R.string.credit_sales)) }
        )
    }
}
