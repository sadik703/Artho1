package com.example.core.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.CategoryBreakdownItem
import com.example.domain.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PdfStatementExporter {

    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val COLOR_EMERALD = Color.rgb(17, 61, 49)
    private val COLOR_EMERALD_SOFT = Color.rgb(232, 243, 239)
    private val COLOR_GOLD = Color.rgb(212, 180, 106)
    private val COLOR_TEXT_DARK = Color.rgb(22, 32, 29)
    private val COLOR_TEXT_MUTED = Color.rgb(100, 114, 109)
    private val COLOR_EXPENSE = Color.rgb(166, 64, 47)
    private val COLOR_ROW_ALT = Color.rgb(246, 248, 247)
    private val COLOR_DIVIDER = Color.rgb(224, 230, 227)

    fun generateMonthlyStatementPdf(
        context: Context,
        year: Int,
        monthZeroBased: Int,
        incomeMinor: Long,
        expenseMinor: Long,
        expenseBreakdown: List<CategoryBreakdownItem>,
        transactions: List<TransactionEntity>,
        categoriesById: Map<String, CategoryEntity>,
        categoryLabelResolver: (CategoryEntity?) -> String
    ): File {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val rowDateFormat = SimpleDateFormat("dd MMM", Locale.US)

        val pdf = PdfDocument()
        val pages = mutableListOf<PdfDocument.Page>()

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawFooter(targetCanvas: Canvas, number: Int) {
            val linePaint = Paint().apply {
                color = COLOR_DIVIDER
                strokeWidth = 0.8f
            }
            targetCanvas.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, linePaint)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            targetCanvas.drawText("Artho Monthly Statement · $monthTitle", MARGIN, PAGE_HEIGHT - 20f, footerPaint)
            val pageText = "Page $number"
            val tw = footerPaint.measureText(pageText)
            targetCanvas.drawText(pageText, PAGE_WIDTH - MARGIN - tw, PAGE_HEIGHT - 20f, footerPaint)
        }

        fun finishCurrentAndStartNewPage() {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)
            pages.add(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas

            // Slim continuation header
            val barPaint = Paint().apply { color = COLOR_EMERALD }
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, barPaint)
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("ARTHO  ·  $monthTitle (continued)", MARGIN, 27f, titlePaint)
            y = 68f
        }

        // Page 1 Header Banner
        val headerPaint = Paint().apply { color = COLOR_EMERALD }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, headerPaint)
        val accentPaint = Paint().apply { color = COLOR_GOLD }
        canvas.drawRect(0f, 108f, PAGE_WIDTH.toFloat(), 112f, accentPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("ARTHO", MARGIN, 46f, brandPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 232, 224)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Monthly Financial Statement", MARGIN, 68f, subPaint)

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_GOLD
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mWidth = monthPaint.measureText(monthTitle)
        canvas.drawText(monthTitle, PAGE_WIDTH - MARGIN - mWidth, 48f, monthPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 232, 224)
            textSize = 9f
        }
        val genLabel = "Generated: $generatedAt"
        canvas.drawText(genLabel, PAGE_WIDTH - MARGIN - datePaint.measureText(genLabel), 68f, datePaint)

        val countLabel = "${transactions.size} ${if (transactions.size == 1) "transaction" else "transactions"}"
        canvas.drawText(countLabel, MARGIN, 90f, datePaint)

        y = 136f

        // 3 KPI Summary Boxes
        val netMinor = incomeMinor - expenseMinor
        val boxGap = 12f
        val boxW = (CONTENT_WIDTH - boxGap * 2) / 3f
        val boxH = 68f
        val kpis = listOf(
            Triple("TOTAL INCOME", formatPdfMoney(incomeMinor, "+"), COLOR_EMERALD),
            Triple("TOTAL EXPENSES", formatPdfMoney(expenseMinor, "-"), COLOR_EXPENSE),
            Triple(
                "NET CASH FLOW",
                formatPdfMoney(netMinor, if (netMinor > 0L) "+" else if (netMinor < 0L) "-" else ""),
                if (netMinor >= 0L) COLOR_EMERALD else COLOR_EXPENSE
            )
        )
        val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT }
        val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 8.5f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        kpis.forEachIndexed { idx, (label, value, valueColor) ->
            val left = MARGIN + idx * (boxW + boxGap)
            val rect = RectF(left, y, left + boxW, y + boxH)
            canvas.drawRoundRect(rect, 10f, 10f, boxBgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, boxBorderPaint)
            canvas.drawText(label, left + 12f, y + 24f, kpiLabelPaint)
            kpiValuePaint.color = valueColor
            canvas.drawText(truncateToWidth(value, kpiValuePaint, boxW - 24f), left + 12f, y + 48f, kpiValuePaint)
        }

        y += boxH + 26f

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_DARK
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_MUTED
            textSize = 9f
        }

        // Top Spending Categories Breakdown
        if (expenseBreakdown.isNotEmpty()) {
            canvas.drawText("Spending by Category", MARGIN, y, sectionPaint)
            y += 14f

            val topCats = expenseBreakdown.take(8)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD_SOFT }
            val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_EMERALD }
            val maxBarW = 190f
            val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_DARK
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            topCats.forEach { item ->
                if (y > PAGE_HEIGHT - 80f) finishCurrentAndStartNewPage()
                val catEntity = categoriesById[item.categoryId]
                val label = safeAsciiLabel(categoryLabelResolver(catEntity), catEntity?.nameKey ?: "Category")
                val pct = item.percentage.coerceIn(0f, 100f)
                val barLeft = MARGIN + 150f
                val trackRect = RectF(barLeft, y + 3f, barLeft + maxBarW, y + 11f)
                val fillW = (maxBarW * (pct / 100f)).coerceAtLeast(3f)
                val fillRect = RectF(barLeft, y + 3f, barLeft + fillW, y + 11f)

                canvas.drawText(truncateToWidth(label, bodyPaint, 140f), MARGIN, y + 10.5f, bodyPaint)
                canvas.drawRoundRect(trackRect, 4f, 4f, trackPaint)
                canvas.drawRoundRect(fillRect, 4f, 4f, barFillPaint)

                val pctText = String.format(Locale.US, "%.0f%%", pct)
                canvas.drawText(pctText, barLeft + maxBarW + 10f, y + 10.5f, mutedPaint)

                val amtText = formatPdfMoney(item.totalMinor, "")
                canvas.drawText(amtText, PAGE_WIDTH - MARGIN - amtPaint.measureText(amtText), y + 10.5f, amtPaint)
                y += 20f
            }

            y += 16f
        }

        // Transactions Ledger Table
        if (y > PAGE_HEIGHT - 120f) finishCurrentAndStartNewPage()
        canvas.drawText("Transactions (${transactions.size})", MARGIN, y, sectionPaint)
        y += 12f

        val colDateX = MARGIN + 6f
        val colCatX = MARGIN + 66f
        val colNoteX = MARGIN + 178f
        val colAmtRight = PAGE_WIDTH - MARGIN - 6f

        fun drawTableHeader() {
            val thBg = Paint().apply { color = COLOR_EMERALD_SOFT }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, thBg)
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_EMERALD
                textSize = 8.5f
                letterSpacing = 0.04f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("DATE", colDateX, y + 14.5f, thPaint)
            canvas.drawText("CATEGORY", colCatX, y + 14.5f, thPaint)
            canvas.drawText("NOTE", colNoteX, y + 14.5f, thPaint)
            val amtHdr = "AMOUNT"
            canvas.drawText(amtHdr, colAmtRight - thPaint.measureText(amtHdr), y + 14.5f, thPaint)
            y += 24f
        }

        drawTableHeader()

        if (transactions.isEmpty()) {
            canvas.drawText("No transactions recorded for this month.", colDateX, y + 18f, mutedPaint)
            y += 30f
        } else {
            val altPaint = Paint().apply { color = COLOR_ROW_ALT }
            val dividerPaint = Paint().apply {
                color = COLOR_DIVIDER
                strokeWidth = 0.5f
            }
            val rowAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            transactions.sortedBy { it.transactionDateMillis }.forEachIndexed { idx, tx ->
                if (y + 22f > PAGE_HEIGHT - 52f) {
                    finishCurrentAndStartNewPage()
                    drawTableHeader()
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, altPaint)
                }
                val dateText = rowDateFormat.format(Date(tx.transactionDateMillis))
                val catEntity = categoriesById[tx.categoryId]
                val catText = safeAsciiLabel(categoryLabelResolver(catEntity), catEntity?.nameKey ?: "Other")
                val noteText = tx.note.ifBlank { "—" }
                val isIncome = tx.type == TransactionType.INCOME.name
                val amtText = formatPdfMoney(tx.amountMinor, if (isIncome) "+" else "-")

                canvas.drawText(dateText, colDateX, y + 13.5f, bodyPaint)
                canvas.drawText(truncateToWidth(catText, bodyPaint, 104f), colCatX, y + 13.5f, bodyPaint)
                canvas.drawText(truncateToWidth(noteText, mutedPaint, 220f), colNoteX, y + 13.5f, mutedPaint)
                rowAmtPaint.color = if (isIncome) COLOR_EMERALD else COLOR_EXPENSE
                canvas.drawText(amtText, colAmtRight - rowAmtPaint.measureText(amtText), y + 13.5f, rowAmtPaint)
                canvas.drawLine(MARGIN, y + 20f, PAGE_WIDTH - MARGIN, y + 20f, dividerPaint)
                y += 20f
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = String.format(Locale.US, "artho_statement_%04d_%02d.pdf", year, monthZeroBased + 1)
        val outFile = File(exportsDir, fileName)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }

    private fun formatPdfMoney(amountMinor: Long, sign: String): String {
        val absMajor = kotlin.math.abs(amountMinor) / 100.0
        val df = DecimalFormat("#,##0.##")
        val formatted = df.format(absMajor)
        val prefix = if (sign.isNotEmpty() && amountMinor != 0L) sign else ""
        return "${prefix}BDT $formatted"
    }

    private fun safeAsciiLabel(resolved: String, fallbackKey: String): String {
        val hasNonLatin = resolved.any { it.code > 0x024F }
        return if (hasNonLatin && fallbackKey.isNotBlank()) {
            fallbackKey.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
        } else {
            resolved
        }
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "...") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "..."
    }
}
