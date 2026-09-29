package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.formatCurrency
import com.example.domain.model.formatDate
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportService {

  fun generateFinancialReportPdf(
    context: Context,
    reportTitle: String,
    userName: String,
    currency: String,
    dateRangeText: String,
    totalIncomePaisa: Long,
    totalExpensePaisa: Long,
    netBalancePaisa: Long,
    transactions: List<TransactionEntity>
  ): File {
    val reportsDir = File(context.cacheDir, "reports")
    if (!reportsDir.exists()) reportsDir.mkdirs()

    val fileName = "HisabKitab_${reportTitle.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
    val pdfFile = File(reportsDir, fileName)

    val document = PdfDocument()
    val pageWidth = 595 // Standard A4 width at 72dpi
    val pageHeight = 842 // Standard A4 height at 72dpi

    val paint = Paint().apply {
      isAntiAlias = true
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = document.startPage(pageInfo)
    var canvas: Canvas = page.canvas

    // Brand Colors
    val emeraldColor = Color.rgb(13, 101, 77)
    val goldColor = Color.rgb(217, 119, 6)
    val lightBgColor = Color.rgb(248, 250, 252)
    val headerRowColor = Color.rgb(226, 232, 240)
    val altRowColor = Color.rgb(241, 245, 249)
    val textDark = Color.rgb(15, 23, 42)
    val textMuted = Color.rgb(100, 116, 139)
    val incomeGreen = Color.rgb(5, 150, 105)
    val expenseRed = Color.rgb(220, 38, 38)

    fun drawHeader() {
      // Header Banner
      paint.color = emeraldColor
      paint.style = Paint.Style.FILL
      canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, paint)

      // Brand Title
      paint.color = Color.WHITE
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      paint.textSize = 22f
      canvas.drawText("HisabKitab", 36f, 40f, paint)

      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      paint.textSize = 10f
      canvas.drawText("Apne Paisay Ka Mukammal Hisab", 36f, 56f, paint)

      // Report Title (Right Aligned)
      paint.textAlign = Paint.Align.RIGHT
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      paint.textSize = 16f
      canvas.drawText(reportTitle, (pageWidth - 36).toFloat(), 40f, paint)

      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      paint.textSize = 9f
      canvas.drawText("Period: $dateRangeText", (pageWidth - 36).toFloat(), 56f, paint)
      paint.textAlign = Paint.Align.LEFT
    }

    fun drawFooter(pageNum: Int) {
      val nowStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
      paint.color = textMuted
      paint.textSize = 8f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      canvas.drawText("Generated on $nowStr for $userName", 36f, pageHeight - 20f, paint)

      paint.textAlign = Paint.Align.RIGHT
      canvas.drawText("Page $pageNum", (pageWidth - 36).toFloat(), pageHeight - 20f, paint)
      paint.textAlign = Paint.Align.LEFT
    }

    drawHeader()

    var y = 115f

    // Summary Card Box
    paint.color = lightBgColor
    paint.style = Paint.Style.FILL
    canvas.drawRoundRect(36f, y, (pageWidth - 36).toFloat(), y + 65f, 8f, 8f, paint)

    paint.color = headerRowColor
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    canvas.drawRoundRect(36f, y, (pageWidth - 36).toFloat(), y + 65f, 8f, 8f, paint)

    paint.style = Paint.Style.FILL

    // Stat 1: Total Income
    paint.color = textMuted
    paint.textSize = 9f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText("TOTAL INCOME", 56f, y + 24f, paint)
    paint.color = incomeGreen
    paint.textSize = 13f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText(formatCurrency(totalIncomePaisa, currency), 56f, y + 46f, paint)

    // Stat 2: Total Expense
    paint.color = textMuted
    paint.textSize = 9f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText("TOTAL EXPENSE", 230f, y + 24f, paint)
    paint.color = expenseRed
    paint.textSize = 13f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText(formatCurrency(totalExpensePaisa, currency), 230f, y + 46f, paint)

    // Stat 3: Net Cash Flow
    paint.color = textMuted
    paint.textSize = 9f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText("NET CASH FLOW", 400f, y + 24f, paint)
    paint.color = if (netBalancePaisa >= 0) emeraldColor else expenseRed
    paint.textSize = 13f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText(formatCurrency(netBalancePaisa, currency), 400f, y + 46f, paint)

    y += 90f

    // Table Header
    val colDateX = 42f
    val colDescX = 120f
    val colCatX = 310f
    val colTypeX = 420f
    val colAmountX = (pageWidth - 42).toFloat()

    paint.color = headerRowColor
    paint.style = Paint.Style.FILL
    canvas.drawRect(36f, y, (pageWidth - 36).toFloat(), y + 24f, paint)

    paint.color = textDark
    paint.textSize = 9f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("DATE", colDateX, y + 16f, paint)
    canvas.drawText("DESCRIPTION", colDescX, y + 16f, paint)
    canvas.drawText("CATEGORY", colCatX, y + 16f, paint)
    canvas.drawText("TYPE", colTypeX, y + 16f, paint)
    paint.textAlign = Paint.Align.RIGHT
    canvas.drawText("AMOUNT", colAmountX, y + 16f, paint)
    paint.textAlign = Paint.Align.LEFT

    y += 24f

    val rowHeight = 22f

    // Draw rows
    transactions.forEachIndexed { index, tx ->
      // Check if page overflow
      if (y + rowHeight > pageHeight - 40f) {
        drawFooter(pageNumber)
        document.finishPage(page)

        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = document.startPage(pageInfo)
        canvas = page.canvas

        drawHeader()
        y = 110f

        // Re-draw Table Header
        paint.color = headerRowColor
        paint.style = Paint.Style.FILL
        canvas.drawRect(36f, y, (pageWidth - 36).toFloat(), y + 24f, paint)

        paint.color = textDark
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DATE", colDateX, y + 16f, paint)
        canvas.drawText("DESCRIPTION", colDescX, y + 16f, paint)
        canvas.drawText("CATEGORY", colCatX, y + 16f, paint)
        canvas.drawText("TYPE", colTypeX, y + 16f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("AMOUNT", colAmountX, y + 16f, paint)
        paint.textAlign = Paint.Align.LEFT

        y += 24f
      }

      // Alternating background
      if (index % 2 == 1) {
        paint.color = altRowColor
        paint.style = Paint.Style.FILL
        canvas.drawRect(36f, y, (pageWidth - 36).toFloat(), y + rowHeight, paint)
      }

      paint.color = textDark
      paint.textSize = 8.5f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

      val dateStr = formatDate(tx.dateMillis, "dd/MM/yy")
      canvas.drawText(dateStr, colDateX, y + 15f, paint)

      val desc = if (tx.description.isNotBlank()) tx.description else tx.category
      val truncatedDesc = if (desc.length > 28) desc.take(26) + ".." else desc
      canvas.drawText(truncatedDesc, colDescX, y + 15f, paint)

      val cat = if (tx.category.length > 18) tx.category.take(16) + ".." else tx.category
      canvas.drawText(cat, colCatX, y + 15f, paint)

      canvas.drawText(tx.type.displayName.take(12), colTypeX, y + 15f, paint)

      // Amount color
      paint.color = when (tx.type) {
        com.example.domain.model.TransactionType.INCOME -> incomeGreen
        com.example.domain.model.TransactionType.EXPENSE -> expenseRed
        else -> emeraldColor
      }
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      paint.textAlign = Paint.Align.RIGHT
      val prefix = if (tx.type == com.example.domain.model.TransactionType.INCOME) "+ " else if (tx.type == com.example.domain.model.TransactionType.EXPENSE) "- " else ""
      canvas.drawText(prefix + formatCurrency(tx.amountPaisa, currency), colAmountX, y + 15f, paint)
      paint.textAlign = Paint.Align.LEFT

      y += rowHeight
    }

    drawFooter(pageNumber)
    document.finishPage(page)

    FileOutputStream(pdfFile).use { out ->
      document.writeTo(out)
    }
    document.close()

    return pdfFile
  }
}
