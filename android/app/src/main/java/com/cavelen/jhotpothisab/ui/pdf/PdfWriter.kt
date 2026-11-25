package com.cavelen.jhotpothisab.ui.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.cavelen.jhotpothisab.R
import java.io.OutputStream
import kotlin.math.ceil
import kotlin.math.max

/** Print colours: white paper with the app's green as a restrained accent. */
internal object PdfColors {
    val BRAND = Color.rgb(8, 127, 99)
    val BRAND_DARK = Color.rgb(12, 70, 62)
    val BRAND_TINT = Color.rgb(237, 245, 242)
    val TEXT = Color.rgb(20, 38, 36)
    val MUTED = Color.rgb(93, 113, 109)
    val BORDER = Color.rgb(213, 228, 222)
    val DIVIDER = Color.rgb(228, 236, 233)
    val ZEBRA = Color.rgb(248, 251, 250)
    val CARD = Color.rgb(250, 252, 251)
    val DANGER = Color.rgb(196, 30, 30)
    val DANGER_TINT = Color.rgb(253, 236, 236)
    val AMBER = Color.rgb(161, 77, 7)
    val AMBER_TINT = Color.rgb(255, 244, 229)
}

internal enum class CellAlign { START, END }

internal data class PdfColumn(val title: String, val weight: Float, val align: CellAlign = CellAlign.START)

internal data class PdfCell(val text: String, val color: Int = PdfColors.TEXT, val bold: Boolean = false)

internal data class SummaryCard(val label: String, val value: String, val accent: Int = PdfColors.BRAND)

internal data class TotalLine(
    val label: String,
    val value: String,
    val emphasis: Boolean = false,
    val color: Int = PdfColors.TEXT
)

internal data class Badge(val text: String, val color: Int, val background: Int)

/** Who the document comes from: the shop when it is set in Settings, otherwise the app brand. */
internal data class BusinessIdentity(val name: String, val contact: String?, val logo: Bitmap?)

internal data class DocumentHeader(
    val business: BusinessIdentity,
    val title: String,
    val details: List<String>,
    val badge: Badge? = null
)

/**
 * Lays out A4 pages with Android's text engine, so Bengali is shaped correctly and kept as real,
 * searchable text. Content runs twice: once to count pages, then to draw with "page X of Y".
 */
