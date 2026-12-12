package com.example.bosslady.ui.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.bosslady.data.local.InvoiceLineEntity
import com.example.bosslady.data.local.InvoiceWithLines
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.PaymentMode
import com.example.bosslady.domain.ShopProfile
import com.example.bosslady.domain.formatPercent
import com.example.bosslady.domain.formatRupees
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

fun formatWhen(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH))
}

fun shareBill(context: Context, shop: ShopProfile, bill: InvoiceWithLines) {
    val file = writePdf(context, shop, bill)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share bill"))
}

fun printBill(context: Context, shop: ShopProfile, bill: InvoiceWithLines) {
    val width = receiptWidthPoints()
    val height = measureReceipt(shop, bill, width)
    val printManager = context.getSystemService(PrintManager::class.java)
    printManager.print(
        bill.invoice.number,
        BillPrintAdapter(shop, bill, width, height),
        PrintAttributes.Builder()
            .setMediaSize(receiptMediaSize(width, height))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .setResolution(PrintAttributes.Resolution("thermal", "203 dpi", 203, 203))
            .build(),
    )
}

private fun writePdf(context: Context, shop: ShopProfile, bill: InvoiceWithLines): File {
    val width = receiptWidthPoints()
    val height = measureReceipt(shop, bill, width)
    val document = PdfDocument()
    val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
    renderReceipt(page.canvas, shop, bill, width)
    document.finishPage(page)
    val dir = File(context.cacheDir, "bills").apply { mkdirs() }
    val file = File(dir, "${bill.invoice.number}.pdf")
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()
    return file
}

private fun receiptWidthPoints(): Int = (RECEIPT_WIDTH_MM * 72f / 25.4f).roundToInt()

private fun receiptMediaSize(widthPoints: Int, heightPoints: Int): PrintAttributes.MediaSize {
    return PrintAttributes.MediaSize(
        "bosslady_80mm",
        "80 mm receipt",
        pointsToMils(widthPoints),
        pointsToMils(heightPoints),
    )
}

private fun pointsToMils(points: Int): Int = (points * 1000f / 72f).roundToInt()

private fun measureReceipt(shop: ShopProfile, bill: InvoiceWithLines, pageWidth: Int): Int {
    return renderReceipt(canvas = null, shop, bill, pageWidth)
}

private fun renderReceipt(
    canvas: Canvas?,
    shop: ShopProfile,
    bill: InvoiceWithLines,
    pageWidth: Int,
): Int {
    val shopName = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.BLACK
        textAlign = Paint.Align.CENTER
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 9f
        color = android.graphics.Color.BLACK
    }
    val bold = Paint(body).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.BLACK
    }
    val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 8f
        color = android.graphics.Color.BLACK
    }
    val left = PAD
    val right = pageWidth - PAD
    val width = right - left
    val center = pageWidth / 2f
    var y = PAD - shopName.fontMetrics.ascent

    y = drawCentered(canvas, shop.name, shopName, center, y, width)
    y += 2f
    y = drawCentered(canvas, shop.address, body, center, y, width)
    y = drawCentered(canvas, shop.phone, body, center, y, width)
    y = drawRule(canvas, rule, left, right, y + 4f)
    y = drawLeft(canvas, bill.invoice.number, bold, left, y + 2f)
    y = drawLeft(canvas, formatWhen(bill.invoice.createdAt), body, left, y)
    val customer = listOf(bill.invoice.customerName, bill.invoice.customerPhone)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    if (customer.isNotEmpty()) {
        y = drawWrapped(canvas, customer, body, left, y, width)
    }
    y = drawRule(canvas, rule, left, right, y + 2f)
    bill.lines.forEach { line ->
        y = drawItem(canvas, line, bold, body, left, right, y + 1f)
    }
    y = drawRule(canvas, rule, left, right, y + 2f)
    y = drawPair(canvas, "Subtotal", formatRupees(bill.invoice.subtotalPaise), body, left, right, y + 2f)
    if (bill.invoice.discountPaise > 0) {
        val discountLabel = when (bill.invoice.discountKind) {
            DiscountKind.PERCENT -> "Discount ${formatPercent(bill.invoice.discountInput)}"
            else -> "Discount"
        }
        y = drawPair(canvas, discountLabel, formatRupees(bill.invoice.discountPaise), body, left, right, y)
    }
    y = drawPair(canvas, "Total", formatRupees(bill.invoice.totalPaise), totalPaint, left, right, y + 2f)
    val payment = if (bill.invoice.paymentMode == PaymentMode.CASH) "Cash" else "UPI"
    y = drawLeft(canvas, "Payment $payment", body, left, y + 2f)
    y = drawRule(canvas, rule, left, right, y + 2f)
    y = drawCentered(canvas, "Thank you", body, center, y + 2f, width)
    val height = (y + body.fontMetrics.descent + PAD).roundToInt()
    return height.coerceAtLeast(pageWidth + 1)
}

