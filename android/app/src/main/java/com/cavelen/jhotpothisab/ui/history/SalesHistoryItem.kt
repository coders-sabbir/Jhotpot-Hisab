package com.cavelen.jhotpothisab.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.share.BillSummaryText
import com.cavelen.jhotpothisab.ui.components.LocalShopProfile
import com.cavelen.jhotpothisab.ui.components.ProductBadge
import com.cavelen.jhotpothisab.ui.pdf.billFileName
import com.cavelen.jhotpothisab.ui.pdf.writeBillPdf
import com.cavelen.jhotpothisab.ui.share.BillDocumentActions
import com.cavelen.jhotpothisab.ui.share.summaryLabels
import com.cavelen.jhotpothisab.ui.components.labelRes
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SalesHistoryItem(
    bill: CompletedBill,
    zoneId: ZoneId,
    locale: Locale,
    palette: SalesHistoryPalette,
    compact: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBangla = locale.language.equals("bn", ignoreCase = true)
    val zonedDateTime = remember(bill.createdAtEpochMillis, zoneId) {
        Instant.ofEpochMilli(bill.createdAtEpochMillis).atZone(zoneId)
    }
    val dateStr = remember(zonedDateTime, locale) {
        DateRangeUtils.formatSingleDate(zonedDateTime.toLocalDate(), locale, shortMonth = true)
    }
    val timeStr = remember(zonedDateTime, locale) {
        val raw = zonedDateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
        if (isBangla) DateRangeUtils.toBanglaDigits(raw) else raw
    }

    val totalText = remember(bill.totalAmount, bill.currency, locale) {
        DateRangeUtils.formatCurrencyForLocale(
            HisabCalculator.formatCurrency(bill.totalAmount, bill.currency),
            locale
        )
    }
    val itemCountNum = DateRangeUtils.formatCount(bill.items.size, locale)
    val itemCountLabel = if (isBangla) {
        stringResource(R.string.items_count, bill.items.size).replace(
            bill.items.size.toString(),
            itemCountNum
        )
    } else {
        stringResource(R.string.items_count, bill.items.size)
    }

    val statusLabel = if (bill.status == PaymentStatus.ON_CREDIT) {
        stringResource(
            R.string.due_amount_small,
            DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(bill.dueAmount, bill.currency), locale)
        )
    } else {
        stringResource(if (bill.status == PaymentStatus.EXACT) R.string.status_exact else R.string.status_paid)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(JhotpotShapes.Button)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("history_bill_${bill.id}"),
        shape = JhotpotShapes.Button,
        color = palette.secondarySurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else JhotpotDimens.SpaceMd, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 38.dp else 42.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = palette.highlightGreen,
                    modifier = Modifier.size(if (compact) 19.dp else 21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = totalText,
                        color = palette.primaryText,
                        fontSize = if (compact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = itemCountLabel,
                        color = palette.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                bill.customerName?.let { name ->
                    Text(name, color = palette.primaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$dateStr • $timeStr",
                        color = palette.secondaryText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = JhotpotShapes.Pill,
                        color = palette.statusBadgeBg
                    ) {
                        Text(
                            text = statusLabel,
                            color = palette.statusBadgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = JhotpotDimens.SpaceSm, vertical = 2.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                    .clip(JhotpotShapes.Input)
                    .clickable(role = Role.Button, onClick = onDelete)
                    .testTag("delete_bill_${bill.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_bill),
                    tint = palette.danger,
                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                )
            }
        }
    }
}

@Composable
fun EmptySalesHistoryState(
    creditOnly: Boolean,
    palette: SalesHistoryPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(JhotpotShapes.StandardCard)
                .background(palette.secondarySurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ReceiptLong,
                contentDescription = null,
                tint = palette.highlightGreen.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(if (creditOnly) R.string.credit_empty else R.string.history_empty),
            color = palette.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (creditOnly) return@Column
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.history_empty_sub),
            color = palette.secondaryText,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun BillDetailSheet(
    bill: CompletedBill,
    zoneId: ZoneId,
    locale: Locale,
    palette: SalesHistoryPalette,
    onUpdatePayment: suspend (CompletedBill, Boolean, String) -> Boolean,
    onDelete: () -> Unit
) {
    val isBangla = locale.language.equals("bn", ignoreCase = true)
    val zonedDateTime = remember(bill.createdAtEpochMillis, zoneId) {
        Instant.ofEpochMilli(bill.createdAtEpochMillis).atZone(zoneId)
    }
    val dateStr = DateRangeUtils.formatSingleDate(zonedDateTime.toLocalDate(), locale, shortMonth = false)
    val timeRaw = zonedDateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    val timeStr = if (isBangla) DateRangeUtils.toBanglaDigits(timeRaw) else timeRaw
    val billIdDisplay = DateRangeUtils.formatCount(bill.id, locale)
    val statusLabel = stringResource(when (bill.status) {
        PaymentStatus.ON_CREDIT -> R.string.status_credit
        PaymentStatus.EXACT -> R.string.status_exact
        else -> R.string.status_paid
    })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("bill_detail_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.bill_details),
                    color = palette.primaryText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stringResource(R.string.bill_id_label, billIdDisplay)} • $dateStr · $timeStr",
                    color = palette.secondaryText,
                    fontSize = 12.sp
                )
            }
            Surface(
                shape = JhotpotShapes.Pill,
                color = palette.statusBadgeBg
            ) {
                Text(
                    text = statusLabel,
                    color = palette.statusBadgeText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        HorizontalDivider(color = palette.divider, thickness = JhotpotDimens.DividerThickness)

        bill.customerName?.let { name ->
            Text(stringResource(R.string.credit_customer, name), color = palette.primaryText)
        }
        var editing by rememberSaveable(bill.id) { mutableStateOf(false) }
        OutlinedButton(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.edit_payment))
        }
        val shop = LocalShopProfile.current
        val labels = summaryLabels()
        BillDocumentActions(
            pdfFilename = billFileName(bill, zoneId),
            writePdf = { context, output -> writeBillPdf(context, bill, zoneId, shop, ZonedDateTime.now(zoneId), output) },
            summary = { BillSummaryText.forBill(bill, shop.name, labels, locale, zoneId) }
        )
        if (editing) {
            EditPaymentDialog(bill = bill, onSave = onUpdatePayment, onDismiss = { editing = false })
        }

        bill.items.forEachIndexed { index, item ->
            val idxStr = DateRangeUtils.formatCount(index + 1, locale)
            val qtyStr = if (isBangla) DateRangeUtils.toBanglaDigits(item.quantityDisplay) else item.quantityDisplay
            val rateStr = if (isBangla) DateRangeUtils.toBanglaDigits(item.rateDisplay) else item.rateDisplay
            val unitLabel = stringResource(item.unit.labelRes())
            val itemTotal = DateRangeUtils.formatCurrencyForLocale(
                HisabCalculator.formatCurrency(item.total, bill.currency),
                locale
            )
            Surface(
                shape = JhotpotShapes.Input,
                color = palette.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.productName.isNotBlank()) {
                        ProductBadge(item.productName)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.productName.ifBlank { if (isBangla) "আইটেম $idxStr" else "Item $idxStr" },
                            color = palette.secondaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$qtyStr $unitLabel × ${bill.currency.symbol}$rateStr",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = itemTotal,
                        color = palette.highlightGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HorizontalDivider(color = palette.divider, thickness = JhotpotDimens.DividerThickness)

        SummaryMoneyRow(
            label = stringResource(R.string.total_bill),
            value = DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(bill.totalAmount, bill.currency), locale),
            labelColor = palette.primaryText,
            valueColor = palette.primaryText,
            bold = true
        )
        SummaryMoneyRow(
            label = stringResource(R.string.paid_label),
            value = DateRangeUtils.formatCurrencyForLocale(HisabCalculator.formatCurrency(bill.paidAmount, bill.currency), locale),
            labelColor = palette.secondaryText,
            valueColor = palette.primaryText,
            bold = false
        )
        SummaryMoneyRow(
            label = stringResource(if (bill.status == PaymentStatus.ON_CREDIT) R.string.remaining_due else R.string.change_label),
            value = DateRangeUtils.formatCurrencyForLocale(
                HisabCalculator.formatCurrency(
                    if (bill.status == PaymentStatus.ON_CREDIT) bill.totalAmount - bill.paidAmount else bill.changeAmount,
                    bill.currency
                ), locale
            ),
            labelColor = palette.secondaryText,
            valueColor = palette.highlightGreen,
            bold = false
        )

        OutlinedButton(
            onClick = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("detail_delete_bill_button"),
            shape = JhotpotShapes.Button,
            border = BorderStroke(JhotpotDimens.BorderWidth, palette.danger.copy(alpha = 0.65f))
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = palette.danger,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.delete_bill),
                color = palette.danger,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun SummaryMoneyRow(
    label: String,
    value: String,
    labelColor: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    bold: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 17.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
