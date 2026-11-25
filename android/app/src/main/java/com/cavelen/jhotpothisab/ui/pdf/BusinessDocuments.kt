package com.cavelen.jhotpothisab.ui.pdf

import android.content.Context
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.credit.CustomerSummary
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.domain.history.ReportBreakdown
import com.cavelen.jhotpothisab.domain.history.SalesReport
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.ui.components.ShopProfile
import com.cavelen.jhotpothisab.ui.components.labelRes
import java.io.OutputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Dates, times and money as the app shows them, with Bangla digits in Bangla. */
private class DocumentFormat(private val context: Context, private val zone: ZoneId) {
    val locale: Locale = context.resources.configuration.locales[0] ?: Locale.getDefault()

    fun digits(value: String) = if (locale.language == "bn") DateRangeUtils.toBanglaDigits(value) else value
    fun count(value: Long) = DateRangeUtils.formatCount(value, locale)
    fun count(value: Int) = DateRangeUtils.formatCount(value, locale)
    fun money(value: BigDecimal, currency: BillCurrency) = digits(HisabCalculator.formatCurrency(value, currency))
    fun date(value: LocalDate, short: Boolean = false) = DateRangeUtils.formatSingleDate(value, locale, shortMonth = short)
    fun localDate(epochMillis: Long): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    fun time(epochMillis: Long) = digits(
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    )
    fun dateTime(epochMillis: Long, short: Boolean = false) = "${date(localDate(epochMillis), short)}, ${time(epochMillis)}"

    /** Day, month and time without the year, for rows inside a report whose dates are in its header. */
    fun dayMonthTime(epochMillis: Long) =
        "${date(localDate(epochMillis), short = true).substringBeforeLast(",")}, ${time(epochMillis)}"

    fun footer(generatedAt: ZonedDateTime) = context.getString(
        R.string.pdf_generated,
        context.getString(R.string.app_name),
        dateTime(generatedAt.toInstant().toEpochMilli())
    )

    fun pageLabel(page: Int, pages: Int) = context.getString(R.string.pdf_page, count(page), count(pages))
}

/** The shop from Settings, or the app's own name and logo when no shop is set. */
private fun businessIdentity(context: Context, shop: ShopProfile): BusinessIdentity {
    val shopName = shop.name.trim()
    return BusinessIdentity(
        name = shopName.ifEmpty { context.getString(R.string.app_name) },
        contact = shop.phone.trim().takeIf { it.isNotEmpty() }?.let { context.getString(R.string.shop_phone_line, it) },
        // The app logo stands for the app, so it is not printed beside a shop's own name.
        logo = if (shopName.isEmpty()) PdfWriter.loadLogo(context) else null
    )
}

internal fun salesReportFileName(period: SalesReportPeriod, creditOnly: Boolean, report: SalesReport, zone: ZoneId): String {
    val first = Instant.ofEpochMilli(report.periodStart).atZone(zone).toLocalDate()
    val last = Instant.ofEpochMilli(maxOf(report.periodStart, report.periodEnd - 1)).atZone(zone).toLocalDate()
    val range = when (period) {
        SalesReportPeriod.DAILY -> "$first"
        SalesReportPeriod.WEEKLY -> "${first}_to_$last"
        SalesReportPeriod.MONTHLY -> first.toString().substring(0, 7)
    }
    return "${if (creditOnly) "Credit-sales" else "Sales"}-report-$range-${report.currency.name}"
}

internal fun billFileName(bill: CompletedBill, zone: ZoneId): String =
    "Bill-${bill.id}-${Instant.ofEpochMilli(bill.createdAtEpochMillis).atZone(zone).toLocalDate()}"

internal fun dueStatementFileName(customer: CustomerSummary, today: LocalDate): String =
    "Due-statement-${customer.name.replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), "-").trim('-')}-$today"

/**
 * Daily, weekly or monthly report. Figures come from the same [SalesReport] the history screen
 * shows, so the PDF totals match the app.
 */
