package com.note.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextPaint
import android.webkit.WebView
import android.webkit.WebViewClient
import com.note.app.model.Note
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NoteExporter {
    fun buildHtmlDocument(
        notes: List<Note>,
        documentTitle: String,
        untitledLabel: String,
        isRtl: Boolean
    ): String {
        val dir = if (isRtl) "rtl" else "ltr"
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val body = notes.joinToString(separator = "\n") { note ->
            val title = escapeHtml(note.title.ifBlank { untitledLabel })
            val date = dateFormat.format(Date(note.updatedAt))
            val tagsHtml = if (note.tags.isNotEmpty()) {
                note.tags.joinToString(" ") { "<span class=\"tag\">#${escapeHtml(it)}</span>" }
            } else {
                ""
            }
            val contentHtml = markdownToSimpleHtml(note.content)
            val checklistHtml = if (note.checklist.isNotEmpty()) {
                val items = note.checklist.joinToString("\n") { item ->
                    val status = if (item.isChecked) "checked" else ""
                    val cls = if (item.isChecked) "done" else ""
                    "<li class=\"$cls\"><input type=\"checkbox\" disabled $status />${escapeHtml(item.text)}</li>"
                }
                "<ul class=\"checklist\">$items</ul>"
            } else {
                ""
            }

            """
            <article class="note">
              <h2>$title</h2>
              <div class="meta">
                <span class="badge">${escapeHtml(note.category.key)}</span>$tagsHtml
                <span class="date" dir="ltr">$date</span>
              </div>
              <div class="content">$contentHtml</div>$checklistHtml
            </article>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html lang="${if (isRtl) "fa" else "en"}" dir="$dir">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>${escapeHtml(documentTitle)}</title>
          <style>
            body {
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Tahoma, sans-serif;
              background: #f6f8fc;
              color: #181c22;
              max-width: 820px;
              margin: 24px auto;
              padding: 0 16px;
              line-height: 1.7;
            }
            .note {
              background: #ffffff;
              border: 1px solid #e2e8f0;
              border-radius: 14px;
              padding: 18px 20px;
              margin-bottom: 18px;
              page-break-inside: avoid;
            }
            h2 { margin: 0 0 8px 0; color: #1e5aa8; }
            .meta {
              display: flex;
              flex-wrap: wrap;
              gap: 8px;
              align-items: center;
              font-size: 12px;
              color: #4f5d75;
              margin-bottom: 12px;
            }
            .badge, .tag {
              background: #e7ecf5;
              padding: 2px 8px;
              border-radius: 8px;
            }
            .date { color: #1e5aa8; }
            pre {
              background: #0f172a;
              color: #e2e8f0;
              padding: 12px;
              border-radius: 10px;
              overflow-x: auto;
              direction: ltr;
              text-align: left;
              font-family: monospace;
            }
            code {
              background: #eef2f7;
              padding: 1px 5px;
              border-radius: 5px;
              direction: ltr;
              unicode-bidi: isolate;
              font-family: monospace;
            }
            .checklist { list-style: none; padding: 0; margin-top: 12px; }
            .checklist li.done { text-decoration: line-through; color: #6b7280; }
          </style>
        </head>
        <body>
          <h1>${escapeHtml(documentTitle)}</h1>$body
        </body>
        </html>
        """.trimIndent()
    }

    fun writeNotesToPdf(
        notes: List<Note>,
        outputStream: OutputStream,
        untitledLabel: String
    ) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val lineHeight = 18f
        var pageNumber = 1
        var y = margin

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 90, 168)
            textSize = 15f
            isFakeBoldText = true
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 100, 120)
            textSize = 10f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 28, 34)
            textSize = 11.5f
        }

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        fun newPage() {
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = margin
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        notes.forEach { note ->
            if (y > pageHeight - 90f) newPage()

            val title = note.title.ifBlank { untitledLabel }
            canvas.drawText(title, margin, y, titlePaint)
            y += lineHeight

            val meta = buildString {
                append(note.category.key)
                append(" | ")
                append(dateFormat.format(Date(note.updatedAt)))
                if (note.tags.isNotEmpty()) {
                    append(" | ")
                    append(note.tags.joinToString(" ") { "#$it" })
                }
            }
            canvas.drawText(meta, margin, y, metaPaint)
            y += lineHeight

            val maxWidth = pageWidth - margin * 2
            val allLines = mutableListOf<String>()
            if (note.content.isNotBlank()) {
                note.content.lines().forEach { rawLine ->
                    allLines.addAll(wrapText(rawLine, bodyPaint, maxWidth))
                }
            }
            if (note.checklist.isNotEmpty()) {
                allLines.add("")
                note.checklist.forEach { item ->
                    val prefix = if (item.isChecked) "[x] " else "[ ] "
                    allLines.addAll(wrapText(prefix + item.text, bodyPaint, maxWidth))
                }
            }

            allLines.forEach { line ->
                if (y > pageHeight - margin) newPage()
                canvas.drawText(line, margin, y, bodyPaint)
                y += lineHeight
            }

            y += 16f
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    fun printNotes(
        context: Context,
        notes: List<Note>,
        documentTitle: String,
        untitledLabel: String,
        isRtl: Boolean
    ) {
        val html = buildHtmlDocument(notes, documentTitle, untitledLabel, isRtl)
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val printAdapter = webView.createPrintDocumentAdapter(documentTitle)
                printManager.print(
                    documentTitle,
                    printAdapter,
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    private fun wrapText(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current$word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    private fun markdownToSimpleHtml(markdown: String): String {
        val lines = markdown.lines()
        val sb = StringBuilder()
        var inCodeBlock = false
        lines.forEach { line ->
            if (line.trim().startsWith("```")) {
                if (inCodeBlock) {
                    sb.append("</code></pre>\n")
                } else {
                    sb.append("<pre><code>")
                }
                inCodeBlock = !inCodeBlock
            } else if (inCodeBlock) {
                sb.append(escapeHtml(line)).append("\n")
            } else {
                var formatted = escapeHtml(line)
                formatted = formatted.replace(Regex("""\*\*(.+?)\*\*"""), "<strong>$1</strong>")
                formatted = formatted.replace(Regex("""\*(.+?)\*"""), "<em>$1</em>")
                formatted = formatted.replace(Regex("""`([^`]+)`"""), "<code>$1</code>")
                when {
                    formatted.startsWith("### ") -> sb.append("<h4>${formatted.removePrefix("### ")}</h4>\n")
                    formatted.startsWith("## ") -> sb.append("<h3>${formatted.removePrefix("## ")}</h3>\n")
                    formatted.startsWith("# ") -> sb.append("<h2>${formatted.removePrefix("# ")}</h2>\n")
                    else -> sb.append("$formatted<br/>\n")
                }
            }
        }
        if (inCodeBlock) sb.append("</code></pre>\n")
        return sb.toString()
    }

    private fun escapeHtml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