internal class PdfWriter private constructor(
    private val document: PdfDocument?,
    private val pageCount: Int,
    private val footerLeft: String,
    private val pageLabel: (Int, Int) -> String
) {
    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val LEFT = 40f
        const val RIGHT = 555f
        const val TOP = 40f
        const val BOTTOM = PAGE_HEIGHT - 60f
        const val CONTENT_WIDTH = RIGHT - LEFT

        fun render(
            output: OutputStream,
            footerLeft: String,
            pageLabel: (page: Int, pages: Int) -> String,
            content: PdfWriter.() -> Unit
        ) {
            val measuring = PdfWriter(null, 0, footerLeft, pageLabel)
            measuring.startPage()
            measuring.content()
            measuring.finishPage()

            val document = PdfDocument()
            try {
                val writer = PdfWriter(document, measuring.pageNumber, footerLeft, pageLabel)
                writer.startPage()
                writer.content()
                writer.finishPage()
                document.writeTo(output)
            } finally {
                document.close()
            }
        }

        /** The app logo, scaled down so the PDF stays small. */
        fun loadLogo(context: Context): Bitmap? = runCatching {
            BitmapFactory.decodeResource(
                context.resources,
                R.drawable.jhotpot_hisab_logo,
                BitmapFactory.Options().apply { inSampleSize = 8 }
            )
        }.getOrNull()
    }

    var y = TOP
        private set
    var pageNumber = 0
        private set

    private var page: PdfDocument.Page? = null
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var onPageBreak: (() -> Unit)? = null

    private fun startPage() {
        pageNumber++
        page = document?.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        y = TOP
    }

    private fun finishPage() {
        drawFooter()
        page?.let { document?.finishPage(it) }
        page = null
    }

    private fun pageBreak() {
        finishPage()
        startPage()
        onPageBreak?.invoke()
    }

    /** Starts a new page unless a block of [height] still fits on this one. */
    fun keep(height: Float) {
        if (y + height > BOTTOM && y > TOP + 1f) pageBreak()
    }

    fun space(height: Float) {
        y += height
    }

    // ---- Text ----------------------------------------------------------------------------------

    fun text(
        value: CharSequence,
        width: Float,
        size: Float,
        bold: Boolean = false,
        color: Int = PdfColors.TEXT,
        align: CellAlign = CellAlign.START,
        maxLines: Int = Int.MAX_VALUE
    ): StaticLayout {
        val paint = paint(size, bold, color)
        val builder = StaticLayout.Builder.obtain(value, 0, value.length, paint, max(1, width.toInt()))
            .setAlignment(if (align == CellAlign.END) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setLineSpacing(0f, 1.08f)
        if (maxLines != Int.MAX_VALUE) builder.setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END)
        // Bengali vowel signs reach above and below Latin text; size lines for them too.
        if (Build.VERSION.SDK_INT >= 28) builder.setUseLineSpacingFromFallbacks(true)
        return builder.build()
    }

    private fun paint(size: Float, bold: Boolean, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        this.color = color
    }

    private fun draw(layout: StaticLayout, x: Float, top: Float) {
        val canvas = page?.canvas ?: return
        canvas.save()
        canvas.translate(x, top)
        layout.draw(canvas)
        canvas.restore()
    }

    fun paragraph(value: String, size: Float = 9.5f, color: Int = PdfColors.MUTED, gapAfter: Float = 8f) {
        val layout = text(value, CONTENT_WIDTH, size, color = color)
        keep(layout.height.toFloat())
        draw(layout, LEFT, y)
        y += layout.height + gapAfter
    }

    /** A heading kept on the same page as the start of what follows it. */
    fun sectionTitle(value: String, keepWithNext: Float = 60f) {
        val layout = text(value, CONTENT_WIDTH, 11.5f, bold = true, color = PdfColors.BRAND_DARK, maxLines = 2)
        keep(layout.height + keepWithNext)
        draw(layout, LEFT, y)
        y += layout.height + 6f
    }

    // ---- Shapes --------------------------------------------------------------------------------

    private fun rect(left: Float, top: Float, right: Float, bottom: Float, color: Int, radius: Float = 0f) {
        val canvas = page?.canvas ?: return
        fill.style = Paint.Style.FILL
        fill.color = color
        if (radius > 0f) canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, fill)
        else canvas.drawRect(left, top, right, bottom, fill)
    }

    private fun outline(left: Float, top: Float, right: Float, bottom: Float, color: Int, width: Float, radius: Float) {
        val canvas = page?.canvas ?: return
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = width
        fill.color = color
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, fill)
        fill.style = Paint.Style.FILL
    }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
        val canvas = page?.canvas ?: return
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = width
        fill.color = color
        canvas.drawLine(x1, y1, x2, y2, fill)
        fill.style = Paint.Style.FILL
    }

    // ---- Blocks --------------------------------------------------------------------------------

    fun header(header: DocumentHeader) {
        val rightWidth = 220f
        val logoSize = 36f
        val logo = header.business.logo
        val textX = if (logo != null) LEFT + logoSize + 10f else LEFT
        val leftWidth = RIGHT - rightWidth - 16f - textX
        val name = text(header.business.name, leftWidth, 15f, bold = true, maxLines = 2)
        val contact = header.business.contact?.let { text(it, leftWidth, 9.5f, color = PdfColors.MUTED, maxLines = 2) }
        val leftHeight = max(if (logo != null) logoSize else 0f, name.height + (contact?.height ?: 0) + 2f)

        val title = text(header.title, rightWidth, 16f, bold = true, color = PdfColors.BRAND_DARK, align = CellAlign.END, maxLines = 2)
        val details = header.details.map { text(it, rightWidth, 9.5f, color = PdfColors.MUTED, align = CellAlign.END, maxLines = 2) }
        val badgePaint = paint(8.5f, true, header.badge?.color ?: 0)
        val badgeText = header.badge?.let { text(it.text, ceil(badgePaint.measureText(it.text)) + 2f, 8.5f, bold = true, color = it.color, maxLines = 1) }
        val badgeHeight = badgeText?.let { it.height + 6f } ?: 0f
        val rightHeight = title.height + details.sumOf { it.height } + if (badgeText != null) badgeHeight + 6f else 0f
        val height = max(leftHeight, rightHeight.toFloat())
        keep(height + 26f)

        if (logo != null) page?.canvas?.drawBitmap(logo, null, RectF(LEFT, y, LEFT + logoSize, y + logoSize), bitmapPaint)
        draw(name, textX, y)
        contact?.let { draw(it, textX, y + name.height + 2f) }

        var rightY = y
        draw(title, RIGHT - rightWidth, rightY)
        rightY += title.height
        details.forEach {
            draw(it, RIGHT - rightWidth, rightY)
            rightY += it.height
        }
        val badge = header.badge
        if (badge != null && badgeText != null) {
            val badgeWidth = badgeText.width + 16f
            val top = rightY + 6f
            rect(RIGHT - badgeWidth, top, RIGHT, top + badgeHeight, badge.background, radius = badgeHeight / 2f)
            draw(badgeText, RIGHT - badgeWidth + 8f, top + 3f)
        }
        y += height + 10f
        line(LEFT, y, RIGHT, y, PdfColors.BRAND, 1.2f)
        y += 16f
    }

    /** A small labelled value, such as who the bill is for. */
    fun labelled(label: String, value: String) {
        val labelLayout = text(label, CONTENT_WIDTH, 8.5f, color = PdfColors.MUTED, maxLines = 1)
        val valueLayout = text(value, CONTENT_WIDTH, 12f, bold = true, maxLines = 3)
        val height = labelLayout.height + valueLayout.height + 2f
        keep(height)
        draw(labelLayout, LEFT, y)
        draw(valueLayout, LEFT, y + labelLayout.height + 2f)
        y += height + 12f
    }

    fun summaryCards(cards: List<SummaryCard>) {
        if (cards.isEmpty()) return
        val gap = 8f
        val width = (CONTENT_WIDTH - gap * (cards.size - 1)) / cards.size
        val inner = width - 22f
        val labels = cards.map { text(it.label, inner, 8.5f, color = PdfColors.MUTED, maxLines = 2) }
        val values = cards.map { fitOneLine(it.value, inner, bold = true, from = 14f) }
        val labelHeight = labels.maxOf { it.height }.toFloat()
        val height = 10f + labelHeight + 4f + values.maxOf { it.height } + 10f
        keep(height)
        cards.forEachIndexed { index, card ->
            val x = LEFT + index * (width + gap)
            rect(x, y, x + width, y + height, PdfColors.CARD, radius = 6f)
            outline(x, y, x + width, y + height, PdfColors.BORDER, 0.8f, 6f)
            rect(x, y + 9f, x + 3f, y + height - 9f, card.accent, radius = 1.5f)
            draw(labels[index], x + 12f, y + 10f)
            draw(values[index], x + 12f, y + 10f + labelHeight + 4f)
        }
        y += height + 10f
    }

    /** Large amounts shrink to stay on one line rather than being cut. */
    private fun fitOneLine(
        value: String,
        width: Float,
        bold: Boolean,
        from: Float,
        color: Int = PdfColors.TEXT,
        align: CellAlign = CellAlign.START
    ): StaticLayout {
        var size = from
        while (size > 8f && paint(size, bold, color).measureText(value) > width) size -= 0.5f
        return text(value, width, size, bold = bold, color = color, align = align, maxLines = 1)
    }

    /**
     * A table that wraps long cells, shades alternate rows, repeats its header on every page and
     * keeps the last row with the totals (and [keepWithEnd] points of what follows).
     */
    fun table(
        columns: List<PdfColumn>,
        rows: List<List<PdfCell>>,
        totals: List<PdfCell>? = null,
        keepWithEnd: Float = 0f
    ) {
        val totalWeight = columns.sumOf { it.weight.toDouble() }.toFloat()
        val widths = columns.map { CONTENT_WIDTH * it.weight / totalWeight }
        val padX = 6f
        val padY = 5f
        fun layouts(cells: List<PdfCell>, size: Float, bold: Boolean, maxLines: Int) = cells.mapIndexed { i, cell ->
            text(cell.text, widths[i] - 2 * padX, size, bold = bold || cell.bold, color = cell.color, align = columns[i].align, maxLines = maxLines)
        }
        fun drawRow(cells: List<StaticLayout>, height: Float, background: Int?) {
            if (background != null) rect(LEFT, y, RIGHT, y + height, background)
            var x = LEFT
            cells.forEachIndexed { i, layout ->
                draw(layout, x + padX, y + padY)
                x += widths[i]
            }
        }
        val headerCells = layouts(columns.map { PdfCell(it.title, PdfColors.BRAND_DARK) }, 8.5f, true, 2)
        val headerHeight = headerCells.maxOf { it.height } + 2 * padY
        fun drawHeader() {
            drawRow(headerCells, headerHeight, PdfColors.BRAND_TINT)
            line(LEFT, y + headerHeight, RIGHT, y + headerHeight, PdfColors.BORDER, 0.8f)
            y += headerHeight
        }
        val totalCells = totals?.let { layouts(it, 9.5f, true, 2) }
        val totalsHeight = totalCells?.let { it.maxOf { cell -> cell.height } + 2 * padY + 2f } ?: 0f

        val firstRow = rows.firstOrNull()?.let { layouts(it, 9f, false, 3).maxOf { cell -> cell.height } + 2 * padY } ?: 0f
        keep(headerHeight + firstRow + if (rows.size <= 1) totalsHeight + keepWithEnd else 0f)
        drawHeader()
        onPageBreak = { drawHeader() }
        rows.forEachIndexed { index, row ->
            val cells = layouts(row, 9f, false, 3)
            val height = cells.maxOf { it.height } + 2 * padY
            val needed = height + if (index == rows.lastIndex) totalsHeight + keepWithEnd else 0f
            if (y + needed > BOTTOM && y > TOP + headerHeight + 1f) pageBreak()
            drawRow(cells, height, if (index % 2 == 1) PdfColors.ZEBRA else null)
            line(LEFT, y + height, RIGHT, y + height, PdfColors.DIVIDER, 0.5f)
            y += height
        }
        if (totalCells != null) {
            if (y + totalsHeight > BOTTOM) pageBreak()
            line(LEFT, y, RIGHT, y, PdfColors.BRAND_DARK, 1f)
            drawRow(totalCells, totalsHeight, PdfColors.BRAND_TINT)
            y += totalsHeight
        }
        onPageBreak = null
        y += 14f
    }

    fun totalsBlockHeight(lines: List<TotalLine>): Float = totalsLayouts(lines).sumOf { (label, value, line) ->
        rowHeight(label, value, line.emphasis).toDouble()
    }.toFloat()

    private fun rowHeight(label: StaticLayout, value: StaticLayout, emphasis: Boolean) =
        max(label.height, value.height) + if (emphasis) 14f else 8f

    private fun totalsLayouts(lines: List<TotalLine>): List<Triple<StaticLayout, StaticLayout, TotalLine>> {
        val blockWidth = 260f
        return lines.map { line ->
            val size = if (line.emphasis) 12f else 10f
            val label = text(line.label, blockWidth * 0.5f - 10f, size, bold = line.emphasis, color = if (line.emphasis) PdfColors.TEXT else PdfColors.MUTED, maxLines = 2)
            val value = fitOneLine(line.value, blockWidth * 0.5f - 10f, bold = true, from = size, color = line.color, align = CellAlign.END)
            Triple(label, value, line)
        }
    }

    /** Right-hand block of bill totals, never split across pages. */
    fun totalsBlock(lines: List<TotalLine>) {
        val blockWidth = 260f
        val left = RIGHT - blockWidth
        val rows = totalsLayouts(lines)
        keep(totalsBlockHeight(lines))
        rows.forEach { (label, value, line) ->
            val height = rowHeight(label, value, line.emphasis)
            if (line.emphasis) {
                rect(left, y + 2f, RIGHT, y + height - 2f, if (line.color == PdfColors.DANGER) PdfColors.DANGER_TINT else PdfColors.BRAND_TINT, radius = 5f)
            }
            val inset = if (line.emphasis) 7f else 4f
            draw(label, left + 10f, y + inset)
            draw(value, RIGHT - 10f - value.width, y + inset)
            if (!line.emphasis) line(left, y + height, RIGHT, y + height, PdfColors.DIVIDER, 0.5f)
            y += height
        }
        y += 12f
    }

    /** Shown in place of a table when there is nothing to list. */
    fun emptyNotice(message: String) {
        val layout = text(message, CONTENT_WIDTH - 40f, 10.5f, color = PdfColors.MUTED, align = CellAlign.START)
        val height = layout.height + 36f
        keep(height)
        rect(LEFT, y, RIGHT, y + height, PdfColors.CARD, radius = 8f)
        outline(LEFT, y, RIGHT, y + height, PdfColors.BORDER, 0.8f, 8f)
        draw(layout, LEFT + 20f, y + 18f)
        y += height + 12f
    }

    private fun drawFooter() {
        if (pageCount == 0 || page == null) return
        val top = PAGE_HEIGHT - 44f
        line(LEFT, top, RIGHT, top, PdfColors.DIVIDER, 0.6f)
        val labelWidth = 120f
        val left = text(footerLeft, CONTENT_WIDTH - labelWidth - 10f, 8f, color = PdfColors.MUTED, maxLines = 1)
        val right = text(pageLabel(pageNumber, pageCount), labelWidth, 8f, color = PdfColors.MUTED, align = CellAlign.END, maxLines = 1)
        draw(left, LEFT, top + 8f)
        draw(right, RIGHT - labelWidth, top + 8f)
    }
}