internal fun writeSalesReportPdf(
    context: Context,
    report: SalesReport,
    period: SalesReportPeriod,
    creditOnly: Boolean,
    zone: ZoneId,
    shop: ShopProfile,
    generatedAt: ZonedDateTime,
    output: OutputStream
) {
    val format = DocumentFormat(context, zone)
    val figures = ReportBreakdown.figures(report, zone)
    val currency = report.currency
    fun money(value: BigDecimal) = format.money(value, currency)
    val title = context.getString(
        when (period) {
            SalesReportPeriod.DAILY -> if (creditOnly) R.string.credit_report_title_daily else R.string.report_title_daily
            SalesReportPeriod.WEEKLY -> if (creditOnly) R.string.credit_report_title_weekly else R.string.report_title_weekly
            SalesReportPeriod.MONTHLY -> if (creditOnly) R.string.credit_report_title_monthly else R.string.report_title_monthly
        }
    )
    val range = if (figures.firstDay == figures.lastDay) {
        format.date(figures.firstDay)
    } else {
        "${format.date(figures.firstDay)} – ${format.date(figures.lastDay)}"
    }
    val header = DocumentHeader(
        business = businessIdentity(context, shop),
        title = title,
        details = listOf(range, context.getString(R.string.report_currency, "${currency.name} (${currency.symbol})"))
    )

    PdfWriter.render(output, format.footer(generatedAt), format::pageLabel) {
        header(header)
        summaryCards(
            listOf(
                SummaryCard(
                    context.getString(if (creditOnly) R.string.report_credit_sales_label else R.string.total_sales_label),
                    money(figures.sales)
                ),
                SummaryCard(context.getString(R.string.total_bills_label), format.count(figures.bills)),
                SummaryCard(context.getString(R.string.total_items_label), format.count(figures.items)),
                SummaryCard(
                    context.getString(R.string.report_still_due),
                    money(figures.due),
                    accent = if (figures.due.signum() > 0) PdfColors.DANGER else PdfColors.BRAND
                )
            )
        )
        paragraph(context.getString(R.string.report_due_note, format.dateTime(generatedAt.toInstant().toEpochMilli())))

        if (figures.billsInOrder.isEmpty()) {
            emptyNotice(context.getString(if (creditOnly) R.string.credit_empty else R.string.history_empty))
            return@render
        }

        if (period != SalesReportPeriod.DAILY) {
            sectionTitle(context.getString(R.string.report_daily_breakdown))
            table(
                columns = listOf(
                    PdfColumn(context.getString(R.string.col_date), 2.4f),
                    PdfColumn(context.getString(R.string.col_bills), 1f, CellAlign.END),
                    PdfColumn(context.getString(R.string.col_sales), 1.7f, CellAlign.END),
                    PdfColumn(context.getString(R.string.col_due), 1.7f, CellAlign.END)
                ),
                rows = figures.days.map { day ->
                    listOf(
                        PdfCell(format.date(day.date)),
                        PdfCell(format.count(day.bills)),
                        PdfCell(money(day.sales)),
                        dueCell(money(day.due), day.due)
                    )
                },
                totals = listOf(
                    PdfCell(context.getString(R.string.report_total_row)),
                    PdfCell(format.count(figures.bills)),
                    PdfCell(money(figures.sales)),
                    dueCell(money(figures.due), figures.due, bold = true)
                )
            )
        }

        sectionTitle(context.getString(R.string.report_bill_list))
        table(
            columns = listOf(
                PdfColumn(context.getString(R.string.col_bill_no), 0.95f),
                PdfColumn(
                    context.getString(if (period == SalesReportPeriod.DAILY) R.string.col_time else R.string.col_date_time),
                    if (period == SalesReportPeriod.DAILY) 1.2f else 1.75f
                ),
                PdfColumn(context.getString(R.string.col_customer), 2.2f),
                PdfColumn(context.getString(R.string.col_items), 0.85f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_total), 1.55f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_due), 1.55f, CellAlign.END)
            ),
            rows = figures.billsInOrder.map { bill ->
                listOf(
                    PdfCell("#${format.count(bill.id)}", PdfColors.MUTED),
                    PdfCell(
                        if (period == SalesReportPeriod.DAILY) format.time(bill.createdAtEpochMillis)
                        else format.dayMonthTime(bill.createdAtEpochMillis)
                    ),
                    PdfCell(bill.customerName.orEmpty()),
                    PdfCell(format.count(bill.items.size)),
                    PdfCell(money(bill.totalAmount)),
                    dueCell(money(bill.dueAmount), bill.dueAmount)
                )
            },
            totals = listOf(
                PdfCell(context.getString(R.string.report_total_row)),
                PdfCell(""),
                PdfCell(""),
                PdfCell(format.count(figures.items)),
                PdfCell(money(figures.sales)),
                dueCell(money(figures.due), figures.due, bold = true)
            )
        )
    }
}

private fun dueCell(text: String, due: BigDecimal, bold: Boolean = false) =
    PdfCell(text, if (due.signum() > 0) PdfColors.DANGER else PdfColors.MUTED, bold)

