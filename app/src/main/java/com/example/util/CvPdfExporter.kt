package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CvTemplateStyle
import com.example.data.model.Resume
import java.io.File
import java.io.FileOutputStream

object CvPdfExporter {

    fun exportAndShareResume(context: Context, resume: Resume): Result<Intent> {
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val template = resume.templateEnum()
            val accentColor = when (template) {
                CvTemplateStyle.EXECUTIVE -> Color.parseColor("#102A43")
                CvTemplateStyle.MODERN_TEAL -> Color.parseColor("#0F766E")
                CvTemplateStyle.MINIMAL -> Color.parseColor("#1E293B")
                CvTemplateStyle.CREATIVE_ACCENT -> Color.parseColor("#4338CA")
                CvTemplateStyle.ACADEMIC_CLASSIC -> Color.parseColor("#1E3A5F")
            }

            val isClassicSerif = template == CvTemplateStyle.ACADEMIC_CLASSIC
            val fontFamily = if (isClassicSerif) Typeface.SERIF else Typeface.SANS_SERIF

            val headerPaint = Paint().apply {
                color = accentColor
                style = Paint.Style.FILL
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(fontFamily, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 11f
                typeface = Typeface.create(fontFamily, Typeface.NORMAL)
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = accentColor
                textSize = 13f
                typeface = Typeface.create(fontFamily, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
                typeface = Typeface.create(fontFamily, Typeface.NORMAL)
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            if (template == CvTemplateStyle.MINIMAL || isClassicSerif) {
                titlePaint.color = accentColor
                subHeaderPaint.color = Color.parseColor("#475569")
                if (isClassicSerif) {
                    canvas.drawLine(40f, 104f, 555f, 104f, headerPaint.apply { strokeWidth = 2f })
                }
            } else {
                canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)
                if (template == CvTemplateStyle.CREATIVE_ACCENT) {
                    canvas.drawRect(0f, 0f, 10f, 842f, headerPaint)
                }
            }

            canvas.drawText(resume.fullName.ifBlank { "Candidate Name" }, 40f, 46f, titlePaint)
            val contactLine = listOf(resume.email, resume.phone, resume.location)
                .filter { it.isNotBlank() }
                .joinToString("  |  ")
            canvas.drawText(contactLine, 40f, 70f, subHeaderPaint)
            canvas.drawText("WorkBridge Verified CV · ${resume.title}", 40f, 90f, subHeaderPaint)

            var y = 140f

            fun drawSection(heading: String, lines: List<String>) {
                val filtered = lines.filter { it.isNotBlank() }
                if (filtered.isEmpty() || y > 790f) return
                canvas.drawText(heading.uppercase(), 40f, y, sectionPaint)
                y += 6f
                canvas.drawLine(40f, y, 555f, y, dividerPaint)
                y += 16f
                for (item in filtered) {
                    val wrapped = wrapText(item, bodyPaint, 510f)
                    for (line in wrapped) {
                        if (y > 810f) break
                        canvas.drawText(line, 40f, y, bodyPaint)
                        y += 14f
                    }
                    y += 4f
                }
                y += 8f
            }

            if (resume.summary.isNotBlank()) {
                drawSection("Professional Summary", listOf(resume.summary))
            }
            drawSection("Work Experience", resume.experiences.map { "• $it" })
            drawSection("Education", resume.educations.map { "• $it" })
            if (resume.skills.isNotEmpty()) {
                drawSection("Core Skills", listOf(resume.skills.joinToString(" • ")))
            }
            drawSection("Projects", resume.projects.map { "• $it" })
            drawSection("Certifications", resume.certifications.map { "• $it" })
            if (resume.languages.isNotEmpty()) {
                drawSection("Languages", listOf(resume.languages.joinToString(", ")))
            }
            if (resume.references.isNotBlank()) {
                drawSection("References", listOf(resume.references))
            }

            document.finishPage(page)

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = resume.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "WorkBridge_CV" }
            val outFile = File(exportDir, "${safeName}.pdf")
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${resume.fullName} - CV (WorkBridge)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Result.success(Intent.createChooser(shareIntent, "Export CV PDF"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        val words = text.split(Regex("\\s+"))
        var currentLine = StringBuilder()
        for (word in words) {
            val test = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(test) <= maxWidth) {
                currentLine = StringBuilder(test)
            } else {
                if (currentLine.isNotEmpty()) result.add(currentLine.toString())
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) result.add(currentLine.toString())
        return result
    }
}
