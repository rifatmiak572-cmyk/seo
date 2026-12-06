package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.model.AsyncUiState
import com.example.data.model.SeoReport
import com.example.ui.components.ChipFlowGroup
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.EpistemicBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionToolbar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.EstimatedAmber
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

@Composable
fun DescriptionSectionCard(
    report: SeoReport,
    isRegenerating: Boolean,
    onCopyText: (String) -> Unit,
    onEditDescription: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showEditDialog by remember { mutableStateOf(false) }
    var draft by remember(report.description.fullReadyToPublish) {
        mutableStateOf(report.description.fullReadyToPublish)
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = NavySurface,
            title = { Text(strings.edit, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 8,
                    maxLines = 14,
                    colors = kawsarTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEditDescription(draft)
                    showEditDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    GlassCard {
        SectionToolbar(
            title = strings.sectionDescGen,
            subtitle = "Ready-to-publish YouTube description",
            isRegenerating = isRegenerating,
            onCopy = { onCopyText(report.description.fullReadyToPublish) },
            onEdit = {
                draft = report.description.fullReadyToPublish
                showEditDialog = true
            },
            onRegenerate = onRegenerate,
            testTagPrefix = "description"
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = report.description.fullReadyToPublish,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(14.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (report.description.primaryKeywordsIncluded.isNotEmpty()) {
            Text("Primary Keywords Placed", style = MaterialTheme.typography.titleSmall, color = VerifiedEmerald)
            Spacer(modifier = Modifier.height(6.dp))
            ChipFlowGroup(report.description.primaryKeywordsIncluded, VerifiedEmerald)
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (report.description.secondaryKeywordsIncluded.isNotEmpty()) {
            Text("Secondary Keywords Placed", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
            Spacer(modifier = Modifier.height(6.dp))
            ChipFlowGroup(report.description.secondaryKeywordsIncluded, ElectricBlueBright)
        }
    }
}

@Composable
fun KeywordsSectionCard(
    report: SeoReport,
    isRegenerating: Boolean,
    onCopyText: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedGroup by remember { mutableStateOf("All") }
    val groups = listOf("All") + report.keywords.map { it.group }.distinct()
    val filtered = if (selectedGroup == "All") report.keywords else report.keywords.filter { it.group == selectedGroup }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            SectionToolbar(
                title = "${strings.sectionKeywordRes} (${report.keywords.size})",
                subtitle = "No fabricated search volume • Date-stamped",
                isRegenerating = isRegenerating,
                onCopy = {
                    onCopyText(report.keywords.joinToString("\n") { "${it.keyword} (${it.group} | ${it.searchIntent})" })
                },
                onRegenerate = onRegenerate,
                testTagPrefix = "keywords"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groups.forEach { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(grp) }
                    )
                }
            }
        }

        filtered.forEach { kw ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EpistemicBadge(kw.epistemicTag)
                    Text(kw.group, style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = kw.keyword,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onCopyText(kw.keyword) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "Relevance: ${kw.searchRelevance} • Intent: ${kw.searchIntent} • Opportunity: ${kw.opportunityLevel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricBlueBright
                )
                Text(
                    text = "Competition: ${kw.competitionEstimate.ifBlank { strings.dataUnavailable }} • ${kw.researchSourceAndDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun HashtagsSectionCard(
    report: SeoReport,
    isRegenerating: Boolean,
    onCopyText: (String) -> Unit,
    onEditHashtags: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val strings = LocalAppStrings.current
    val allTags = report.hashtags.allUnique()
    var showEdit by remember { mutableStateOf(false) }
    var draft by remember(allTags) { mutableStateOf(allTags.joinToString(" ")) }

    if (showEdit) {
        AlertDialog(
            onDismissRequest = { showEdit = false },
            containerColor = NavySurface,
            title = { Text(strings.edit, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 4,
                    colors = kawsarTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEditHashtags(draft)
                    showEdit = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    GlassCard {
        SectionToolbar(
            title = "${strings.sectionHashtagRes} (${allTags.size})",
            subtitle = "Tap any hashtag to copy",
            isRegenerating = isRegenerating,
            onCopy = { onCopyText(allTags.joinToString(" ")) },
            onEdit = {
                draft = allTags.joinToString(" ")
                showEdit = true
            },
            onRegenerate = onRegenerate,
            testTagPrefix = "hashtags"
        )
        Spacer(modifier = Modifier.height(12.dp))
        HashtagGroup("Primary / High Relevance", report.hashtags.primaryHashtags, VerifiedEmerald, onCopyText)
        HashtagGroup("Niche Hashtags", report.hashtags.nicheHashtags, ElectricBlueBright, onCopyText)
        HashtagGroup("Broad Audience", report.hashtags.broadHashtags, NeonPurpleBright, onCopyText)
        HashtagGroup("Country-Specific", report.hashtags.countryHashtags, EstimatedAmber, onCopyText)
        HashtagGroup("Shorts-Specific", report.hashtags.shortsHashtags, ElectricBlueBright, onCopyText)
    }
}

@Composable
private fun HashtagGroup(
    label: String,
    items: List<String>,
    color: androidx.compose.ui.graphics.Color,
    onCopy: (String) -> Unit
) {
    if (items.isEmpty()) return
    val normalized = items.map { if (it.startsWith("#")) it else "#$it" }
    Text(label, style = MaterialTheme.typography.titleSmall, color = color)
    Spacer(modifier = Modifier.height(6.dp))
    ChipFlowGroup(normalized, color, onChipClick = onCopy)
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
fun TagsSectionCard(
    report: SeoReport,
    isRegenerating: Boolean,
    onCopyText: (String) -> Unit,
    onEditTags: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val strings = LocalAppStrings.current
    val joined = report.tags.allJoinedWithinLimit(500)
    val charCount = joined.length
    var showEdit by remember { mutableStateOf(false) }
    var draft by remember(joined) { mutableStateOf(joined) }

    if (showEdit) {
        AlertDialog(
            onDismissRequest = { showEdit = false },
            containerColor = NavySurface,
            title = { Text(strings.edit, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("${draft.length}/500 chars") },
                    minLines = 5,
                    colors = kawsarTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEditTags(draft)
                    showEdit = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    GlassCard {
        SectionToolbar(
            title = strings.sectionTagsGen,
            subtitle = "${strings.charLimitLabel}: $charCount / 500",
            isRegenerating = isRegenerating,
            onCopy = { onCopyText(joined) },
            onEdit = {
                draft = joined
                showEdit = true
            },
            onRegenerate = onRegenerate,
            testTagPrefix = "tags"
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (charCount / 500f).coerceIn(0f, 1f) },
            color = if (charCount <= 480) VerifiedEmerald else ErrorRose,
            trackColor = NavyBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
        Spacer(modifier = Modifier.height(12.dp))
        ChipFlowGroup(report.tags.allList(), ElectricBlueBright, onChipClick = onCopyText)
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onCopyText(joined) },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("copy_all_tags_button")
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Copy All YouTube Tags ($charCount/500)", color = TextPrimary)
        }
    }
}

@Composable
fun ThumbnailsSectionCard(
    report: SeoReport,
    isRegenerating: Boolean,
    thumbnailImages: Map<Int, AsyncUiState<Bitmap>>,
    onCopyText: (String) -> Unit,
    onRegenerate: () -> Unit,
    onGeneratePreview: (Int, String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            SectionToolbar(
                title = "${strings.sectionThumbStudio} (16:9)",
                subtitle = "5 concepts tailored to video subject",
                isRegenerating = isRegenerating,
                onCopy = {
                    val allPrompts = report.thumbnailConcepts.joinToString("\n\n") {
                        "#${it.conceptNumber} ${it.headline}\nPrompt: ${it.aiImagePrompt}"
                    }
                    onCopyText(allPrompts)
                },
                onRegenerate = onRegenerate,
                testTagPrefix = "thumbnails"
            )
        }

        report.thumbnailConcepts.forEachIndexed { idx, concept ->
            val previewState = thumbnailImages[idx] ?: AsyncUiState.Idle
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Concept #${concept.conceptNumber} • 16:9",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonPurpleBright,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onCopyText(concept.aiImagePrompt) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = ElectricBlueBright, modifier = Modifier.size(18.dp))
                    }
                }
                Text(concept.headline, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Visual: ${concept.visualConcept}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Background: ${concept.backgroundIdea}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    text = "Composition: ${concept.composition} | Subject: ${concept.subjectPlacement} | Text: ${concept.textPlacement}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricBlueBright
                )
                Text("Emotion Hook: ${concept.emotionOrHook}", style = MaterialTheme.typography.bodySmall, color = VerifiedEmerald)
                Spacer(modifier = Modifier.height(8.dp))
                ColorSwatchRow(concept.colorPaletteHex)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "AI Prompt (16:9): ${concept.aiImagePrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                when (previewState) {
                    is AsyncUiState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.generatingPreview, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    is AsyncUiState.Success -> {
                        Image(
                            bitmap = previewState.data.asImageBitmap(),
                            contentDescription = "Generated 16:9 thumbnail preview for ${concept.headline}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    is AsyncUiState.Error -> {
                        ErrorBanner(previewState.message) {
                            onGeneratePreview(idx, concept.aiImagePrompt)
                        }
                    }
                    AsyncUiState.Idle -> {
                        OutlinedButton(
                            onClick = { onGeneratePreview(idx, concept.aiImagePrompt) },
                            border = BorderStroke(1.dp, NeonPurpleBright.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("generate_thumb_preview_$idx")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurpleBright, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.generateThumbnailPreview, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
