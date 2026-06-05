package com.fini.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.Subscription
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfExporter @Inject constructor() {

    private val rupeeFmt: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    suspend fun export(
        context: Context,
        summary: AnalyticsSummary,
        subscriptions: List<Subscription>,
    ): Uri = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        drawReport(page.canvas, summary, subscriptions)
        document.finishPage(page)

        val fileName = "fini_report_${SimpleDateFormat("MMyyyy", Locale.getDefault()).format(Date())}.pdf"
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: context.filesDir
        dir.mkdirs()
        val file = File(dir, fileName)
        document.writeTo(FileOutputStream(file))
        document.close()

        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }

    private fun drawReport(canvas: Canvas, summary: AnalyticsSummary, subs: List<Subscription>) {
        var y = 60f
        val leftX = 40f
        val rightX = 555f

        val titlePaint = Paint().apply { textSize = 22f; color = Color.BLACK; isFakeBoldText = true }
        val headerPaint = Paint().apply { textSize = 14f; color = Color.rgb(0, 150, 80); isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 12f; color = Color.DKGRAY }
        val bigNumPaint = Paint().apply { textSize = 16f; color = Color.BLACK; isFakeBoldText = true }
        val subduedPaint = Paint().apply { textSize = 11f; color = Color.GRAY }
        val dividerPaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

        // Header
        canvas.drawText("Fini — Monthly Financial Report", leftX, y, titlePaint)
        y += 20f
        canvas.drawText(monthFmt.format(Date()), leftX, y, subduedPaint)
        y += 24f
        canvas.drawLine(leftX, y, rightX, y, dividerPaint)
        y += 20f

        // Summary
        canvas.drawText("SUMMARY", leftX, y, headerPaint)
        y += 18f
        canvas.drawText("Income:", leftX, y, bodyPaint)
        canvas.drawText(rupeeFmt.format(summary.totalIncome), rightX - bigNumPaint.measureText(rupeeFmt.format(summary.totalIncome)), y, bigNumPaint)
        y += 18f
        canvas.drawText("Expenses:", leftX, y, bodyPaint)
        canvas.drawText(rupeeFmt.format(summary.totalExpenses), rightX - bigNumPaint.measureText(rupeeFmt.format(summary.totalExpenses)), y, bigNumPaint)
        y += 18f
        canvas.drawText("Net Balance:", leftX, y, bodyPaint)
        val netPaint = Paint().apply { textSize = 16f; isFakeBoldText = true; color = if (summary.netBalance >= 0) Color.rgb(76, 175, 80) else Color.RED }
        canvas.drawText(rupeeFmt.format(summary.netBalance), rightX - netPaint.measureText(rupeeFmt.format(summary.netBalance)), y, netPaint)
        y += 18f
        canvas.drawText("Savings Rate:", leftX, y, bodyPaint)
        canvas.drawText("${String.format("%.1f", summary.savingsRate)}%", rightX - bigNumPaint.measureText("${String.format("%.1f", summary.savingsRate)}%"), y, bigNumPaint)
        y += 24f

        canvas.drawLine(leftX, y, rightX, y, dividerPaint)
        y += 20f

        // 50/30/20
        canvas.drawText("50/30/20 RULE", leftX, y, headerPaint)
        y += 18f
        listOf(
            "Needs (50%)" to summary.needsAmount,
            "Wants (30%)" to summary.wantsAmount,
            "Savings (20%)" to summary.savingsAmount,
        ).forEach { (label, amount) ->
            canvas.drawText(label, leftX, y, bodyPaint)
            canvas.drawText(rupeeFmt.format(amount), rightX - bodyPaint.measureText(rupeeFmt.format(amount)), y, bodyPaint)
            y += 18f
        }
        y += 10f

        canvas.drawLine(leftX, y, rightX, y, dividerPaint)
        y += 20f

        // Category breakdown
        canvas.drawText("SPENDING BY CATEGORY", leftX, y, headerPaint)
        y += 18f
        val total = summary.totalExpenses.takeIf { it > 0 } ?: 1.0
        summary.expensesByCategory.entries
            .sortedByDescending { it.value }
            .take(8)
            .forEach { (cat, amount) ->
                val pct = String.format("%.1f", amount / total * 100)
                canvas.drawText("${cat.replaceFirstChar { it.uppercase() }}", leftX, y, bodyPaint)
                canvas.drawText("${rupeeFmt.format(amount)}  ($pct%)", rightX - bodyPaint.measureText("${rupeeFmt.format(amount)}  ($pct%)"), y, bodyPaint)
                y += 18f
                if (y > 720f) return@forEach
            }
        y += 10f

        if (y < 730f) {
            canvas.drawLine(leftX, y, rightX, y, dividerPaint)
            y += 20f

            // Budget
            if (summary.budgetStatuses.isNotEmpty()) {
                canvas.drawText("BUDGET STATUS", leftX, y, headerPaint)
                y += 18f
                summary.budgetStatuses.take(6).forEach { status ->
                    val pct = String.format("%.0f", status.budget.percentUsed * 100)
                    canvas.drawText("${status.category.icon} ${status.category.name}", leftX, y, bodyPaint)
                    canvas.drawText("${rupeeFmt.format(status.budget.spentAmount)} / ${rupeeFmt.format(status.budget.limitAmount)} ($pct%)",
                        rightX - bodyPaint.measureText("${rupeeFmt.format(status.budget.spentAmount)} / ${rupeeFmt.format(status.budget.limitAmount)} ($pct%)"), y, bodyPaint)
                    y += 18f
                    if (y > 780f) return@forEach
                }
            }

            // Subscriptions
            if (subs.isNotEmpty() && y < 760f) {
                y += 10f
                canvas.drawLine(leftX, y, rightX, y, dividerPaint)
                y += 20f
                canvas.drawText("SUBSCRIPTIONS", leftX, y, headerPaint)
                y += 18f
                subs.take(5).forEach { sub ->
                    canvas.drawText("${sub.merchant}", leftX, y, bodyPaint)
                    canvas.drawText(rupeeFmt.format(sub.amount), rightX - bodyPaint.measureText(rupeeFmt.format(sub.amount)), y, bodyPaint)
                    y += 18f
                    if (y > 800f) return@forEach
                }
            }
        }

        // Footer
        val footerPaint = Paint().apply { textSize = 10f; color = Color.GRAY }
        canvas.drawText("Generated by Fini · All data stored locally · ${SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date())}", leftX, 820f, footerPaint)
    }
}
