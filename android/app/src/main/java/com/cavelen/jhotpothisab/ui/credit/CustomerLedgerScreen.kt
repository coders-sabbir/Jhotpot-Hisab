package com.cavelen.jhotpothisab.ui.credit

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.credit.CustomerSummary
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.domain.share.BillSummaryText
import com.cavelen.jhotpothisab.ui.components.LocalShopProfile
import com.cavelen.jhotpothisab.ui.pdf.dueStatementFileName
import com.cavelen.jhotpothisab.ui.pdf.writeDueStatementPdf
import com.cavelen.jhotpothisab.ui.share.BillDocumentActions
import com.cavelen.jhotpothisab.ui.share.summaryLabels
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.BreakIterator
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.ZoneId
import java.util.Locale

/** "বাকির খাতা": every credit customer, what they owe, and taking their payments. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerLedgerScreen(
    customers: List<CustomerSummary>?,
    onReceivePayment: suspend (CustomerSummary, BigDecimal) -> Boolean,
    onBack: () -> Unit
) {
    val colors = JhotpotTheme.colors
    val currency = LocalBillCurrency.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val zone = remember { ZoneId.systemDefault() }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val all = customers.orEmpty()
    val shown = remember(all, query) {
        if (query.isBlank()) all else CustomerLedger.suggestions(query, all, limit = Int.MAX_VALUE)
    }
    val totalDue = remember(all) { all.fold(BigDecimal.ZERO) { acc, c -> acc.add(c.totalDue) } }
    val owingCount = remember(all) { all.count { it.hasDue } }
    fun money(value: BigDecimal) = DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(value, currency), locale)

    Scaffold(
        containerColor = colors.appBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { LedgerHeader(onBack = onBack) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("ledger_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (customers == null) return@LazyColumn
                item(key = "due_summary") {
                    DueSummaryCard(
                        totalDue = money(totalDue),
                        owing = stringResource(R.string.customers_owing, DateRangeUtils.formatCount(owingCount, locale)),
                        hasDue = totalDue.signum() > 0
                    )
                }
                if (all.isEmpty()) {
                    item(key = "empty") {
                        LedgerEmptyState(
                            title = stringResource(R.string.ledger_empty),
                            body = stringResource(R.string.ledger_empty_sub)
                        )
                    }
                    return@LazyColumn
                }
                item(key = "search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search_customer)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = JhotpotShapes.Input,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_search")
                    )
                }
                if (shown.isEmpty()) {
                    item(key = "no_match") {
                        Text(
                            text = stringResource(R.string.search_no_match),
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                }
                items(shown, key = { it.key }) { customer ->
                    CustomerRow(
                        customer = customer,
                        dueText = money(customer.totalDue),
                        subtitle = customerSubtitle(customer, zone, locale),
                        onClick = { selectedKey = customer.key }
                    )
                }
            }
        }
    }

    // Looked up by key so the sheet follows live dues after a payment.
    val selected = all.firstOrNull { it.key == selectedKey }
    if (selected != null) {
        val screenContext = LocalContext.current
        val configuration = LocalConfiguration.current
        ModalBottomSheet(
            onDismissRequest = { selectedKey = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.cardSurface
        ) {
            CompositionLocalProvider(LocalContext provides screenContext, LocalConfiguration provides configuration) {
                CustomerDetailSheet(
                    customer = selected,
                    currency = currency,
                    zone = zone,
                    locale = locale,
                    onReceivePayment = onReceivePayment
                )
            }
        }
    }
}

@Composable
private fun LedgerHeader(onBack: () -> Unit) {
    val colors = JhotpotTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = JhotpotShapes.HeaderBottom,
        color = colors.cardSurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = JhotpotDimens.SpaceLg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceMd)
        ) {
            Surface(
                modifier = Modifier
                    .size(JhotpotDimens.MinTouchTarget)
                    .clip(JhotpotShapes.Button)
                    .clickable(role = Role.Button, onClick = onBack)
                    .testTag("ledger_back_button"),
                shape = JhotpotShapes.Button,
                color = colors.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = colors.primaryText,
                        modifier = Modifier.size(JhotpotDimens.IconMedium)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.credit_ledger),
                    color = colors.primaryText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.credit_ledger_subtitle),
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DueSummaryCard(totalDue: String, owing: String, hasDue: Boolean) {
    val colors = JhotpotTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .testTag("ledger_total_due"),
        shape = JhotpotShapes.StandardCard,
        color = colors.cardSurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(JhotpotShapes.Input)
                    .background(colors.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = colors.highlightText,
                    modifier = Modifier.size(JhotpotDimens.IconLarge)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.total_due), color = colors.secondaryText, fontSize = 12.sp)
                Text(
                    text = totalDue,
                    color = if (hasDue) colors.errorColor else colors.primaryText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(owing, color = colors.secondaryText, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CustomerRow(
    customer: CustomerSummary,
    dueText: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = JhotpotTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(JhotpotShapes.Button)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("ledger_customer_${customer.key}"),
        shape = JhotpotShapes.Button,
        color = colors.secondarySurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomerAvatar(customer.name)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    color = colors.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = colors.secondaryText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (customer.hasDue) {
                Text(
                    text = dueText,
                    color = colors.errorColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            } else {
                Text(
                    text = stringResource(R.string.no_due),
                    color = colors.highlightText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CustomerAvatar(name: String, size: Int = 40) {
    val colors = JhotpotTheme.colors
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(colors.iconBadgeBg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = firstLetter(name),
            color = colors.highlightText,
            fontSize = (size * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun LedgerEmptyState(title: String, body: String) {
    val colors = JhotpotTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp)
            .testTag("ledger_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = colors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(body, color = colors.secondaryText, fontSize = 12.5.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CustomerDetailSheet(
    customer: CustomerSummary,
    currency: BillCurrency,
    zone: ZoneId,
    locale: Locale,
    onReceivePayment: suspend (CustomerSummary, BigDecimal) -> Boolean
) {
    val colors = JhotpotTheme.colors
    var receiving by rememberSaveable(customer.key) { mutableStateOf(false) }
    fun money(value: BigDecimal) = DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(value, currency), locale)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .testTag("customer_detail_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CustomerAvatar(customer.name, size = 48)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    color = colors.primaryText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.unpaid_bills_count, DateRangeUtils.formatCount(customer.dueBills.size, locale)),
                    color = colors.secondaryText,
                    fontSize = 12.sp
                )
            }
        }

        Surface(
            shape = JhotpotShapes.StandardCard,
            color = colors.secondarySurface,
            border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (customer.hasDue) {
                    Text(stringResource(R.string.total_due), color = colors.secondaryText, fontSize = 12.sp)
                    Text(
                        text = money(customer.totalDue),
                        color = colors.errorColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("customer_total_due")
                    )
                } else {
                    Text(
                        text = stringResource(R.string.all_dues_cleared),
                        color = colors.highlightText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("customer_total_due")
                    )
                }
            }
        }

        if (customer.hasDue) {
            Button(
                onClick = { receiving = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = JhotpotDimens.MinTouchTarget)
                    .testTag("receive_payment_button"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryButton,
                    contentColor = colors.onPrimaryButton
                )
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(JhotpotDimens.IconSmall))
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.receive_payment), fontWeight = FontWeight.Bold)
            }
            // The statement as a PDF, or a short text of the total for the customer.
            val shop = LocalShopProfile.current
            val labels = summaryLabels()
            val unpaidLine = stringResource(R.string.unpaid_bills_count, DateRangeUtils.formatCount(customer.dueBills.size, locale))
            BillDocumentActions(
                pdfFilename = dueStatementFileName(customer, LocalDate.now(zone)),
                writePdf = { context, output ->
                    writeDueStatementPdf(context, customer, currency, zone, shop, ZonedDateTime.now(zone), output)
                },
                summary = { BillSummaryText.forCustomerDues(customer, currency, shop.name, unpaidLine, labels, locale) }
            )

            customer.dueBills.asReversed().forEach { bill ->
                DueBillRow(bill = bill, zone = zone, locale = locale, money = ::money)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (receiving) {
        ReceivePaymentDialog(
            customer = customer,
            currency = currency,
            locale = locale,
            onReceive = onReceivePayment,
            onDismiss = { receiving = false }
        )
    }
}

@Composable
private fun DueBillRow(
    bill: CompletedBill,
    zone: ZoneId,
    locale: Locale,
    money: (BigDecimal) -> String
) {
    val colors = JhotpotTheme.colors
    val date = DateRangeUtils.formatSingleDate(Instant.ofEpochMilli(bill.createdAtEpochMillis).atZone(zone).toLocalDate(), locale)
    Surface(
        shape = JhotpotShapes.Input,
        color = colors.secondarySurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_bill_${bill.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.bill_id_label, DateRangeUtils.formatCount(bill.id, locale))} · $date",
                    color = colors.primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.bill_paid_of_total, money(bill.totalAmount), money(bill.paidAmount)),
                    color = colors.secondaryText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = money(bill.dueAmount),
                color = colors.errorColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ReceivePaymentDialog(
    customer: CustomerSummary,
    currency: BillCurrency,
    locale: Locale,
    onReceive: suspend (CustomerSummary, BigDecimal) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = JhotpotTheme.colors
    val scope = rememberCoroutineScope()
    var text by rememberSaveable(customer.key) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val amount = text.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)
    val tooMuch = amount != null && amount > customer.totalDue
    val valid = amount != null && amount.signum() > 0 && !tooMuch
    fun money(value: BigDecimal) = DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(value, currency), locale)

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = colors.cardSurface,
        title = { Text("${context.getString(R.string.receive_payment)} · ${customer.name}", maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${context.getString(R.string.total_due)}: ${money(customer.totalDue)}",
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        val typed = toAsciiDigits(raw)
                        if (AMOUNT_INPUT.matches(typed)) {
                            text = typed
                            failed = false
                        }
                    },
                    label = { Text(context.getString(R.string.received_amount)) },
                    prefix = { Text(currency.symbol) },
                    singleLine = true,
                    enabled = !saving,
                    isError = tooMuch,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receive_amount_input")
                )
                TextButton(
                    onClick = { text = customer.totalDue.stripTrailingZeros().toPlainString() },
                    enabled = !saving,
                    modifier = Modifier.testTag("receive_full_due")
                ) {
                    Text(context.getString(R.string.full_due, money(customer.totalDue)))
                }
                when {
                    tooMuch -> Text(context.getString(R.string.amount_more_than_due), color = colors.errorColor, fontSize = 13.sp)
                    valid -> Text(
                        text = context.getString(R.string.due_after_payment, money(customer.totalDue.subtract(amount!!))),
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                }
                if (failed) Text(context.getString(R.string.payment_edit_failed), color = colors.errorColor, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !saving,
                onClick = {
                    val received = amount ?: return@Button
                    saving = true
                    scope.launch {
                        try {
                            if (onReceive(customer, received)) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.payment_received_msg, money(received), customer.name),
                                    Toast.LENGTH_SHORT
                                ).show()
                                onDismiss()
                            } else {
                                failed = true
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failed = true
                        } finally {
                            saving = false
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_receive_payment")
            ) {
                Text(context.getString(R.string.receive_payment))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(context.getString(R.string.cancel)) }
        }
    )
}

private val AMOUNT_INPUT = Regex("^\\d{0,9}(\\.\\d{0,2})?$")

/** Bangla keyboards may type ০-৯; amounts are stored with ASCII digits. */
private fun toAsciiDigits(input: String): String = buildString(input.length) {
    for (ch in input) append(if (ch in '০'..'৯') '0' + (ch - '০') else ch)
}

private fun firstLetter(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val boundary = BreakIterator.getCharacterInstance().apply { setText(trimmed) }
    val end = boundary.next().takeIf { it != BreakIterator.DONE } ?: 1
    return trimmed.substring(0, end).uppercase()
}

@Composable
private fun customerSubtitle(customer: CustomerSummary, zone: ZoneId, locale: Locale): String {
    val date = DateRangeUtils.formatSingleDate(
        Instant.ofEpochMilli(customer.lastCreditAtEpochMillis).atZone(zone).toLocalDate(), locale
    )
    val last = stringResource(R.string.last_credit_on, date)
    return if (customer.hasDue) {
        "${stringResource(R.string.unpaid_bills_count, DateRangeUtils.formatCount(customer.dueBills.size, locale))} · $last"
    } else {
        last
    }
}
