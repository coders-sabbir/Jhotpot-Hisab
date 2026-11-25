package com.cavelen.jhotpothisab.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.ThemeMode
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.share.BillSummaryText
import com.cavelen.jhotpothisab.ui.components.ShopProfile
import com.cavelen.jhotpothisab.ui.pdf.writeBillPdf
import com.cavelen.jhotpothisab.ui.pdf.writeDueStatementPdf
import com.cavelen.jhotpothisab.ui.pdf.writeSalesReportPdf
import com.cavelen.jhotpothisab.ui.share.BillDocumentActions
import com.cavelen.jhotpothisab.ui.share.summaryLabels
import com.cavelen.jhotpothisab.ui.theme.JhotpotHisabTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.OutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Builds every business document from isolated sample data, checks each page renders, and keeps
 * the files in the app's files/pdf-samples for visual review.
 */
class BusinessDocumentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = ZoneId.of("Asia/Dhaka")
    private val generatedAt = ZonedDateTime.of(2026, 11, 26, 21, 15, 0, 0, zone)
    private val shop = ShopProfile("রহমান জেনারেল স্টোর, পুরান ঢাকা — পাইকারি ও খুচরা বিক্রেতা", "01711-000000")
    private val app: Context = ApplicationProvider.getApplicationContext()
    private val outDir = File(app.filesDir, "pdf-samples").apply { mkdirs() }

    private fun localized(language: String): Context =
        app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale(language)) })

    private fun at(day: LocalDate, hour: Int, minute: Int) = day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun item(i: Int, unit: UnitType, qty: String, rate: String, name: String = ""): BillItem {
        val quantity = BigDecimal(qty)
        val rateValue = BigDecimal(rate)
        val effective = if (unit == UnitType.G) quantity.divide(BigDecimal(1000)) else quantity
        return BillItem("i$i", quantity, qty, unit, rateValue, rate, effective.multiply(rateValue).setScale(2, java.math.RoundingMode.HALF_UP), name)
    }

    private fun bill(
        id: Long,
        epochMillis: Long,
        items: List<BillItem>,
        paid: BigDecimal?,
        name: String? = null
    ): CompletedBill {
        val total = items.fold(BigDecimal.ZERO.setScale(2)) { acc, it -> acc.add(it.total) }
        val paidAmount = paid ?: total
        val status = when {
            paidAmount < total -> PaymentStatus.ON_CREDIT
            paidAmount.compareTo(total) == 0 -> PaymentStatus.EXACT
            else -> PaymentStatus.CHANGE_DUE
        }
        return CompletedBill(
            id = id,
            createdAtEpochMillis = epochMillis,
            items = items,
            totalAmount = total,
            paidAmount = paidAmount.setScale(2),
            changeAmount = if (status == PaymentStatus.CHANGE_DUE) paidAmount.subtract(total).setScale(2) else BigDecimal.ZERO.setScale(2),
            status = status,
            currency = BillCurrency.BDT,
            customerName = name
        )
    }

    private val names = listOf("তানভীর আহমেদ", "Rima Akter", "মোছাঃ ফাতেমা খাতুন (পাশের বাসা, তিন তলা, বাম দিকের ফ্ল্যাট)", "Abdul Karim")

    /** Roughly ten bills a day across November 2026, a few on credit. */
    private fun monthOfBills(): List<CompletedBill> {
        var id = 1L
        val bills = mutableListOf<CompletedBill>()
        for (day in 1..30) {
            val date = LocalDate.of(2026, 11, day)
            repeat(day % 4 + 8) { n ->
                val items = List(n % 5 + 1) { i -> item(i, UnitType.entries[(n + i) % 4], if ((n + i) % 4 == 3) "${i + 1}" else "1.5", "${40 + n * 7}") }
                val credit = (n + day) % 6 == 0
                val partly = (n + day) % 12 == 0
                val total = items.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.total) }
                val paid = when {
                    partly -> total.divide(BigDecimal(2), 2, java.math.RoundingMode.HALF_UP)
                    credit -> BigDecimal.ZERO
                    n % 3 == 0 -> total.add(BigDecimal(50))
                    else -> null
                }
                bills += bill(id++, at(date, 8 + n, (n * 7) % 60), items, paid, if (credit || partly) names[n % names.size] else null)
            }
        }
        return bills
    }

    private fun write(name: String, block: (OutputStream) -> Unit): File {
        val file = File(outDir, "$name.pdf")
        file.outputStream().use(block)
        return file
    }

    /** Every page renders with visible ink; returns the page count. */
    private fun assertPagesRender(file: File): Int {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                assertTrue(renderer.pageCount >= 1)
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        assertEquals(595, page.width)
                        assertEquals(842, page.height)
                        val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixels = IntArray(page.width * page.height)
                        bitmap.getPixels(pixels, 0, page.width, 0, 0, page.width, page.height)
                        assertTrue("page ${i + 1} of ${file.name} is blank", pixels.count { Color.red(it) < 160 } > 500)
                        bitmap.recycle()
                    }
                }
                return renderer.pageCount
            }
        }
    }

    private fun report(bills: List<CompletedBill>, first: LocalDate, endExclusive: LocalDate, creditOnly: Boolean = false) =
        SalesReportCalculator.buildReport(
            if (creditOnly) bills.filter { it.status == PaymentStatus.ON_CREDIT } else bills,
            first.atStartOfDay(zone).toInstant().toEpochMilli(),
            endExclusive.atStartOfDay(zone).toInstant().toEpochMilli(),
            BillCurrency.BDT
        )

    @Test
    fun salesReportsForEveryPeriodBothLanguagesAndEmptyPeriods() {
        val month = monthOfBills()
        val nov26 = LocalDate.of(2026, 11, 26)
        val weekStart = LocalDate.of(2026, 11, 20)
        val cases = listOf(
            Triple("report-daily-bn", "bn", Triple(SalesReportPeriod.DAILY, report(month, nov26, nov26.plusDays(1)), false)),
            Triple("report-daily-en", "en", Triple(SalesReportPeriod.DAILY, report(month, nov26, nov26.plusDays(1)), false)),
            Triple("report-weekly-bn", "bn", Triple(SalesReportPeriod.WEEKLY, report(month, weekStart, weekStart.plusDays(7)), false)),
            Triple("report-weekly-credit-en", "en", Triple(SalesReportPeriod.WEEKLY, report(month, weekStart, weekStart.plusDays(7), creditOnly = true), true)),
            Triple("report-monthly-bn", "bn", Triple(SalesReportPeriod.MONTHLY, report(month, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)), false)),
            Triple("report-monthly-en", "en", Triple(SalesReportPeriod.MONTHLY, report(month, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)), false)),
            Triple("report-weekly-empty-bn", "bn", Triple(SalesReportPeriod.WEEKLY, report(emptyList(), weekStart, weekStart.plusDays(7)), false))
        )
        val expected = StringBuilder()
        for ((name, language, spec) in cases) {
            val (period, salesReport, creditOnly) = spec
            // Expected totals straight from the bills in the period, not from the report code.
            val start = salesReport.periodStart
            val end = salesReport.periodEnd
            val input = if (salesReport.bills.isEmpty() && name.contains("empty")) emptyList() else month
            val source = input.filter { it.createdAtEpochMillis in start until end && (!creditOnly || it.status == PaymentStatus.ON_CREDIT) }
            fun shown(value: BigDecimal): String {
                val text = com.cavelen.jhotpothisab.domain.calculator.HisabCalculator.formatCurrency(value, BillCurrency.BDT)
                return if (language == "bn") com.cavelen.jhotpothisab.domain.history.DateRangeUtils.toBanglaDigits(text) else text
            }
            val sales = source.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.totalAmount) }
            val due = source.filter { it.status == PaymentStatus.ON_CREDIT }.fold(BigDecimal.ZERO) { acc, b -> acc.add(b.totalAmount.subtract(b.paidAmount)) }
            expected.append("$name\t${shown(sales)}\t${shown(due)}\t${source.size}\t${source.sumOf { it.items.size }}\n")
            val profile = if (language == "en") ShopProfile() else shop
            val file = write(name) {
                writeSalesReportPdf(localized(language), salesReport, period, creditOnly, zone, profile, generatedAt, it)
            }
            val pages = assertPagesRender(file)
            if (period == SalesReportPeriod.MONTHLY) assertTrue("$name should run to several pages", pages > 3)
            if (salesReport.bills.isEmpty()) assertEquals(1, pages)
        }
        File(outDir, "expected-report-values.tsv").writeText(expected.toString())
    }

    @Test
    fun customerBillsShortAndMultiPageAndDueStatement() {
        val day = LocalDate.of(2026, 11, 26)
        val short = bill(
            1042, at(day, 19, 5),
            listOf(
                item(0, UnitType.KG, "2.5", "68", "চাল (মিনিকেট)"),
                item(1, UnitType.G, "750", "1200", "গরুর মাংস"),
                item(2, UnitType.L, "1", "185", "সয়াবিন তেল"),
                item(3, UnitType.PCS, "12", "13.5", "ডিম")
            ),
            paid = BigDecimal("300"),
            name = "তানভীর আহমেদ"
        )
        val cash = bill(1043, at(day, 19, 30), listOf(item(0, UnitType.KG, "1", "120", "Sugar")), paid = BigDecimal("500"))
        val long = bill(
            1044, at(day, 20, 10),
            List(120) { i -> item(i, UnitType.entries[i % 4], if (i % 4 == 3) "${i % 9 + 1}" else "${i % 7 + 1}.25", "${99 + i * 13}", if (i % 5 == 0) "" else "পণ্য নম্বর ${i + 1} — খুব লম্বা নামের একটি আইটেম যাতে নাম ভাঙে কিনা দেখা যায়") },
            paid = BigDecimal.ZERO,
            name = names[2]
        )
        val huge = bill(1045, at(day, 21, 0), listOf(item(0, UnitType.PCS, "99", "99999999.99", "Generator")), paid = null)

        assertEquals(1, assertPagesRender(write("bill-short-partly-paid-en") { writeBillPdf(localized("en"), short, zone, ShopProfile("Rahman Store", "01711-000000"), generatedAt, it) }))
        assertEquals(1, assertPagesRender(write("bill-short-partly-paid-bn") { writeBillPdf(localized("bn"), short, zone, shop, generatedAt, it) }))
        assertEquals(1, assertPagesRender(write("bill-cash-change-bn") { writeBillPdf(localized("bn"), cash, zone, ShopProfile(), generatedAt, it) }))
        assertEquals(1, assertPagesRender(write("bill-large-amount-en") { writeBillPdf(localized("en"), huge, zone, ShopProfile(), generatedAt, it) }))
        assertTrue(assertPagesRender(write("bill-120-items-bn") { writeBillPdf(localized("bn"), long, zone, shop, generatedAt, it) }) > 2)

        val customer = CustomerLedger.summarize(listOf(long, short, bill(1001, at(day.minusDays(9), 10, 0), listOf(item(0, UnitType.KG, "5", "60")), BigDecimal.ZERO, "তানভীর আহমেদ")), BillCurrency.BDT)
            .single { it.name == "তানভীর আহমেদ" }
        assertEquals(1, assertPagesRender(write("due-statement-bn") { writeDueStatementPdf(localized("bn"), customer, BillCurrency.BDT, zone, shop, generatedAt, it) }))
    }

    @Test
    fun shareAndCopySendOnlyTheTextSummaryAndNeverBuildAPdf() {
        val partly = bill(
            77, at(LocalDate.of(2026, 11, 26), 19, 5),
            listOf(item(0, UnitType.KG, "2", "500", "চাল")),
            paid = BigDecimal("300"),
            name = "তানভীর আহমেদ"
        )
        val shared = mutableListOf<Intent>()
        var pdfBuilds = 0
        var expected = ""
        composeRule.setContent {
            val base = LocalContext.current
            val bangla = ContextThemeWrapper(base, 0).apply {
                applyOverrideConfiguration(Configuration(base.resources.configuration).apply { setLocale(Locale("bn")) })
            }
            CompositionLocalProvider(LocalContext provides bangla, LocalConfiguration provides bangla.resources.configuration) {
                JhotpotHisabTheme(themeMode = ThemeMode.LIGHT) {
                    val labels = summaryLabels()
                    expected = BillSummaryText.forBill(partly, "রহমান স্টোর", labels, Locale("bn"), zone)
                    BillDocumentActions(
                        pdfFilename = "Bill-77",
                        writePdf = { _, _ -> pdfBuilds++ },
                        summary = { expected },
                        launchShare = { shared += it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("share_summary_button").performClick()
        composeRule.runOnIdle {
            val chooser = shared.single()
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
            @Suppress("DEPRECATION")
            val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
            assertEquals(Intent.ACTION_SEND, send.action)
            assertEquals("text/plain", send.type)
            assertEquals(expected, send.getStringExtra(Intent.EXTRA_TEXT))
            assertTrue(expected.contains("বাকি: ৳৭০০"))
            assertTrue(expected.startsWith("রহমান স্টোর\nবিল: #৭৭"))
            @Suppress("DEPRECATION")
            assertNull(send.getParcelableExtra(Intent.EXTRA_STREAM))
            assertNull(send.clipData)
            assertNull(send.data)
            assertEquals(0, send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        composeRule.onNodeWithTag("copy_summary_button").performClick()
        composeRule.runOnIdle {
            val clipboard = app.getSystemService(ClipboardManager::class.java)
            assertEquals(expected, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
            assertEquals("Share and copy must not build a PDF", 0, pdfBuilds)
            assertTrue(File(app.cacheDir, "pdf-export").listFiles().orEmpty().isEmpty())
        }
    }
}
