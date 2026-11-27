package com.texcalculator.app.domain.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.texcalculator.app.data.local.CalculationEntity
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.domain.format.MoneyFormatter
import com.texcalculator.engine.model.TaxCalculationOutput
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class PdfReportData(
    val headerTitle: String,
    val metadataLine: String,
    val summaryHeader: String,
    val summaryRows: List<Pair<String, String>>,
    val bracketHeader: String,
    val bracketLines: List<String>,
    val sourceHeader: String,
    val sourceLine: String,
    val disclaimer: String
)

@Singleton
class TaxDocumentExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun exportsDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun buildReportData(
        title: String,
        output: TaxCalculationOutput,
        timestampMillis: Long,
        language: AppLanguage,
        numberStyle: NumberFormatStyle
    ): PdfReportData {
        fun fmt(bd: java.math.BigDecimal) =
            MoneyFormatter.formatAmount(bd, output.currencySymbol, numberStyle, language)

        val countryName = if (language == AppLanguage.BENGALI) output.jurisdictionNameBn else output.jurisdictionNameEn
        val metaLine = "$countryName (${output.jurisdictionCode}) • ${output.assessmentYear} • ${output.ruleVersion} • ${
            MoneyFormatter.formatTimestamp(timestampMillis, language)
        }"
        val summaryTitle = if (language == AppLanguage.BENGALI) "কর হিসাবের সারসংক্ষেপ" else "Tax Summary"
        val rows = listOf(
            (if (language == AppLanguage.BENGALI) "মোট আয় / মূল পরিমাণ" else "Gross Income / Base Amount") to fmt(output.grossAmount),
            (if (language == AppLanguage.BENGALI) "কর অব্যাহতি" else "Statutory Exemptions") to fmt(output.exemptionsAmount),
            (if (language == AppLanguage.BENGALI) "করযোগ্য ভিত্তি" else "Taxable Base") to fmt(output.taxableBase),
            (if (language == AppLanguage.BENGALI) "মোট স্ল্যাব কর" else "Gross Tax") to fmt(output.grossTaxAmount),
            (if (language == AppLanguage.BENGALI) "বিনিয়োগ রেয়াত / ক্রেডিট" else "Credits & Rebates") to fmt(output.taxCreditsAndRebates),
            (if (language == AppLanguage.BENGALI) "সারচার্জ" else "Surcharge") to fmt(output.surchargeAmount),
            (if (language == AppLanguage.BENGALI) "উৎসে ও অগ্রিম কর" else "Tax Already Paid (TDS/Advance)") to fmt(output.taxAlreadyPaid),
            (if (language == AppLanguage.BENGALI) "নিট প্রদেয় কর" else "Final Payable Tax") to fmt(output.finalPayableAmount),
            (if (language == AppLanguage.BENGALI) "মাসিক আনুমানিক কর" else "Monthly Estimate") to fmt(output.monthlyEstimate),
            (if (language == AppLanguage.BENGALI) "কার্যকর কর হার" else "Effective Tax Rate") to MoneyFormatter.formatPercent(output.effectiveTaxRatePercent, language)
        )
        val bracketHeader = if (language == AppLanguage.BENGALI) "স্ল্যাব বিভাজন" else "Bracket Breakdown"
        val bracketLines = output.appliedBrackets.map { b ->
            val bLabel = if (language == AppLanguage.BENGALI) b.labelBn else b.labelEn
            "$bLabel — ${fmt(b.taxableInBracket)} -> ${fmt(b.taxAmount)}"
        }
        val sourceHeader = if (language == AppLanguage.BENGALI) "আইনগত উৎস ও দাবিত্যাগ" else "Official Source & Disclaimer"
        val disclaimer = if (language == AppLanguage.BENGALI) output.disclaimerBn else output.disclaimerEn

        return PdfReportData(
            headerTitle = "TEX Calculator — $title",
            metadataLine = metaLine,
            summaryHeader = summaryTitle,
            summaryRows = rows,
            bracketHeader = bracketHeader,
            bracketLines = bracketLines,
            sourceHeader = sourceHeader,
            sourceLine = "${output.sourceTitle}\n${output.sourceUrl}",
            disclaimer = disclaimer
        )
    }

    fun generatePdfSummary(
        title: String,
        output: TaxCalculationOutput,
        timestampMillis: Long,
        language: AppLanguage,
        numberStyle: NumberFormatStyle
    ): File {
        val report = buildReportData(title, output, timestampMillis, language, numberStyle)
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        val headerBg = Paint().apply { color = Color.parseColor("#0F2744") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99F6E4")
            textSize = 10f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2744")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)
        drawMultiline(canvas, report.headerTitle, titlePaint, margin, 22f, contentWidth)
        drawMultiline(canvas, report.metadataLine, subtitlePaint, margin, 56f, contentWidth)
        y = 116f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
            }
        }

        y += drawMultiline(canvas, report.summaryHeader, sectionPaint, margin, y, contentWidth) + 6f
        report.summaryRows.forEach { (label, value) ->
            ensureSpace(22f)
            drawMultiline(canvas, label, bodyPaint, margin, y, (contentWidth * 0.65).toInt())
            drawMultiline(canvas, value, bodyPaint, margin + contentWidth * 0.65f, y, (contentWidth * 0.35).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
            y += 18f
        }

        if (report.bracketLines.isNotEmpty()) {
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 14f
            y += drawMultiline(canvas, report.bracketHeader, sectionPaint, margin, y, contentWidth) + 6f
            report.bracketLines.forEach { lineText ->
                ensureSpace(24f)
                y += drawMultiline(canvas, lineText, bodyPaint, margin, y, contentWidth) + 4f
            }
        }

        y += 12f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f
        ensureSpace(70f)
        y += drawMultiline(canvas, report.sourceHeader, sectionPaint, margin, y, contentWidth) + 6f
        y += drawMultiline(canvas, report.sourceLine, mutedPaint, margin, y, contentWidth) + 6f
        drawMultiline(canvas, report.disclaimer, mutedPaint, margin, y, contentWidth)

        doc.finishPage(page)
        val file = File(exportsDir(), "tex_summary_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawMultiline(
        canvas: android.graphics.Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    fun generateCsvHistory(records: List<CalculationEntity>): File {
        val file = File(exportsDir(), "tex_history_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("ID,Title,Saved,TaxType,Country,Currency,TaxYear,AssessmentYear,RuleVersion,GrossAmount,TaxableBase,FinalPayable,EffectiveRate%,Timestamp")
        records.forEach { r ->
            val safeTitle = "\"" + r.title.replace("\"", "\"\"") + "\""
            sb.appendLine(
                "${r.id},$safeTitle,${r.isSaved},${r.taxType},${r.jurisdictionCode},${r.currencyCode}," +
                    "${r.taxYear},${r.assessmentYear},${r.ruleVersion},${r.grossAmount},${r.taxableBase}," +
                    "${r.finalPayableAmount},${r.effectiveRatePercent},${r.updatedAtEpochMillis}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun buildTextSummary(
        title: String,
        output: TaxCalculationOutput,
        language: AppLanguage,
        numberStyle: NumberFormatStyle
    ): String {
        fun fmt(bd: java.math.BigDecimal) =
            MoneyFormatter.formatAmount(bd, output.currencySymbol, numberStyle, language)
        val disclaimer = if (language == AppLanguage.BENGALI) output.disclaimerBn else output.disclaimerEn
        return buildString {
            appendLine("TEX Calculator — $title")
            appendLine("${output.jurisdictionCode} | ${output.assessmentYear} | ${output.ruleVersion}")
            appendLine("Taxable Base: ${fmt(output.taxableBase)}")
            appendLine("Final Payable Tax: ${fmt(output.finalPayableAmount)}")
            appendLine("Monthly Estimate: ${fmt(output.monthlyEstimate)}")
            appendLine("Effective Rate: ${MoneyFormatter.formatPercent(output.effectiveTaxRatePercent, language)}")
            appendLine("Source: ${output.sourceTitle} (${output.sourceUrl})")
            appendLine(disclaimer)
        }
    }

    fun shareFile(activityContext: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            activityContext,
            "${activityContext.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activityContext.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun sharePlainText(activityContext: Context, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activityContext.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(activityContext: Context, pdfFile: File, jobName: String) {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Missing destination")
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
