package com.shopledger.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.shopledger.app.data.ExpenseSnapshot
import com.shopledger.app.model.Expense
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun exportCsvAndShare(
        context: Context,
        snap: ExpenseSnapshot,
        s: AppStrings,
        expenses: List<Expense>
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "expenses_${System.currentTimeMillis()}.csv")
        val lang = snap.preferences.language
        val cal = snap.preferences.calendarMode

        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Date,Category,Description,PaymentMethod,FixedMonthly,Amount,Note")
        expenses.forEach { e ->
            val date = EthiopianCalendarUtil.formatDateTime(e.createdAt, cal, lang)
            sb.appendLine(
                "\"$date\",\"${s.categoryLabel(e.categoryCode)}\",\"${e.title.replace("\"", "\"\"")}\",\"${s.paymentLabel(e.paymentMethod)}\",${if (e.isFixedMonthly) "Yes" else "No"},${e.amount},\"${e.note.replace("\"", "\"\"")}\""
            )
        }
        sb.appendLine()
        sb.appendLine("Total,,,,,${expenses.sumOf { it.amount }},")
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv")
    }

    fun exportPdfAndShare(
        context: Context,
        snap: ExpenseSnapshot,
        s: AppStrings,
        expenses: List<Expense>,
        startMs: Long,
        endMs: Long
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "expenses_${System.currentTimeMillis()}.pdf")
        val lang = snap.preferences.language
        val cal = snap.preferences.calendarMode

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply { color = Color.rgb(14, 59, 38); textSize = 20f; isFakeBoldText = true }
        val headerPaint = Paint().apply { color = Color.rgb(20, 108, 62); textSize = 14f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { color = Color.rgb(30, 34, 30); textSize = 11.5f }

        var y = 48f
        canvas.drawText("${s.appTitle} — ${s.navReports}", 40f, y, titlePaint); y += 22f
        canvas.drawText(
            "${EthiopianCalendarUtil.formatDate(startMs, cal, lang)} - ${EthiopianCalendarUtil.formatDate(endMs, cal, lang)}",
            40f, y, bodyPaint
        ); y += 26f
        canvas.drawText("${s.totalExpenses}: ${Formatters.money(expenses.sumOf { it.amount }, lang)}", 40f, y, headerPaint); y += 26f

        canvas.drawText(s.categoryBreakdown, 40f, y, headerPaint); y += 18f
        expenses.groupBy { it.categoryCode }.entries.sortedByDescending { it.value.sumOf { e -> e.amount } }.forEach { (cat, list) ->
            if (y < 780f) {
                canvas.drawText("${s.categoryLabel(cat)}: ${Formatters.money(list.sumOf { it.amount }, lang)}", 40f, y, bodyPaint)
                y += 16f
            }
        }
        y += 14f
        canvas.drawText(s.recentExpenses, 40f, y, headerPaint); y += 18f
        expenses.take(25).forEach { e ->
            if (y < 800f) {
                val line = "${EthiopianCalendarUtil.formatDate(e.createdAt, cal, lang)} | ${s.categoryLabel(e.categoryCode)} | ${e.title} | ${Formatters.money(e.amount, lang)}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 15f
            }
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf")
    }

    fun shareBackupJson(context: Context, jsonContent: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "expenses_backup_${System.currentTimeMillis()}.json")
        file.writeText(jsonContent, Charsets.UTF_8)
        shareFile(context, file, "application/json")
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }
}
