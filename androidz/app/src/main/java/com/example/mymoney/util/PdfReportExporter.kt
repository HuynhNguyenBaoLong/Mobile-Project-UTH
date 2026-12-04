package com.example.mymoney.util

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.ui.components.CategoryUiHelper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import kotlin.math.abs

data class ReportPdfData(
    val accountLabel: String,
    val selectedMonthTitle: String,
    val selectedMonthKey: String,
    val selectedShort: String,
    val selectedNum: String,
    val prevShort: String,
    val prevNum: String,
    val nextMonthLabel: String,
    val exportDate: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val totalBalance: Double,
    val monthlyBudget: Double,
    val prevMonthExpense: Double,
    val nextMonthTotal: Double,
    val budgetGoals: List<BudgetGoal>,
    val nextMonthGoals: List<BudgetGoal>,
    val insights: List<String>,
    val recommendations: List<Triple<BudgetGoal, Double, Double>>,
    val isUsd: Boolean = false
)

object PdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 44f

    private val COLOR_ORANGE = "#F97316".toColorInt()
    private val COLOR_TEXT_PRIMARY = "#111827".toColorInt()
    private val COLOR_TEXT_SECONDARY = "#6B7280".toColorInt()
    private val COLOR_GREEN = "#16A34A".toColorInt()
    private val COLOR_RED = "#DC2626".toColorInt()
    private val COLOR_SOFT_BG = "#F3F4F6".toColorInt()
    private val COLOR_DIVIDER = "#E5E7EB".toColorInt()

    fun createTempPdfFile(context: Context, data: ReportPdfData): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeMonth = data.selectedMonthKey.replace(Regex("[^0-9A-Za-z_-]"), "_")
        val file = File(reportsDir, "VCN_BaoCao_$safeMonth.pdf")
        FileOutputStream(file).use { out ->
            writeReportPdf(data, out)
        }
        return file
    }

    fun savePdfToDevice(context: Context, data: ReportPdfData): Result<String> {
        return runCatching {
            val safeMonth = data.selectedMonthKey.replace(Regex("[^0-9A-Za-z_-]"), "_")
            val fileName = "VCN_BaoCao_$safeMonth.pdf"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/VCN"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Không thể tạo tệp PDF trong thư mục Downloads")

                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        writeReportPdf(data, out)
                    } ?: throw IllegalStateException("Không thể mở luồng ghi tệp PDF")

                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
                "Đã lưu PDF vào Downloads/VCN/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "reports")
                dir.mkdirs()
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    writeReportPdf(data, out)
                }
                "Đã lưu PDF: ${outFile.name}"
            }
        }
    }

    fun prepareTempPdfFile(context: Context, data: ReportPdfData): Result<File> =
        runCatching { createTempPdfFile(context, data) }

    fun launchSharePdf(context: Context, data: ReportPdfData, pdfFile: File): Result<Unit> {
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, pdfFile)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Báo cáo chi tiêu VCN - ${data.selectedMonthTitle}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Đính kèm báo cáo chi tiêu ${data.selectedMonthTitle} từ ứng dụng VCN."
                )
                clipData = ClipData.newRawUri("Báo cáo VCN", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Chia sẻ báo cáo PDF")
            if (findActivity(context) == null) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun launchPrintPdf(context: Context, data: ReportPdfData, pdfFile: File): Result<Unit> {
        return runCatching {
            val activity = findActivity(context)
            val printContext = activity ?: context
            val printManager = printContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: throw IllegalStateException("Thiết bị không hỗ trợ dịch vụ in")

            val safeMonth = data.selectedMonthKey.replace(Regex("[^0-9A-Za-z_-]"), "_")
            val jobName = "VCN_BaoCao_$safeMonth"
            val adapter = PdfFilePrintAdapter(pdfFile, "$jobName.pdf")
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            printManager.print(jobName, adapter, attributes)
        }
    }

    fun sharePdf(context: Context, data: ReportPdfData): Result<Unit> {
        return runCatching {
            val pdfFile = createTempPdfFile(context, data)
            launchSharePdf(context, data, pdfFile).getOrThrow()
        }
    }

    fun printPdf(context: Context, data: ReportPdfData): Result<Unit> {
        return runCatching {
            val pdfFile = createTempPdfFile(context, data)
            launchPrintPdf(context, data, pdfFile).getOrThrow()
        }
    }

    private fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private fun writeReportPdf(data: ReportPdfData, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            val writer = PdfPageWriter(document)
            writer.drawReport(data)
            writer.finishAll()
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private class PdfPageWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private lateinit var canvas: Canvas
        private var y = 0f

        private val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_ORANGE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 10f
        }
        private val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_SECONDARY
            textSize = 9.5f
        }
        private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_SECONDARY
            textSize = 8.5f
        }
        private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT_PRIMARY
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_SOFT_BG
            style = Paint.Style.FILL
        }
        private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 0.8f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawFooter(pageNumber)
                document.finishPage(it)
            }
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(pageInfo)
            canvas = currentPage!!.canvas
            canvas.drawColor(Color.WHITE)
            y = 40f
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > BOTTOM_LIMIT) {
                startNewPage()
            }
        }

        private fun drawFooter(pageIdx: Int) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_SECONDARY
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 30f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 30f, dividerPaint)
            canvas.drawText(
                "VCN - Báo cáo chi tiêu tự động • Trang $pageIdx",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 16f,
                footerPaint
            )
        }

        fun finishAll() {
            currentPage?.let {
                drawFooter(pageNumber)
                document.finishPage(it)
                currentPage = null
            }
        }

        fun drawReport(data: ReportPdfData) {
            // Header
            canvas.drawText("VCN", MARGIN_X, y, brandPaint)
            val datePaint = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("Ngày xuất: ${data.exportDate}", PAGE_WIDTH - MARGIN_X, y, datePaint)
            y += 24f

            canvas.drawText("BÁO CÁO CHI TIÊU", MARGIN_X, y, titlePaint)
            y += 16f
            canvas.drawText(
                "Tài khoản: ${data.accountLabel} • Kỳ: ${data.selectedMonthTitle}",
                MARGIN_X,
                y,
                subPaint
            )
            y += 14f

            val descLines = wrapText(
                "Báo cáo tổng hợp thu chi cá nhân, mức sử dụng ngân sách theo danh mục và đề xuất tối ưu chi tiêu tháng tiếp theo.",
                subPaint,
                CONTENT_WIDTH
            )
            descLines.forEach { line ->
                canvas.drawText(line, MARGIN_X, y, subPaint)
                y += 12f
            }
            y += 4f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 18f

            // 1. Tổng quan tài chính
            drawSectionTitle("Tổng quan tài chính")
            val overviewBoxHeight = 82f
            ensureSpace(overviewBoxHeight + 12f)
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + overviewBoxHeight),
                8f,
                8f,
                bgPaint
            )
            var boxY = y + 18f
            drawKeyValue("Tổng thu ${data.selectedShort}", CategoryUiHelper.formatVnd(data.totalIncome), COLOR_GREEN, boxY, 12f)
            boxY += 17f
            drawKeyValue("Tổng chi ${data.selectedShort}", CategoryUiHelper.formatVnd(data.totalExpense), COLOR_RED, boxY, 12f)
            boxY += 17f
            drawKeyValue("Số dư hiện tại (tất cả ví)", CategoryUiHelper.formatVnd(data.totalBalance), COLOR_TEXT_PRIMARY, boxY, 12f)
            boxY += 17f
            drawKeyValue("Ngân sách ${data.selectedShort}", CategoryUiHelper.formatVnd(data.monthlyBudget), COLOR_TEXT_PRIMARY, boxY, 12f)
            y += overviewBoxHeight + 16f

            // 2. So sánh chi tiêu
            drawSectionTitle("So sánh chi tiêu")
            val diffPrev = data.totalExpense - data.prevMonthExpense
            val diffPercent = if (data.prevMonthExpense > 0) (diffPrev / data.prevMonthExpense) * 100.0 else 0.0
            val overBudget = data.totalExpense - data.monthlyBudget
            val diffText = if (data.prevMonthExpense <= 0.0) {
                "${if (diffPrev >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(abs(diffPrev))}"
            } else {
                val sign = if (diffPrev >= 0) "+" else "-"
                "$sign${CategoryUiHelper.formatVnd(abs(diffPrev))} ($sign${String.format(Locale.US, "%.1f", abs(diffPercent))}%)"
            }
            ensureSpace(56f)
            drawKeyValue("Chi tiêu ${data.prevShort}", CategoryUiHelper.formatVnd(data.prevMonthExpense), COLOR_TEXT_PRIMARY, y, 0f)
            y += 16f
            drawKeyValue("Chênh lệch so với ${data.prevShort}", diffText, if (diffPrev > 0) COLOR_RED else COLOR_GREEN, y, 0f)
            y += 16f
            drawKeyValue(
                "So với ngân sách",
                if (overBudget > 0) "Vượt ${CategoryUiHelper.formatVnd(overBudget)}" else "Dư ${CategoryUiHelper.formatVnd(-overBudget)}",
                if (overBudget > 0) COLOR_RED else COLOR_GREEN,
                y,
                0f
            )
            y += 20f

            // 3. Phân bổ theo danh mục
            drawSectionTitle("Phân bổ theo danh mục (Đơn vị: ${if (data.isUsd) "USD" else "VND"})")
            val col1X = MARGIN_X + 8f
            val col2X = MARGIN_X + CONTENT_WIDTH * 0.52f
            val col3X = MARGIN_X + CONTENT_WIDTH * 0.76f
            val col4X = PAGE_WIDTH - MARGIN_X - 8f

            ensureSpace(26f)
            canvas.drawRoundRect(
                RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 22f),
                6f,
                6f,
                bgPaint
            )
            val headerRightPaint = Paint(subPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val headerLeftPaint = Paint(subPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Danh mục", col1X, y + 14f, headerLeftPaint)
            canvas.drawText(data.prevNum, col2X, y + 14f, headerRightPaint)
            canvas.drawText(data.selectedNum, col3X, y + 14f, headerRightPaint)
            canvas.drawText("NS", col4X, y + 14f, headerRightPaint)
            y += 28f

            val rightNormalPaint = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
            val rightBoldPaint = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }
            val catMaxWidthPx = (col2X - col1X - 68f).coerceAtLeast(80f)
            val catTextPaint = TextPaint(bodyBoldPaint)

            data.budgetGoals.forEach { g ->
                ensureSpace(32f)
                val used = g.usedAmount ?: 0.0
                val rawTarget = g.targetAmount ?: 0.0
                val hasTarget = rawTarget > 0.0
                val diffCat = if (hasTarget) used - rawTarget else 0.0
                val pctCat = if (hasTarget) (diffCat / rawTarget) * 100.0 else 0.0
                val catLabel = TextUtils.ellipsize(
                    g.categoryName ?: "Khác",
                    catTextPaint,
                    catMaxWidthPx,
                    TextUtils.TruncateAt.END
                ).toString()

                canvas.drawText(catLabel, col1X, y + 10f, bodyBoldPaint)
                canvas.drawText(CategoryUiHelper.formatNumberOnly(g.prevMonthAmount), col2X, y + 10f, rightNormalPaint)
                canvas.drawText(CategoryUiHelper.formatNumberOnly(used), col3X, y + 10f, rightBoldPaint)
                canvas.drawText(if (hasTarget) CategoryUiHelper.formatNumberOnly(rawTarget) else "—", col4X, y + 10f, rightNormalPaint)

                val statusText = when {
                    !hasTarget -> "Chưa đặt hạn mức"
                    diffCat > 0 -> "Vượt ${CategoryUiHelper.formatVnd(diffCat)} (+${String.format(Locale.US, "%.1f", pctCat)}%)"
                    diffCat < 0 -> "Tiết kiệm ${CategoryUiHelper.formatVnd(-diffCat)} (${String.format(Locale.US, "%.1f", pctCat)}%)"
                    else -> "Đạt đúng 100% ngân sách"
                }
                val statusPaint = Paint(smallPaint).apply {
                    color = if (hasTarget && diffCat > 0) COLOR_RED else COLOR_TEXT_SECONDARY
                }
                canvas.drawText(statusText, col1X, y + 22f, statusPaint)
                y += 28f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                y += 4f
            }

            // Tổng cộng
            ensureSpace(24f)
            val totalOrangePaint = Paint(rightBoldPaint).apply { color = COLOR_ORANGE }
            canvas.drawText("Tổng cộng", col1X, y + 12f, bodyBoldPaint)
            canvas.drawText(CategoryUiHelper.formatNumberOnly(data.prevMonthExpense), col2X, y + 12f, rightBoldPaint)
            canvas.drawText(CategoryUiHelper.formatNumberOnly(data.totalExpense), col3X, y + 12f, totalOrangePaint)
            canvas.drawText(CategoryUiHelper.formatNumberOnly(data.monthlyBudget), col4X, y + 12f, rightBoldPaint)
            y += 26f

            // 4. Nhận xét
            if (data.insights.isNotEmpty()) {
                drawSectionTitle("Nhận xét")
                data.insights.forEach { insight ->
                    val lines = wrapText("• $insight", bodyPaint, CONTENT_WIDTH - 6f)
                    ensureSpace(lines.size * 13f + 4f)
                    lines.forEach { line ->
                        canvas.drawText(line, MARGIN_X + 4f, y, bodyPaint)
                        y += 13f
                    }
                    y += 2f
                }
                y += 8f
            }

            // 5. Khuyến nghị tháng sau
            if (data.recommendations.isNotEmpty()) {
                drawSectionTitle("Khuyến nghị ${data.nextMonthLabel}")
                data.recommendations.forEach { (goal, delta, _) ->
                    val actionLabel = when {
                        delta < 0 -> "giảm ${CategoryUiHelper.formatVnd(abs(delta))}"
                        delta > 0 -> "tăng ${CategoryUiHelper.formatVnd(delta)}"
                        else -> "giữ nguyên hạn mức"
                    }
                    val note = goal.recommendationNote ?: "Theo dõi sát chi tiêu định kỳ."
                    val titleLine = "• ${goal.categoryName ?: "Khác"}: $actionLabel"
                    val noteLines = wrapText(note, smallPaint, CONTENT_WIDTH - 14f)
                    ensureSpace(14f + noteLines.size * 11f + 6f)
                    canvas.drawText(titleLine, MARGIN_X + 4f, y, bodyBoldPaint)
                    y += 12f
                    noteLines.forEach { line ->
                        canvas.drawText(line, MARGIN_X + 12f, y, smallPaint)
                        y += 11f
                    }
                    y += 4f
                }
                y += 8f
            }

            // 6. Ngân sách đề xuất tháng sau
            drawSectionTitle("Ngân sách đề xuất ${data.nextMonthLabel}")
            val expectedSaving = (data.totalExpense - data.nextMonthTotal).coerceAtLeast(0.0)
            val netCashFlow = data.totalIncome - data.totalExpense

            data.nextMonthGoals.forEach { g ->
                ensureSpace(16f)
                drawKeyValue(
                    g.categoryName ?: "Khác",
                    CategoryUiHelper.formatVnd(g.targetAmount),
                    COLOR_TEXT_PRIMARY,
                    y,
                    4f
                )
                y += 15f
            }

            ensureSpace(64f)
            y += 2f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 14f
            drawKeyValue("Tổng chi dự kiến", CategoryUiHelper.formatVnd(data.nextMonthTotal), COLOR_ORANGE, y, 4f)
            y += 16f
            drawKeyValue("Tiết kiệm kỳ vọng", CategoryUiHelper.formatVnd(expectedSaving), COLOR_GREEN, y, 4f)
            y += 16f
            drawKeyValue(
                "Dòng tiền ròng ${data.selectedShort}",
                "${if (netCashFlow >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(abs(netCashFlow))}",
                if (netCashFlow >= 0) COLOR_GREEN else COLOR_RED,
                y,
                4f
            )
            y += 16f
        }

        private fun drawSectionTitle(title: String) {
            ensureSpace(64f)
            canvas.drawText(title, MARGIN_X, y, sectionPaint)
            y += 14f
        }

        private fun drawKeyValue(label: String, value: String, valueColor: Int, baselineY: Float, insetX: Float) {
            canvas.drawText(label, MARGIN_X + insetX, baselineY, subPaint)
            valuePaint.color = valueColor
            canvas.drawText(value, PAGE_WIDTH - MARGIN_X - insetX, baselineY, valuePaint)
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return emptyList()
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }
    }

    private class PdfFilePrintAdapter(
        private val pdfFile: File,
        private val documentName: String
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(documentName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback.onWriteCancelled()
                                return
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message ?: "Không thể ghi tài liệu in")
            }
        }
    }
}