private fun drawItem(
    canvas: Canvas?,
    line: InvoiceLineEntity,
    codePaint: Paint,
    body: Paint,
    left: Float,
    right: Float,
    startY: Float,
): Float {
    val amount = formatRupees(line.lineTotalPaise)
    val detail = "${line.quantity} × ${formatRupees(line.unitPricePaise)}"
    val width = right - left
    val gap = 8f
    val amountWidth = body.measureText(amount)
    val detailWidth = body.measureText(detail)
    val codeWidth = codePaint.measureText(line.code)
    var y = startY
    if (codeWidth + gap + detailWidth + gap + amountWidth <= width) {
        canvas?.drawText(line.code, left, y, codePaint)
        canvas?.drawText(detail, right - amountWidth - gap - detailWidth, y, body)
        canvas?.drawText(amount, right - amountWidth, y, body)
        return y + lineGap(codePaint)
    }
    y = drawWrapped(canvas, line.code, codePaint, left, y, width)
    canvas?.drawText(detail, left, y, body)
    canvas?.drawText(amount, right - amountWidth, y, body)
    return y + lineGap(body)
}

private fun drawPair(
    canvas: Canvas?,
    label: String,
    value: String,
    paint: Paint,
    left: Float,
    right: Float,
    y: Float,
): Float {
    val valueWidth = paint.measureText(value)
    val labelWidth = right - left - valueWidth - 8f
    val labelText = wrap(label, paint, labelWidth.coerceAtLeast(40f)).firstOrNull().orEmpty()
    canvas?.drawText(labelText, left, y, paint)
    canvas?.drawText(value, right - valueWidth, y, paint)
    return y + lineGap(paint)
}

private fun drawLeft(canvas: Canvas?, text: String, paint: Paint, x: Float, y: Float): Float {
    canvas?.drawText(text, x, y, paint)
    return y + lineGap(paint)
}

private fun drawCentered(
    canvas: Canvas?,
    text: String,
    paint: Paint,
    center: Float,
    startY: Float,
    width: Float,
): Float {
    var y = startY
    wrap(text, paint, width).forEach { line ->
        val aligned = Paint(paint).apply { textAlign = Paint.Align.CENTER }
        canvas?.drawText(line, center, y, aligned)
        y += lineGap(paint)
    }
    return y
}

private fun drawWrapped(
    canvas: Canvas?,
    text: String,
    paint: Paint,
    x: Float,
    startY: Float,
    width: Float,
): Float {
    var y = startY
    wrap(text, paint, width).forEach { line ->
        canvas?.drawText(line, x, y, paint)
        y += lineGap(paint)
    }
    return y
}

private fun drawRule(canvas: Canvas?, paint: Paint, left: Float, right: Float, y: Float): Float {
    val dash = "-"
    val count = ((right - left) / paint.measureText(dash)).toInt().coerceAtLeast(8)
    val line = dash.repeat(count)
    canvas?.drawText(line, left, y, paint)
    return y + lineGap(paint)
}

private fun lineGap(paint: Paint): Float {
    return paint.fontMetrics.descent - paint.fontMetrics.ascent + 2f
}

private fun wrap(text: String, paint: Paint, width: Float): List<String> {
    if (text.isBlank()) return emptyList()
    val lines = mutableListOf<String>()
    var line = ""
    fun flush() {
        if (line.isNotEmpty()) {
            lines += line
            line = ""
        }
    }
    text.split(" ").forEach { word ->
        val pieces = if (paint.measureText(word) <= width) listOf(word) else breakWord(word, paint, width)
        pieces.forEach { piece ->
            val candidate = if (line.isEmpty()) piece else "$line $piece"
            if (line.isNotEmpty() && paint.measureText(candidate) > width) {
                flush()
                line = piece
            } else {
                line = candidate
            }
        }
    }
    flush()
    return lines.ifEmpty { listOf(text) }
}

private fun breakWord(word: String, paint: Paint, width: Float): List<String> {
    val parts = mutableListOf<String>()
    var piece = ""
    word.forEach { char ->
        val candidate = piece + char
        if (piece.isNotEmpty() && paint.measureText(candidate) > width) {
            parts += piece
            piece = char.toString()
        } else {
            piece = candidate
        }
    }
    if (piece.isNotEmpty()) parts += piece
    return parts
}

private const val RECEIPT_WIDTH_MM = 80
private const val PAD = 12f

private class BillPrintAdapter(
    private val shop: ShopProfile,
    private val bill: InvoiceWithLines,
    private val pageWidth: Int,
    private val pageHeight: Int,
) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: android.os.CancellationSignal?,
        callback: LayoutResultCallback,
        extras: android.os.Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("${bill.invoice.number}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out android.print.PageRange>,
        destination: android.os.ParcelFileDescriptor,
        cancellationSignal: android.os.CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        renderReceipt(page.canvas, shop, bill, pageWidth)
        document.finishPage(page)
        try {
            FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
            callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
        } catch (error: Exception) {
            callback.onWriteFailed(error.message)
        } finally {
            document.close()
        }
    }
}
