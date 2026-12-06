package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.model.AsyncUiState
import com.example.data.model.ChatMessage
import com.example.data.model.SeoConversionResult
import com.example.data.model.VideoIdeaItem
import com.example.ui.components.ChipFlowGroup
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

@Composable
fun AiStudioScreen(
    defaultCountry: String,
    defaultNiche: String,
    chatMessages: List<ChatMessage>,
    streamingText: String?,
    chatError: String?,
    converterState: AsyncUiState<SeoConversionResult>,
    ideasState: AsyncUiState<List<VideoIdeaItem>>,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onRunConversion: (String, Boolean, String) -> Unit,
    onGenerateIdeas: (String, String, String) -> Unit,
    onCopyText: (String) -> Unit,
    onUseIdeaInResearch: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var chatInput by remember { mutableStateOf("") }

    var convSource by remember { mutableStateOf("") }
    var bnToEn by remember { mutableStateOf(true) }
    var convCountry by remember(defaultCountry) { mutableStateOf(defaultCountry) }

    var ideaNiche by remember(defaultNiche) { mutableStateOf(defaultNiche) }
    var ideaCountry by remember(defaultCountry) { mutableStateOf(defaultCountry) }
    var ideaLanguage by remember { mutableStateOf("Bengali") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val tabs = listOf(strings.aiAssistantTitle, strings.converterTitle, strings.ideasGeneratorTitle)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("studio_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // TAB 0: AI SEO ASSISTANT (STREAMING CHAT)
            if (selectedTab == 0) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricBlueBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.aiAssistantTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            }
                            if (chatMessages.isNotEmpty()) {
                                IconButton(onClick = onClearChat, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = TextSecondary)
                                }
                            }
                        }
                        if (chatMessages.isEmpty() && streamingText == null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ask about YouTube Shorts vs Long Video algorithm, CTR hooks, Bengali keyword phrasing, or retention strategy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                items(chatMessages, key = { it.id }) { msg ->
                    val isUser = msg.isUser
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) ElectricBlueContainer else NavySurface,
                        border = BorderStroke(1.dp, if (isUser) ElectricBlueBright.copy(alpha = 0.5f) else NavyBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUser) "Creator" else "KAWSAR SEO AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) ElectricBlueBright else NeonPurpleBright,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!isUser) {
                                    IconButton(
                                        onClick = { onCopyText(msg.text) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            if (!isUser && msg.sources.isNotEmpty()) {
                                GroundingSourcesList(msg.sources)
                            }
                        }
                    }
                }

                if (streamingText != null) {
                    item {
                        GlassCard(borderColor = NeonPurpleBright.copy(alpha = 0.5f)) {
                            Text("KAWSAR SEO AI", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = streamingText.ifBlank { "..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (chatError != null) {
                    item {
                        ErrorBanner(chatError)
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text(strings.askSeoQuestionHint, color = TextSecondary.copy(alpha = 0.6f)) },
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("assistant_chat_input")
                        )
                        Button(
                            onClick = {
                                val txt = chatInput.trim()
                                if (txt.isNotEmpty()) {
                                    chatInput = ""
                                    onSendChat(txt)
                                }
                            },
                            enabled = chatInput.isNotBlank() && streamingText == null,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(54.dp).testTag("assistant_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = TextPrimary)
                        }
                    }
                }
            }

            // TAB 1: BN <-> EN SEO CONVERTER
            if (selectedTab == 1) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, tint = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.converterTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = bnToEn,
                                onClick = { bnToEn = true },
                                label = { Text("বাংলা → English") }
                            )
                            FilterChip(
                                selected = !bnToEn,
                                onClick = { bnToEn = false },
                                label = { Text("English → বাংলা") }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = convSource,
                            onValueChange = { convSource = it },
                            label = { Text(if (bnToEn) "বাংলা টাইটেল বা টপিক লিখুন" else "Enter English Title or SEO Text") },
                            minLines = 3,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("converter_source_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = convCountry,
                            onValueChange = { convCountry = it },
                            label = { Text(strings.targetCountryLabel) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onRunConversion(convSource, bnToEn, convCountry) },
                            enabled = convSource.isNotBlank() && converterState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("convert_seo_button")
                        ) {
                            if (converterState is AsyncUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.convertNow, color = TextPrimary)
                        }
                    }
                }
                when (converterState) {
                    is AsyncUiState.Error -> item {
                        ErrorBanner(converterState.message) { onRunConversion(convSource, bnToEn, convCountry) }
                    }
                    is AsyncUiState.Success -> {
                        val res = converterState.data
                        item {
                            GlassCard {
                                Text(res.direction, style = MaterialTheme.typography.titleMedium, color = ElectricBlueBright)
                                Spacer(modifier = Modifier.height(10.dp))
                                BulletBlock("Localized SEO Titles", res.convertedTitles, VerifiedEmerald)
                                LabeledBlock("Localized Description", res.convertedDescription)
                                Text("Localized Keywords", style = MaterialTheme.typography.titleSmall, color = NeonPurpleBright)
                                Spacer(modifier = Modifier.height(6.dp))
                                ChipFlowGroup(res.convertedKeywords, NeonPurpleBright)
                                Spacer(modifier = Modifier.height(12.dp))
                                LabeledBlock("Cultural Adaptation Notes", res.culturalAdaptationNotes)
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // TAB 2: VIDEO IDEA & CONTENT GAP GENERATOR
            if (selectedTab == 2) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = VerifiedEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.ideasGeneratorTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = ideaNiche,
                            onValueChange = { ideaNiche = it },
                            label = { Text(strings.nicheLabel) },
                            placeholder = { Text(strings.nicheHint) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("ideas_niche_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = ideaCountry,
                                onValueChange = { ideaCountry = it },
                                label = { Text(strings.targetCountryLabel) },
                                singleLine = true,
                                colors = kawsarTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ideaLanguage,
                                onValueChange = { ideaLanguage = it },
                                label = { Text(strings.videoLanguageLabel) },
                                singleLine = true,
                                colors = kawsarTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onGenerateIdeas(ideaNiche, ideaCountry, ideaLanguage) },
                            enabled = ideaNiche.isNotBlank() && ideasState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ideas_button")
                        ) {
                            if (ideasState is AsyncUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NavyVoid)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.generateIdeas, color = NavyVoid, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                when (ideasState) {
                    is AsyncUiState.Error -> item {
                        ErrorBanner(ideasState.message) { onGenerateIdeas(ideaNiche, ideaCountry, ideaLanguage) }
                    }
                    is AsyncUiState.Success -> {
                        items(ideasState.data) { idea ->
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(idea.targetKeyword, style = MaterialTheme.typography.labelMedium, color = VerifiedEmerald)
                                    Text(idea.formatRecommendation, style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(idea.titleIdea, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Hook: ${idea.hookConcept}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Gap Addressed: ${idea.contentGapAddressed}", style = MaterialTheme.typography.bodySmall, color = NeonPurpleBright)
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElectricBlue.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.4f)),
                                    modifier = Modifier.clickable { onUseIdeaInResearch(idea.titleIdea) }
                                ) {
                                    Text(
                                        text = "Optimize This Idea →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricBlueBright,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
