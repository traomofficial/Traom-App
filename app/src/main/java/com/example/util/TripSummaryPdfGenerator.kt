package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.MemberSettlement
import com.example.data.model.Trip
import com.example.data.model.TripExpense
import com.example.ui.components.formatCurrency
import com.example.ui.screens.SuggestedTransfer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a styled, multi-page A4 Final Trip Expense Summary PDF ready to share on WhatsApp.
 */
fun generateTripSummaryPdf(
  context: Context,
  trip: Trip,
  expenses: List<TripExpense>,
  settlements: List<MemberSettlement>,
  transfers: List<SuggestedTransfer>,
): File? =
  runCatching {
    val pageWidth = 595 // A4 width in PostScript points
    val pageHeight = 842 // A4 height in PostScript points
    val marginX = 36f
    val contentWidth = pageWidth - marginX * 2f
    val footerReservedY = pageHeight - 46f

    val document = PdfDocument()
    var pageNumber = 1
    var currentPage = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas: Canvas = currentPage.canvas
    var cursorY = 36f

    val bgDark = Color.rgb(18, 19, 24)
    val goldAccent = Color.rgb(212, 169, 55)
    val goldBg = Color.rgb(252, 247, 232)
    val cardBorder = Color.rgb(226, 229, 236)
    val rowAltBg = Color.rgb(248, 249, 252)
    val inkPrimary = Color.rgb(24, 27, 34)
    val inkSecondary = Color.rgb(98, 106, 120)
    val greenPositive = Color.rgb(24, 134, 75)
    val redNegative = Color.rgb(196, 48, 43)

    val paintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val paintStroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = cardBorder
      }
    val paintBrand =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldAccent
        textSize = 11f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.14f
      }
    val paintHeroTitle =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 21f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintHeroSub =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(212, 217, 226)
        textSize = 11f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintSection =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 13.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintBody =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintBodyBold =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val paintMuted =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val paintRightBold =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }

    fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
      if (paint.measureText(text) <= maxWidth) return text
      val ellipsis = "…"
      var end = text.length
      while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
        end--
      }
      return text.substring(0, end.coerceAtLeast(1)) + ellipsis
    }

    fun drawFooter(c: Canvas, pageNum: Int) {
      paintStroke.color = cardBorder
      c.drawLine(marginX, pageHeight - 36f, pageWidth - marginX, pageHeight - 36f, paintStroke)
      paintMuted.textAlign = Paint.Align.LEFT
      c.drawText("TRAOM • Shared Wallet Final Summary", marginX, pageHeight - 20f, paintMuted)
      paintMuted.textAlign = Paint.Align.RIGHT
      c.drawText("Page $pageNum", pageWidth - marginX, pageHeight - 20f, paintMuted)
      paintMuted.textAlign = Paint.Align.LEFT
    }

    fun ensureSpace(requiredHeight: Float) {
      if (cursorY + requiredHeight <= footerReservedY) return
      drawFooter(canvas, pageNumber)
      document.finishPage(currentPage)
      pageNumber += 1
      currentPage = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      canvas = currentPage.canvas
      cursorY = 40f
    }

    val totalSpent = expenses.sumOf { it.amount }
    val memberCount = trip.memberUids.size.coerceAtLeast(settlements.size).coerceAtLeast(1)
    val avgPerPerson = totalSpent / memberCount
    val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

    // 1. Luxury Dark Header Banner
    val headerRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 94f)
    paintFill.color = bgDark
    canvas.drawRoundRect(headerRect, 14f, 14f, paintFill)
    // Gold left accent bar inside header
    paintFill.color = goldAccent
    canvas.drawRoundRect(RectF(marginX, cursorY, marginX + 6f, cursorY + 94f), 3f, 3f, paintFill)

    canvas.drawText("TRAOM  •  FINAL EXPENSE SUMMARY", marginX + 20f, cursorY + 26f, paintBrand)
    canvas.drawText(
      truncateText(trip.name.ifBlank { "Group Trip" }, paintHeroTitle, contentWidth - 40f),
      marginX + 20f,
      cursorY + 54f,
      paintHeroTitle,
    )
    val dateRange =
      if (trip.startDate.isNotBlank() && trip.endDate.isNotBlank()) {
        " • ${trip.startDate} – ${trip.endDate}"
      } else {
        ""
      }
    val subLine =
      buildString {
        if (trip.destination.isNotBlank()) append(trip.destination)
        append(dateRange)
        if (isNotEmpty()) append(" • ")
        append("Generated $generatedDate")
      }
    canvas.drawText(
      truncateText(subLine, paintHeroSub, contentWidth - 40f),
      marginX + 20f,
      cursorY + 76f,
      paintHeroSub,
    )
    cursorY += 110f

    // 2. KPI Summary Cards Row (Total Spend, Bills, Crew, Avg / Person)
    val kpis =
      listOf(
        "TOTAL SPEND" to formatCurrency(totalSpent, trip.currency),
        "TOTAL BILLS" to "${expenses.size}",
        "CREW SIZE" to "$memberCount",
        "AVG / PERSON" to formatCurrency(avgPerPerson, trip.currency),
      )
    val gap = 10f
    val kpiW = (contentWidth - gap * 3f) / 4f
    val kpiH = 54f
    val paintKpiLabel =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.06f
      }
    val paintKpiValue =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 13.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    kpis.forEachIndexed { idx, (label, value) ->
      val left = marginX + idx * (kpiW + gap)
      val rect = RectF(left, cursorY, left + kpiW, cursorY + kpiH)
      paintFill.color = if (idx == 0) goldBg else rowAltBg
      canvas.drawRoundRect(rect, 10f, 10f, paintFill)
      paintStroke.color = if (idx == 0) goldAccent else cardBorder
      canvas.drawRoundRect(rect, 10f, 10f, paintStroke)
      canvas.drawText(label, left + 10f, cursorY + 20f, paintKpiLabel)
      canvas.drawText(truncateText(value, paintKpiValue, kpiW - 20f), left + 10f, cursorY + 41f, paintKpiValue)
    }
    cursorY += kpiH + 22f

    // 3. Who Pays Whom (Simplified Settlements)
    ensureSpace(52f)
    canvas.drawText("Who Pays Whom (Simplified Settlements)", marginX, cursorY, paintSection)
    cursorY += 10f
    paintStroke.color = goldAccent
    canvas.drawLine(marginX, cursorY, marginX + 120f, cursorY, paintStroke)
    cursorY += 14f

    if (transfers.isEmpty()) {
      ensureSpace(34f)
      val settledRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 30f)
      paintFill.color = Color.rgb(236, 250, 242)
      canvas.drawRoundRect(settledRect, 8f, 8f, paintFill)
      paintBodyBold.color = greenPositive
      canvas.drawText("All crew balances are settled — no pending transfers.", marginX + 12f, cursorY + 19f, paintBodyBold)
      paintBodyBold.color = inkPrimary
      cursorY += 42f
    } else {
      transfers.forEachIndexed { idx, transfer ->
        val rowH = if (transfer.toUpiId.isNotBlank()) 38f else 28f
        ensureSpace(rowH + 6f)
        val rect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + rowH)
        paintFill.color = if (idx % 2 == 0) rowAltBg else Color.WHITE
        canvas.drawRoundRect(rect, 8f, 8f, paintFill)
        paintStroke.color = cardBorder
        canvas.drawRoundRect(rect, 8f, 8f, paintStroke)

        val transferLabel = "${transfer.fromName}  ->  ${transfer.toName}"
        canvas.drawText(
          truncateText(transferLabel, paintBodyBold, contentWidth - 130f),
          marginX + 12f,
          cursorY + 18f,
          paintBodyBold,
        )
        if (transfer.toUpiId.isNotBlank()) {
          canvas.drawText(
            truncateText("UPI: ${transfer.toUpiId}", paintMuted, contentWidth - 130f),
            marginX + 12f,
            cursorY + 31f,
            paintMuted,
          )
        }
        paintRightBold.color = redNegative
        canvas.drawText(
          formatCurrency(transfer.amount, trip.currency),
          marginX + contentWidth - 12f,
          cursorY + (rowH / 2f) + 4f,
          paintRightBold,
        )
        paintRightBold.color = inkPrimary
        cursorY += rowH + 6f
      }
      cursorY += 12f
    }

    // 4. Crew Net Balances
    if (settlements.isNotEmpty()) {
      ensureSpace(58f)
      canvas.drawText("Crew Net Balances", marginX, cursorY, paintSection)
      cursorY += 10f
      paintStroke.color = goldAccent
      canvas.drawLine(marginX, cursorY, marginX + 90f, cursorY, paintStroke)
      cursorY += 12f

      // Table Header
      val thRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 24f)
      paintFill.color = bgDark
      canvas.drawRoundRect(thRect, 6f, 6f, paintFill)
      val paintTh =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 9.5f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
      val paintThRight =
        Paint(paintTh).apply { textAlign = Paint.Align.RIGHT }
      canvas.drawText("MEMBER", marginX + 10f, cursorY + 15.5f, paintTh)
      canvas.drawText("PAID", marginX + contentWidth - 175f, cursorY + 15.5f, paintThRight)
      canvas.drawText("SHARE", marginX + contentWidth - 95f, cursorY + 15.5f, paintThRight)
      canvas.drawText("NET STATUS", marginX + contentWidth - 10f, cursorY + 15.5f, paintThRight)
      cursorY += 28f

      settlements.forEachIndexed { idx, member ->
        ensureSpace(26f)
        val rowRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 24f)
        paintFill.color = if (idx % 2 == 0) rowAltBg else Color.WHITE
        canvas.drawRect(rowRect, paintFill)

        val memberPaid = expenses.filter { it.paidByUid == member.uid }.sumOf { it.amount }
        val memberShare =
          expenses
            .filter { exp -> exp.splitAmongUids.contains(member.uid) }
            .sumOf { exp -> exp.amount / exp.splitAmongUids.size.coerceAtLeast(1) }

        canvas.drawText(
          truncateText(member.name, paintBodyBold, contentWidth - 260f),
          marginX + 10f,
          cursorY + 15.5f,
          paintBodyBold,
        )
        paintRightBold.color = inkSecondary
        canvas.drawText(formatCurrency(memberPaid, trip.currency), marginX + contentWidth - 175f, cursorY + 15.5f, paintRightBold)
        canvas.drawText(formatCurrency(memberShare, trip.currency), marginX + contentWidth - 95f, cursorY + 15.5f, paintRightBold)

        val (statusText, statusColor) =
          when {
            member.netBalance > 0.5 -> "+${formatCurrency(member.netBalance, trip.currency)}" to greenPositive
            member.netBalance < -0.5 -> "-${formatCurrency(-member.netBalance, trip.currency)}" to redNegative
            else -> "Settled" to inkSecondary
          }
        paintRightBold.color = statusColor
        canvas.drawText(statusText, marginX + contentWidth - 10f, cursorY + 15.5f, paintRightBold)
        paintRightBold.color = inkPrimary
        cursorY += 24f
      }
      cursorY += 18f
    }

    // 5. Itemized Bills Breakdown
    if (expenses.isNotEmpty()) {
      ensureSpace(64f)
      canvas.drawText("Bills Breakdown (${expenses.size})", marginX, cursorY, paintSection)
      cursorY += 10f
      paintStroke.color = goldAccent
      canvas.drawLine(marginX, cursorY, marginX + 95f, cursorY, paintStroke)
      cursorY += 12f

      val thRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + 24f)
      paintFill.color = bgDark
      canvas.drawRoundRect(thRect, 6f, 6f, paintFill)
      val paintTh =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 9.5f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
      val paintThRight = Paint(paintTh).apply { textAlign = Paint.Align.RIGHT }
      canvas.drawText("EXPENSE & CATEGORY", marginX + 10f, cursorY + 15.5f, paintTh)
      canvas.drawText("PAID BY", marginX + 270f, cursorY + 15.5f, paintTh)
      canvas.drawText("SPLIT", marginX + 405f, cursorY + 15.5f, paintTh)
      canvas.drawText("AMOUNT", marginX + contentWidth - 10f, cursorY + 15.5f, paintThRight)
      cursorY += 28f

      expenses.forEachIndexed { idx, expense ->
        ensureSpace(32f)
        val rowH = 30f
        val rowRect = RectF(marginX, cursorY, marginX + contentWidth, cursorY + rowH)
        paintFill.color = if (idx % 2 == 0) rowAltBg else Color.WHITE
        canvas.drawRect(rowRect, paintFill)

        canvas.drawText(
          truncateText(expense.title.ifBlank { "Trip Expense" }, paintBodyBold, 245f),
          marginX + 10f,
          cursorY + 13f,
          paintBodyBold,
        )
        canvas.drawText(
          truncateText(expense.category.ifBlank { "General" }, paintMuted, 245f),
          marginX + 10f,
          cursorY + 25f,
          paintMuted,
        )
        canvas.drawText(
          truncateText(expense.paidByName.ifBlank { "Crew Member" }, paintBody, 125f),
          marginX + 270f,
          cursorY + 18f,
          paintBody,
        )
        val splitCount = expense.splitAmongUids.size.coerceAtLeast(1)
        canvas.drawText("${splitCount}x", marginX + 405f, cursorY + 18f, paintMuted)
        paintRightBold.color = inkPrimary
        canvas.drawText(
          formatCurrency(expense.amount, expense.currency),
          marginX + contentWidth - 10f,
          cursorY + 18f,
          paintRightBold,
        )
        cursorY += rowH
      }
    }

    drawFooter(canvas, pageNumber)
    document.finishPage(currentPage)

    val pdfDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
    val safeName =
      trip.name
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "trip" }
        .take(28)
    val outFile = File(pdfDir, "traom_${safeName}_final_summary.pdf")
    FileOutputStream(outFile).use { stream ->
      document.writeTo(stream)
    }
    document.close()
    outFile.takeIf { it.exists() && it.length() > 0L }
  }.getOrNull()

/**
 * Generates and launches the Android share sheet for the Final Trip Summary PDF (WhatsApp-ready).
 */
fun shareTripSummaryPdfFile(
  context: Context,
  pdfFile: File,
  tripName: String,
  destination: String,
  totalFormatted: String,
): Boolean =
  runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val caption =
      buildString {
        append("TRAOM Final Trip Expense Summary — $tripName")
        if (destination.isNotBlank()) append(" ($destination)")
        append("\nTotal Spend: $totalFormatted")
      }
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "TRAOM Final Trip Summary — $tripName")
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri("TRAOM Final Trip Summary", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser =
      Intent.createChooser(sendIntent, "Share Final Summary PDF").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }
    context.startActivity(chooser)
    true
  }.getOrDefault(false)
