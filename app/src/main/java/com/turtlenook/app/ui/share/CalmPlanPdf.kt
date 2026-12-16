package com.turtlenook.app.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.turtlenook.app.R
import java.io.File

/**
 * Renders the calm plan to an A4 PDF with Android's built-in PdfDocument (no extra libraries),
 * then hands it to the system share sheet. The file is written to the app's private cache and
 * shared through a FileProvider, so no storage permission is needed.
 */
object CalmPlanPdf {
    private const val PAGE_W = 595 // A4 at 72 dpi
    private const val PAGE_H = 842
    private const val MARGIN = 48f

    fun create(context: Context, childName: String, sections: List<PlanSection>): File {
        val appName = context.getString(R.string.app_name)
        val promise = context.getString(R.string.promise)
        val doc = PdfDocument()
        val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 24f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(40, 70, 80) }
        val sub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = Color.rgb(90, 100, 105) }
        val heading = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(40, 70, 80) }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = Color.rgb(30, 35, 38) }
        val width = (PAGE_W - 2 * MARGIN).toInt()

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var y = MARGIN

        fun layout(text: String, paint: TextPaint, indent: Int = 0): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width - indent)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .build()

        fun draw(text: String, paint: TextPaint, indent: Int = 0, after: Float = 6f) {
            val l = layout(text, paint, indent)
            if (y + l.height > PAGE_H - MARGIN - 24) {
                doc.finishPage(page)
                pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
                y = MARGIN
            }
            val c = page.canvas
            c.save()
            c.translate(MARGIN + indent, y)
            l.draw(c)
            c.restore()
            y += l.height + after
        }

        draw("$childName's calm plan", title, after = 4f)
        draw(promise, sub, after = 18f)
        sections.forEach { s ->
            draw(s.heading, heading, after = 6f)
            s.lines.forEach { draw("•  $it", body, indent = 8, after = 4f) }
            y += 10f
        }
        draw(CalmPlanContent.FOOTER, sub, after = 2f)
        draw("Made with $appName", sub)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        // Old exports are removed each time so child data doesn't pile up in the cache.
        dir.listFiles()?.forEach { it.delete() }
        val safeName = childName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "child" }
        val file = File(dir, "${safeName}_calm_plan.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun share(context: Context, file: File, childName: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$childName's calm plan")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share calm plan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