/** One customer's bill: a bill with its payment state, never labelled a receipt while money is owed. */
internal fun writeBillPdf(
    context: Context,
    bill: CompletedBill,
    zone: ZoneId,
    shop: ShopProfile,
    generatedAt: ZonedDateTime,
    output: OutputStream
) {
    val format = DocumentFormat(context, zone)
    fun money(value: BigDecimal) = format.money(value, bill.currency)
    val onCredit = bill.status == PaymentStatus.ON_CREDIT
    val badge = when {
        !onCredit -> Badge(context.getString(R.string.badge_paid), PdfColors.BRAND_DARK, PdfColors.BRAND_TINT)
        bill.paidAmount.signum() > 0 -> Badge(context.getString(R.string.badge_partly_paid), PdfColors.AMBER, PdfColors.AMBER_TINT)
        else -> Badge(context.getString(R.string.badge_due), PdfColors.DANGER, PdfColors.DANGER_TINT)
    }
    val header = DocumentHeader(
        business = businessIdentity(context, shop),
        title = context.getString(R.string.bill_document_title),
        details = listOf(
            context.getString(R.string.bill_no_line, format.count(bill.id)),
            context.getString(R.string.bill_date_line, format.dateTime(bill.createdAtEpochMillis))
        ),
        badge = badge
    )
    val totals = buildList {
        add(TotalLine(context.getString(R.string.total_bill), money(bill.totalAmount), emphasis = !onCredit))
        add(TotalLine(context.getString(R.string.paid_label), money(bill.paidAmount)))
        if (!onCredit && bill.changeAmount.signum() > 0) {
            add(TotalLine(context.getString(R.string.change_label), money(bill.changeAmount)))
        }
        if (onCredit) {
            add(TotalLine(context.getString(R.string.due_short), money(bill.dueAmount), emphasis = true, color = PdfColors.DANGER))
        }
    }

    PdfWriter.render(output, format.footer(generatedAt), format::pageLabel) {
        header(header)
        bill.customerName?.takeIf { it.isNotBlank() }?.let { labelled(context.getString(R.string.col_customer), it) }
        table(
            columns = listOf(
                PdfColumn("#", 0.5f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_product), 2.6f),
                PdfColumn(context.getString(R.string.col_qty), 1.35f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_rate), 1.6f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_amount), 1.55f, CellAlign.END)
            ),
            rows = bill.items.mapIndexed { index, item ->
                val position = format.count(index + 1)
                listOf(
                    PdfCell(position, PdfColors.MUTED),
                    PdfCell(item.productName.ifBlank { context.getString(R.string.item_fallback, position) }),
                    PdfCell("${format.digits(item.quantityDisplay)} ${context.getString(item.unit.labelRes())}"),
                    // Gram items are priced per kilogram, as in the calculator.
                    PdfCell("${money(item.rate)}/${context.getString(rateUnit(item.unit).labelRes())}"),
                    PdfCell(money(item.total), bold = true)
                )
            },
            keepWithEnd = totalsBlockHeight(totals)
        )
        totalsBlock(totals)
    }
}

private fun rateUnit(unit: UnitType) = if (unit == UnitType.G) UnitType.KG else unit

/** What one customer owes, bill by bill, for the credit ledger. */
internal fun writeDueStatementPdf(
    context: Context,
    customer: CustomerSummary,
    currency: BillCurrency,
    zone: ZoneId,
    shop: ShopProfile,
    generatedAt: ZonedDateTime,
    output: OutputStream
) {
    val format = DocumentFormat(context, zone)
    fun money(value: BigDecimal) = format.money(value, currency)
    val bills = customer.dueBills
    val header = DocumentHeader(
        business = businessIdentity(context, shop),
        title = context.getString(R.string.due_statement),
        details = listOf(context.getString(R.string.statement_as_of, format.date(generatedAt.toLocalDate()))),
        badge = if (customer.hasDue) {
            Badge(context.getString(R.string.badge_due), PdfColors.DANGER, PdfColors.DANGER_TINT)
        } else {
            Badge(context.getString(R.string.badge_paid), PdfColors.BRAND_DARK, PdfColors.BRAND_TINT)
        }
    )
    val totals = listOf(
        TotalLine(context.getString(R.string.total_due), money(customer.totalDue), emphasis = true, color = PdfColors.DANGER)
    )

    PdfWriter.render(output, format.footer(generatedAt), format::pageLabel) {
        header(header)
        labelled(context.getString(R.string.col_customer), customer.name)
        if (bills.isEmpty()) {
            emptyNotice(context.getString(R.string.all_dues_cleared))
            return@render
        }
        table(
            columns = listOf(
                PdfColumn(context.getString(R.string.col_bill_no), 0.95f),
                PdfColumn(context.getString(R.string.col_date), 1.9f),
                PdfColumn(context.getString(R.string.col_total), 1.5f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_paid), 1.5f, CellAlign.END),
                PdfColumn(context.getString(R.string.col_due), 1.5f, CellAlign.END)
            ),
            rows = bills.map { bill ->
                listOf(
                    PdfCell("#${format.count(bill.id)}", PdfColors.MUTED),
                    PdfCell(format.date(format.localDate(bill.createdAtEpochMillis))),
                    PdfCell(money(bill.totalAmount)),
                    PdfCell(money(bill.paidAmount)),
                    dueCell(money(bill.dueAmount), bill.dueAmount)
                )
            },
            totals = listOf(
                PdfCell(context.getString(R.string.report_total_row)),
                PdfCell(""),
                PdfCell(money(bills.fold(BigDecimal.ZERO) { acc, bill -> acc.add(bill.totalAmount) })),
                PdfCell(money(bills.fold(BigDecimal.ZERO) { acc, bill -> acc.add(bill.paidAmount) })),
                dueCell(money(customer.totalDue), customer.totalDue, bold = true)
            ),
            keepWithEnd = totalsBlockHeight(totals)
        )
        totalsBlock(totals)
    }
}
