package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.model.SeoReport
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun formatReportAsText(report: SeoReport): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(report.createdAtMillis))
        val sb = StringBuilder()

        sb.appendLine("====================================================")
        sb.appendLine("KAWSAR SEO — Smart YouTube SEO Powered by Gemini AI")
        sb.appendLine("====================================================")
        sb.appendLine("Generated: $dateStr | Model: ${report.modelUsed}")
        sb.appendLine("Topic: ${report.request.videoTopic}")
        sb.appendLine("Country: ${report.request.targetCountry} | Language: ${report.request.videoLanguage} | Format: ${report.request.videoType.apiLabel}")
        sb.appendLine()

        sb.appendLine("1. VIDEO UNDERSTANDING")
        sb.appendLine(report.videoUnderstanding)
        sb.appendLine()

        sb.appendLine("2. RECOMMENDED TARGET AUDIENCE")
        sb.appendLine(report.recommendedAudience)
        sb.appendLine()

        sb.appendLine("3. TOP TARGET KEYWORDS")
        report.keywords.forEach { kw ->
            sb.appendLine("- [${kw.group}] ${kw.keyword} | Relevance: ${kw.searchRelevance} | Competition: ${kw.competitionEstimate} | Intent: ${kw.searchIntent} | Opportunity: ${kw.opportunityLevel} (${kw.epistemicTag} - ${kw.researchSourceAndDate})")
        }
        sb.appendLine()

        sb.appendLine("4. TOP RECOMMENDED & OPTIMIZED TITLES (${report.titles.size})")
        report.titles.forEachIndexed { idx, t ->
            val badge = if (t.isTopRecommended) " [TOP PICK]" else ""
            sb.appendLine("${idx + 1}.$badge ${t.title} (Score: ${t.score}/100 | Category: ${t.category})")
            sb.appendLine("   Keyword: ${t.targetKeyword} | Intent: ${t.searchIntent} | Curiosity: ${t.curiosityFactor}")
            sb.appendLine("   Strengths: ${t.strengths}")
            if (t.weaknesses.isNotBlank()) sb.appendLine("   Weaknesses: ${t.weaknesses}")
            if (t.isTopRecommended && t.topReason.isNotBlank()) sb.appendLine("   Why Top Pick: ${t.topReason}")
        }
        sb.appendLine()

        sb.appendLine("5. READY-TO-PUBLISH YOUTUBE DESCRIPTION")
        sb.appendLine(report.description.fullReadyToPublish)
        sb.appendLine()

        sb.appendLine("6. YOUTUBE TAGS (${report.tags.allJoinedWithinLimit().length}/500 chars)")
        sb.appendLine(report.tags.allJoinedWithinLimit())
        sb.appendLine()

        sb.appendLine("7. HASHTAGS (${report.hashtags.allUnique().size})")
        sb.appendLine(report.hashtags.allUnique().joinToString(" "))
        sb.appendLine()

        sb.appendLine("8. FIVE THUMBNAIL CONCEPTS (16:9)")
        report.thumbnailConcepts.forEach { c ->
            sb.appendLine("Concept #${c.conceptNumber}: ${c.headline}")
            sb.appendLine("  Visual: ${c.visualConcept}")
            sb.appendLine("  Background: ${c.backgroundIdea}")
            sb.appendLine("  Composition: ${c.composition} | Subject: ${c.subjectPlacement} | Text: ${c.textPlacement}")
            sb.appendLine("  Colors: ${c.colorPaletteHex.joinToString(", ")} (${c.colorCombinationDesc})")
            sb.appendLine("  Hook/Emotion: ${c.emotionOrHook}")
            sb.appendLine("  AI Image Prompt (16:9): ${c.aiImagePrompt}")
            sb.appendLine()
        }

        sb.appendLine("9. COMPETITOR INSIGHTS")
        sb.appendLine(report.competitorInsights)
        sb.appendLine()

        sb.appendLine("10. SEO IMPROVEMENT SUGGESTIONS")
        report.seoImprovements.forEachIndexed { idx, s -> sb.appendLine("${idx + 1}. $s") }
        sb.appendLine()

        sb.appendLine("11. SUGGESTED PUBLISHING STRATEGY")
        sb.appendLine(report.publishingStrategy)
        sb.appendLine()

        sb.appendLine("12. KAWSAR SEO ESTIMATED OPTIMIZATION SCORE: ${report.scoreBreakdown.overallScore}/100")
        sb.appendLine("(${report.scoreBreakdown.disclaimer})")
        report.scoreBreakdown.asList().forEach { cat ->
            sb.appendLine("- ${cat.name}: ${cat.score}/100 — ${cat.reason}")
        }
        if (report.groundingSources.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("GROUNDING & RESEARCH SOURCES:")
            report.groundingSources.forEach { src ->
                sb.appendLine("- ${src.title}: ${src.url}")
            }
        }
        return sb.toString()
    }

    fun writeTextReport(outputStream: OutputStream, report: SeoReport) {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(formatReportAsText(report))
        }
    }

    fun writePdfReport(outputStream: OutputStream, report: SeoReport) {
        val text = formatReportAsText(report)
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val layout = StaticLayout.Builder.obtain(text, 0, text.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()

        val totalLines = layout.lineCount
        var currentLine = 0
        var pageNumber = 1

        while (currentLine < totalLines) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var yPos = margin
            if (pageNumber == 1) {
                canvas.drawText("KAWSAR SEO — YouTube SEO Report", margin, yPos + 14f, titlePaint)
                yPos += 28f
            }

            val availableBottom = pageHeight - margin - 18f
            while (currentLine < totalLines) {
                val lineHeight = (layout.getLineBottom(currentLine) - layout.getLineTop(currentLine)).toFloat()
                if (yPos + lineHeight > availableBottom) break
                val lineStart = layout.getLineStart(currentLine)
                val lineEnd = layout.getLineEnd(currentLine)
                val lineText = text.substring(lineStart, lineEnd).trimEnd('\n', '\r')
                canvas.drawText(lineText, margin, yPos - layout.getLineAscent(currentLine), bodyPaint)
                yPos += lineHeight
                currentLine++
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
            }
            canvas.drawText("Kawsar SEO • Page $pageNumber", margin, pageHeight - 20f, footerPaint)
            pdfDocument.finishPage(page)
            pageNumber++
        }

        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    fun createShareIntent(context: Context, report: SeoReport, isPdf: Boolean): Intent {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeTitle = report.request.videoTopic.take(28).replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .ifBlank { "kawsar_seo_report" }
        val ext = if (isPdf) "pdf" else "txt"
        val file = File(exportDir, "${safeTitle}_${report.id.take(6)}.$ext")
        FileOutputStream(file).use { out ->
            if (isPdf) writePdfReport(out, report) else writeTextReport(out, report)
        }
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = if (isPdf) "application/pdf" else "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Kawsar SEO Report: ${report.request.videoTopic}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
