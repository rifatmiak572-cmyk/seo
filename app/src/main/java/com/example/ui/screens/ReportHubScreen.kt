package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.model.AsyncUiState
import com.example.data.model.SeoReport
import com.example.ui.components.AnimatedSeoScoreGauge
import com.example.ui.components.EpistemicBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.ScoreCategoryBarsChart
import com.example.ui.components.SectionToolbar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.EstimatedAmber
import com.example.ui.theme.EstimatedAmberBg
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.NeonPurpleContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

enum class ReportModule(val key: String) {
    OVERVIEW("overview"),
    TITLES("titles"),
    DESCRIPTION("description"),
    KEYWORDS("keywords"),
    HASHTAGS("hashtags"),
    TAGS("tags"),
    THUMBNAILS("thumbnails")
}

@Composable
fun ReportHubScreen(
    report: SeoReport?,
    activeModule: ReportModule,
    sectionRegenLoading: String?,
    sectionError: String?,
    thumbnailImages: Map<Int, AsyncUiState<Bitmap>>,
    onSelectModule: (ReportModule) -> Unit,
    onGoToResearch: () -> Unit,
    onCopyText: (String) -> Unit,
    onRegenerateSection: (String) -> Unit,
    onEditTitle: (Int, String) -> Unit,
    onEditDescription: (String) -> Unit,
    onEditTags: (String) -> Unit,
    onEditHashtags: (String) -> Unit,
    onGenerateThumbnailPreview: (Int, String) -> Unit,
    onExportTxt: (SeoReport) -> Unit,
    onExportPdf: (SeoReport) -> Unit,
    onShareReport: (SeoReport) -> Unit,
    onDismissSectionError: () -> Unit
) {
    val strings = LocalAppStrings.current

    if (report == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(modifier = Modifier.widthIn(max = 480.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricBlueBright,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.noReportYetTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.noReportYetDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onGoToResearch,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("empty_go_research_button")
                    ) {
                        Text(strings.goToResearch, color = TextPrimary)
                    }
                }
            }
        }
        return
    }

    var editingTitleIndex by remember { mutableStateOf<Int?>(null) }
    var editingTitleDraft by remember { mutableStateOf("") }

    if (editingTitleIndex != null) {
        AlertDialog(
            onDismissRequest = { editingTitleIndex = null },
            containerColor = NavySurface,
            title = { Text(strings.edit, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = editingTitleDraft,
                    onValueChange = { editingTitleDraft = it },
                    colors = kawsarTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val idx = editingTitleIndex ?: return@Button
                    onEditTitle(idx, editingTitleDraft)
                    editingTitleIndex = null
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTitleIndex = null }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    val moduleLabels = mapOf(
        ReportModule.OVERVIEW to strings.sectionScoreAnalyzer,
        ReportModule.TITLES to strings.sectionTitleGen,
        ReportModule.DESCRIPTION to strings.sectionDescGen,
        ReportModule.KEYWORDS to strings.sectionKeywordRes,
        ReportModule.HASHTAGS to strings.sectionHashtagRes,
        ReportModule.TAGS to strings.sectionTagsGen,
        ReportModule.THUMBNAILS to strings.sectionThumbStudio
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Export Bar + Active Video Summary
            item {
                GlassCard(borderColor = ElectricBlueBright.copy(alpha = 0.4f)) {
                    Text(
                        text = report.request.videoTopic,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${report.request.targetCountry} • ${report.request.videoLanguage} • ${report.request.videoType.apiLabel} • ${report.modelUsed}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricBlueBright
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onExportTxt(report) },
                            border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("export_txt_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricBlueBright)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.exportTxt, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onExportPdf(report) },
                            border = BorderStroke(1.dp, NeonPurpleBright.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.exportPdf, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { onShareReport(report) },
                            border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("share_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = VerifiedEmerald)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.shareReport, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }

            // Module Selector Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportModule.entries.forEach { mod ->
                        val selected = activeModule == mod
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricBlueContainer else NavySurface,
                            border = BorderStroke(1.dp, if (selected) ElectricBlueBright else NavyBorder),
                            modifier = Modifier
                                .clickable { onSelectModule(mod) }
                                .testTag("report_module_${mod.key}")
                        ) {
                            Text(
                                text = moduleLabels[mod] ?: mod.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            if (sectionError != null) {
                item {
                    ErrorBanner(sectionError, onRetry = onDismissSectionError)
                }
            }

            when (activeModule) {
                ReportModule.OVERVIEW -> {
                    // 12. Score Analyzer
                    item {
                        GlassCard {
                            SectionToolbar(
                                title = strings.sectionScoreAnalyzer,
                                onCopy = {
                                    val sb = buildString {
                                        appendLine("Kawsar SEO Score: ${report.scoreBreakdown.overallScore}/100")
                                        report.scoreBreakdown.asList().forEach { appendLine("- ${it.name}: ${it.score}/100 (${it.reason})") }
                                    }
                                    onCopyText(sb)
                                },
                                testTagPrefix = "score"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                AnimatedSeoScoreGauge(score = report.scoreBreakdown.overallScore)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EstimatedAmberBg,
                                border = BorderStroke(1.dp, EstimatedAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.estimatedScoreDisclaimer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EstimatedAmber,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            ScoreCategoryBarsChart(categories = report.scoreBreakdown.asList())
                        }
                    }

                    // 1 & 2: Video Understanding & Audience
                    item {
                        GlassCard {
                            SectionToolbar(
                                title = "1. Video Understanding & 2. Target Audience",
                                onCopy = {
                                    onCopyText("${report.videoUnderstanding}\n\nAudience:\n${report.recommendedAudience}")
                                },
                                testTagPrefix = "understanding"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LabeledBlock("Video Understanding", report.videoUnderstanding)
                            LabeledBlock("Recommended Target Audience", report.recommendedAudience)
                        }
                    }

                    // Epistemic Transparency Card (Verified vs Estimated vs AI Suggestions)
                    item {
                        GlassCard {
                            Text("Research Transparency", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            if (report.verifiedSummary.isNotEmpty()) {
                                EpistemicBadge("Verified")
                                Spacer(modifier = Modifier.height(6.dp))
                                report.verifiedSummary.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextPrimary) }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            if (report.estimatedOpportunities.isNotEmpty()) {
                                EpistemicBadge("Estimated Opportunity")
                                Spacer(modifier = Modifier.height(6.dp))
                                report.estimatedOpportunities.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextPrimary) }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            if (report.aiSuggestions.isNotEmpty()) {
                                EpistemicBadge("AI Suggestion")
                                Spacer(modifier = Modifier.height(6.dp))
                                report.aiSuggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextPrimary) }
                            }
                            GroundingSourcesList(report.groundingSources)
                        }
                    }

                    // 9, 10, 11: Competitor Insights, SEO Improvements, Publishing Strategy
                    item {
                        GlassCard {
                            LabeledBlock("9. Competitor & Market Insights", report.competitorInsights)
                            BulletBlock("10. SEO Improvement Suggestions", report.seoImprovements, VerifiedEmerald)
                            LabeledBlock("11. Suggested Publishing Strategy", report.publishingStrategy)
                        }
                    }
                }

                ReportModule.TITLES -> {
                    item {
                        GlassCard {
                            SectionToolbar(
                                title = "${strings.sectionTitleGen} (${report.titles.size})",
                                subtitle = "Top 3 starred • Bengali & English options",
                                isRegenerating = sectionRegenLoading == "titles",
                                onCopy = {
                                    onCopyText(report.titles.mapIndexed { i, t -> "${i + 1}. ${t.title} (${t.score}/100)" }.joinToString("\n"))
                                },
                                onRegenerate = { onRegenerateSection("titles") },
                                testTagPrefix = "titles"
                            )
                        }
                    }
                    itemsIndexed(report.titles) { index, item ->
                        GlassCard(
                            borderColor = if (item.isTopRecommended) VerifiedEmerald.copy(alpha = 0.65f) else NavyBorder
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.isTopRecommended) {
                                        Icon(Icons.Rounded.Star, contentDescription = "Top Pick", tint = VerifiedEmerald, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (item.isTopRecommended) VerifiedEmerald.copy(alpha = 0.16f) else NeonPurpleContainer
                                    ) {
                                        Text(
                                            text = "${item.category} • ${item.languageTag.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isTopRecommended) VerifiedEmerald else NeonPurpleBright,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${item.score}/100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlueBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Keyword: ${item.targetKeyword} • Intent: ${item.searchIntent} • Curiosity: ${item.curiosityFactor} • Readability: ${item.readability}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricBlueBright
                            )
                            if (item.scoreExplanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.scoreExplanation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (item.strengths.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Strengths: ${item.strengths}", style = MaterialTheme.typography.bodySmall, color = VerifiedEmerald)
                            }
                            if (item.weaknesses.isNotBlank()) {
                                Text("Weaknesses: ${item.weaknesses}", style = MaterialTheme.typography.bodySmall, color = EstimatedAmber)
                            }
                            if (item.isTopRecommended && item.topReason.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Top 3 Reason: ${item.topReason}", style = MaterialTheme.typography.bodySmall, color = VerifiedEmerald)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { onCopyText(item.title) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    editingTitleDraft = item.title
                                    editingTitleIndex = index
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = NeonPurpleBright, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                ReportModule.DESCRIPTION -> item {
                    DescriptionSectionCard(
                        report = report,
                        isRegenerating = sectionRegenLoading == "description",
                        onCopyText = onCopyText,
                        onEditDescription = onEditDescription,
                        onRegenerate = { onRegenerateSection("description") }
                    )
                }

                ReportModule.KEYWORDS -> item {
                    KeywordsSectionCard(
                        report = report,
                        isRegenerating = sectionRegenLoading == "keywords",
                        onCopyText = onCopyText,
                        onRegenerate = { onRegenerateSection("keywords") }
                    )
                }

                ReportModule.HASHTAGS -> item {
                    HashtagsSectionCard(
                        report = report,
                        isRegenerating = sectionRegenLoading == "hashtags",
                        onCopyText = onCopyText,
                        onEditHashtags = onEditHashtags,
                        onRegenerate = { onRegenerateSection("hashtags") }
                    )
                }

                ReportModule.TAGS -> item {
                    TagsSectionCard(
                        report = report,
                        isRegenerating = sectionRegenLoading == "tags",
                        onCopyText = onCopyText,
                        onEditTags = onEditTags,
                        onRegenerate = { onRegenerateSection("tags") }
                    )
                }

                ReportModule.THUMBNAILS -> item {
                    ThumbnailsSectionCard(
                        report = report,
                        isRegenerating = sectionRegenLoading == "thumbnails",
                        thumbnailImages = thumbnailImages,
                        onCopyText = onCopyText,
                        onRegenerate = { onRegenerateSection("thumbnails") },
                        onGeneratePreview = onGenerateThumbnailPreview
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
