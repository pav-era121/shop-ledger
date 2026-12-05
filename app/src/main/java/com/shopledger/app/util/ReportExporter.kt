package com.shopledger.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.shopledger.app.data.ShopSnapshot
import com.shopledger.app.model.ExpenseCategory
import com.shopledger.app.model.ReportPeriod
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun exportCsvAndShare(
        context: Context,
        snap: ShopSnapshot,
        period: ReportPeriod,
        startMs: Long,
        endMs: Long
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "shop_report_${System.currentTimeMillis()}.csv")

        val sales = snap.sales.filter { !it.isVoided && it.createdAt in startMs..endMs }
        val expenses = snap.expenses.filter { it.createdAt in startMs..endMs }

        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel renders Amharic cleanly
        sb.append('\uFEFF')
        sb.appendLine("Section,Date,Title/Customer,Method/Category,Revenue/Qty,Cost/Amount,Profit")
        sales.forEach { s ->
            val date = EthiopianCalendarUtil.formatDateTime(s.createdAt, snap.preferences.calendarMode, snap.preferences.language)
            sb.appendLine("Sale,\"$date\",\"${s.customerLabel.replace("\"", "\"\"")}\",${s.paymentMethod.code},${s.totalAmount},${s.totalCost},${s.grossProfit}")
        }
        expenses.forEach { e ->
            val date = EthiopianCalendarUtil.formatDateTime(e.createdAt, snap.preferences.calendarMode, snap.preferences.language)
            sb.appendLine("Expense,\"$date\",\"${e.title.replace("\"", "\"\"")}\",${e.category.code},0,${e.amount},-${e.amount}")
        }
        sb.appendLine()
        sb.appendLine("Summary,Period,${period.name},,,,")
        sb.appendLine("Total Sales,,,,${sales.sumOf { it.totalAmount }},,")
        sb.appendLine("Total COGS,,,,,${sales.sumOf { it.totalCost }},")
        sb.appendLine("Total Expenses,,,,,${expenses.sumOf { it.amount }},")
        val net = sales.sumOf { it.grossProfit } - expenses.sumOf { it.amount }
        sb.appendLine("Net Profit,,,,,,$net")

        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv")
    }

    fun exportPdfAndShare(
        context: Context,
        snap: ShopSnapshot,
        s: AppStrings,
        period: ReportPeriod,
        startMs: Long,
        endMs: Long
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "shop_report_${System.currentTimeMillis()}.pdf")

        val sales = snap.sales.filter { !it.isVoided && it.createdAt in startMs..endMs }
        val expenses = snap.expenses.filter { it.createdAt in startMs..endMs }

        val totalSales = sales.sumOf { it.totalAmount }
        val totalCogs = sales.sumOf { it.totalCost }
        val grossProfit = totalSales - totalCogs
        val opExpenses = expenses.sumOf { it.amount }
        val netProfit = grossProfit - opExpenses
        val transportExp = expenses.filter { it.category == ExpenseCategory.TRANSPORT }.sumOf { it.amount }
        val otherExp = opExpenses - transportExp

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(14, 59, 38)
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(20, 108, 62)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 34, 30)
            textSize = 12f
        }
        val lang = snap.preferences.language

        var y = 50f
        canvas.drawText("${snap.activeShop.name} · ${snap.activeShop.branchName} — ${s.navReports}", 40f, y, titlePaint)
        y += 22f
        val rangeText = "${EthiopianCalendarUtil.formatDate(startMs, snap.preferences.calendarMode, lang)} - ${EthiopianCalendarUtil.formatDate(endMs, snap.preferences.calendarMode, lang)}"
        canvas.drawText(rangeText, 40f, y, bodyPaint)
        y += 30f

        canvas.drawText(s.sales, 40f, y, headerPaint)
        y += 20f
        canvas.drawText("${s.sales}: ${Formatters.money(totalSales, lang)}", 40f, y, bodyPaint); y += 18f
        canvas.drawText("${s.grossProfit}: ${Formatters.money(grossProfit, lang)}", 40f, y, bodyPaint); y += 18f
        canvas.drawText("${s.netProfit}: ${Formatters.money(netProfit, lang)}", 40f, y, bodyPaint); y += 28f

        canvas.drawText(s.periodExpenses, 40f, y, headerPaint); y += 20f
        canvas.drawText("${s.costOfGoods}: ${Formatters.money(totalCogs, lang)}", 40f, y, bodyPaint); y += 18f
        canvas.drawText("${s.transport}: ${Formatters.money(transportExp, lang)}", 40f, y, bodyPaint); y += 18f
        canvas.drawText("${s.otherExpenses}: ${Formatters.money(otherExp, lang)}", 40f, y, bodyPaint); y += 18f
        canvas.drawText("${s.totalExpenses}: ${Formatters.money(totalCogs + opExpenses, lang)}", 40f, y, bodyPaint); y += 30f

        canvas.drawText(s.recentSales, 40f, y, headerPaint); y += 20f
        sales.take(20).forEach { sale ->
            if (y < 800f) {
                val t = "${EthiopianCalendarUtil.formatTime(sale.createdAt)} | ${sale.customerLabel} | ${sale.paymentMethod.code} | ${Formatters.money(sale.totalAmount, lang)}"
                canvas.drawText(t, 40f, y, bodyPaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        shareFile(context, file, "application/pdf")
    }

    fun shareBackupJson(context: Context, jsonContent: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "shopledger_backup_${System.currentTimeMillis()}.json")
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
