package com.example.dailyzen

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object ExportUtils {

    fun exportAppStatePdf(ctx: Context) = runCatching {
        val json = Prefs.exportAll(ctx)

        val pageWidth = 595  // A4 width in points (approx 8.27in @72dpi)
        val pageHeight = 842 // A4 height in points (11.69in @72dpi)
        val margin = 32

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 18f
            color = Color.BLACK
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
            color = Color.DKGRAY
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 10.5f
            color = Color.BLACK
        }
        val dividerPaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        val doc = PdfDocument()
        var pageNumber = 1
        var y = margin

        fun newPage(): PdfDocument.Page {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = doc.startPage(pageInfo)
            y = margin
            return page
        }

        var page = newPage()
        val c = page.canvas

        // Header
        c.drawText("DailyZen – Export", margin.toFloat(), y.toFloat(), titlePaint); y += 22
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        c.drawText("Generated: $ts", margin.toFloat(), y.toFloat(), subPaint); y += 14
        c.drawLine(margin.toFloat(), y.toFloat(), (pageWidth - margin).toFloat(), y.toFloat(), dividerPaint); y += 12

        val maxWidth = (pageWidth - margin * 2).toFloat()

        // Body: wrap monospaced JSON text
        val text = json
        val staticLayoutMaker = { textBlock: String ->
            // Manual wrapping since StaticLayout is not in framework for normal Java usage here.
            // We'll do simple word-wrap.
            val lines = mutableListOf<String>()
            val words = textBlock.replace("\r", "").split("\n").flatMap { it.split(" ") }
            val sb = StringBuilder()
            for (w in words) {
                val tryLine = if (sb.isEmpty()) w else sb.toString() + " " + w
                if (bodyPaint.measureText(tryLine) > maxWidth) {
                    if (sb.isNotEmpty()) lines += sb.toString()
                    sb.clear()
                    if (bodyPaint.measureText(w) > maxWidth) {
                        // hard cut long tokens
                        var idx = 0
                        while (idx < w.length) {
                            var end = idx + 1
                            while (end <= w.length && bodyPaint.measureText(w.substring(idx, end)) <= maxWidth) end++
                            lines += w.substring(idx, end - 1)
                            idx = end - 1
                        }
                    } else {
                        sb.append(w)
                    }
                } else {
                    if (sb.isNotEmpty()) sb.append(' ')
                    sb.append(w)
                }
            }
            if (sb.isNotEmpty()) lines += sb.toString()
            lines
        }

        val lines = staticLayoutMaker(text)
        val lineHeight = (bodyPaint.fontMetrics.bottom - bodyPaint.fontMetrics.top + 2f).toInt().coerceAtLeast(14)

        for (ln in lines) {
            if (y + lineHeight > pageHeight - margin) {
                doc.finishPage(page)
                pageNumber++
                page = newPage()
            }
            page.canvas.drawText(ln, margin.toFloat(), y.toFloat(), bodyPaint)
            y += lineHeight
        }

        // finish last
        doc.finishPage(page)

        // Output file in cache/exports/
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val name = "dailyzen-export-${SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())}.pdf"
        val file = File(dir, name)
        file.outputStream().use { out -> doc.writeTo(out) }
        doc.close()

        // Content Uri via FileProvider
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    }.getOrThrow()
}
