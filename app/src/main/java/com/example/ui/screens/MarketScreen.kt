package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.model.AsyncUiState
import com.example.data.model.CompetitorAnalysisResult
import com.example.data.model.CountryResearchResult
import com.example.data.model.GroundingSourceItem
import com.example.data.model.TrendingTopicsResult
import com.example.ui.components.ChipFlowGroup
import com.example.ui.components.EpistemicBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EstimatedAmber
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

private val COUNTRY_LIST = listOf(
    "Bangladesh", "India", "United States", "United Kingdom",
    "Canada", "Pakistan", "Saudi Arabia", "UAE", "Malaysia", "Australia"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    initialTab: Int = 0,
    defaultCountry: String,
    defaultNiche: String,
    defaultTopic: String,
    competitorState: AsyncUiState<CompetitorAnalysisResult>,
    countryState: AsyncUiState<CountryResearchResult>,
    trendingState: AsyncUiState<TrendingTopicsResult>,
    onAnalyzeCompetitor: (String, String, String) -> Unit,
    onAnalyzeCountry: (String, String, String) -> Unit,
    onResearchTrending: (String, String) -> Unit,
    onUseTopicForSeo: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    var compUrl by remember { mutableStateOf("") }
    var compTopic by remember(defaultTopic) { mutableStateOf(defaultTopic) }

    var countrySelected by remember(defaultCountry) { mutableStateOf(defaultCountry) }
    var countryNiche by remember(defaultNiche) { mutableStateOf(defaultNiche) }
    var countryTopic by remember(defaultTopic) { mutableStateOf(defaultTopic) }
    var countryMenuExpanded by remember { mutableStateOf(false) }

    var trendNiche by remember(defaultNiche) { mutableStateOf(defaultNiche) }
    var trendCountry by remember(defaultCountry) { mutableStateOf(defaultCountry) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val tabs = listOf(strings.sectionCompetitor, strings.sectionCountry, strings.trendingTopicsTitle)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("market_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // TAB 0: COMPETITOR ANALYSIS
            if (selectedTab == 0) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Analytics, contentDescription = null, tint = ElectricBlueBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.sectionCompetitor, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = compUrl,
                            onValueChange = { compUrl = it },
                            label = { Text(strings.competitorUrlLabel) },
                            placeholder = { Text("https://www.youtube.com/watch?v=...") },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("market_competitor_url")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = compTopic,
                            onValueChange = { compTopic = it },
                            label = { Text(strings.videoTopicLabel) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onAnalyzeCompetitor(compUrl, compTopic, countrySelected) },
                            enabled = compUrl.isNotBlank() && competitorState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_competitor_button")
                        ) {
                            if (competitorState is AsyncUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.analyzeCompetitor, color = TextPrimary)
                        }
                    }
                }
                when (competitorState) {
                    is AsyncUiState.Error -> item {
                        ErrorBanner(competitorState.message) {
                            onAnalyzeCompetitor(compUrl, compTopic, countrySelected)
                        }
                    }
                    is AsyncUiState.Success -> {
                        val c = competitorState.data
                        item {
                            GlassCard {
                                if (c.fetchedPublicTitle.isNotBlank()) {
                                    EpistemicBadge("Verified")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(c.fetchedPublicTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    if (c.fetchedAuthorName.isNotBlank()) {
                                        Text("Channel: ${c.fetchedAuthorName}", style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                LabeledBlock("Topic Summary", c.videoTopicSummary)
                                LabeledBlock("Title Pattern Analysis", c.titlePatternAnalysis)
                                LabeledBlock("Description Structure", c.descriptionStructureNotes)
                                LabeledBlock("Thumbnail Presentation", c.thumbnailApproachNotes)
                                LabeledBlock("Public Engagement", c.publicEngagementNotes)
                                if (c.keywordGaps.isNotEmpty()) {
                                    Text("Keyword Gaps", style = MaterialTheme.typography.titleSmall, color = VerifiedEmerald)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ChipFlowGroup(c.keywordGaps, VerifiedEmerald)
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                if (c.contentOpportunities.isNotEmpty()) {
                                    BulletBlock("Content Opportunities", c.contentOpportunities, ElectricBlueBright)
                                }
                                if (c.differentiationWays.isNotEmpty()) {
                                    BulletBlock("How to Make Your Video Stand Out", c.differentiationWays, NeonPurpleBright)
                                }
                                if (c.limitationDisclosure.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Disclosure: ${c.limitationDisclosure}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EstimatedAmber
                                    )
                                }
                                GroundingSourcesList(c.sources)
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // TAB 1: COUNTRY RESEARCH
            if (selectedTab == 1) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.sectionCountry, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        ExposedDropdownMenuBox(
                            expanded = countryMenuExpanded,
                            onExpandedChange = { countryMenuExpanded = !countryMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = countrySelected,
                                onValueChange = { countrySelected = it },
                                label = { Text(strings.targetCountryLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryMenuExpanded) },
                                colors = kawsarTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                                    .fillMaxWidth()
                                    .testTag("country_research_input")
                            )
                            ExposedDropdownMenu(
                                expanded = countryMenuExpanded,
                                onDismissRequest = { countryMenuExpanded = false }
                            ) {
                                COUNTRY_LIST.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text(c) },
                                        onClick = {
                                            countrySelected = c
                                            countryMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = countryNiche,
                            onValueChange = { countryNiche = it },
                            label = { Text(strings.nicheLabel) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = countryTopic,
                            onValueChange = { countryTopic = it },
                            label = { Text(strings.videoTopicLabel) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onAnalyzeCountry(countrySelected, countryNiche, countryTopic) },
                            enabled = countrySelected.isNotBlank() && countryState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_country_button")
                        ) {
                            if (countryState is AsyncUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.analyzeCountry, color = TextPrimary)
                        }
                    }
                }
                when (countryState) {
                    is AsyncUiState.Error -> item {
                        ErrorBanner(countryState.message) {
                            onAnalyzeCountry(countrySelected, countryNiche, countryTopic)
                        }
                    }
                    is AsyncUiState.Success -> {
                        val cr = countryState.data
                        item {
                            GlassCard {
                                Text("${cr.country} — Audience Intelligence", style = MaterialTheme.typography.titleLarge, color = ElectricBlueBright)
                                Spacer(modifier = Modifier.height(10.dp))
                                LabeledBlock("Target Audience Language", cr.targetAudienceLanguage)
                                LabeledBlock("Cultural Relevance", cr.culturalRelevance)
                                LabeledBlock("Regional Competition Note", cr.regionalCompetitionNote)
                                if (cr.localSearchPhrases.isNotEmpty()) {
                                    Text("Local Search Phrases", style = MaterialTheme.typography.titleSmall, color = VerifiedEmerald)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ChipFlowGroup(cr.localSearchPhrases, VerifiedEmerald)
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                if (cr.localKeywordVariations.isNotEmpty()) {
                                    Text("Local Keyword Variations", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ChipFlowGroup(cr.localKeywordVariations, ElectricBlueBright)
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                BulletBlock("Audience Interests", cr.audienceInterests, NeonPurpleBright)
                                BulletBlock("Best Publishing Times (with Timezone)", cr.bestPublishingTimesWithTimezone, VerifiedEmerald)
                                if (cr.epistemicDisclaimer.isNotBlank()) {
                                    Text(cr.epistemicDisclaimer, style = MaterialTheme.typography.bodySmall, color = EstimatedAmber)
                                }
                                GroundingSourcesList(cr.sources)
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // TAB 2: TRENDING TOPICS
            if (selectedTab == 2) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = VerifiedEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.trendingTopicsTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = trendNiche,
                            onValueChange = { trendNiche = it },
                            label = { Text(strings.nicheLabel) },
                            placeholder = { Text(strings.nicheHint) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("trending_niche_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = trendCountry,
                            onValueChange = { trendCountry = it },
                            label = { Text(strings.targetCountryLabel) },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onResearchTrending(trendNiche, trendCountry) },
                            enabled = trendNiche.isNotBlank() && trendingState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("find_trending_button")
                        ) {
                            if (trendingState is AsyncUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.findTrending, color = com.example.ui.theme.NavyVoid, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                when (trendingState) {
                    is AsyncUiState.Error -> item {
                        ErrorBanner(trendingState.message) {
                            onResearchTrending(trendNiche, trendCountry)
                        }
                    }
                    is AsyncUiState.Success -> {
                        val tr = trendingState.data
                        items(tr.topics) { topic ->
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EpistemicBadge(topic.epistemicTag)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ElectricBlue.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = topic.recommendedFormat,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlueBright,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(topic.topic, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(topic.whyTrending, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Angle: ${topic.suggestedAngle}", style = MaterialTheme.typography.bodySmall, color = NeonPurpleBright)
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElectricBlue.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.4f)),
                                    modifier = Modifier.clickable { onUseTopicForSeo(topic.topic) }
                                ) {
                                    Text(
                                        text = "Use in SEO Research →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricBlueBright,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        if (tr.sources.isNotEmpty()) {
                            item {
                                GlassCard { GroundingSourcesList(tr.sources) }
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

@Composable
fun LabeledBlock(label: String, body: String) {
    if (body.isBlank()) return
    Text(label, style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
    Spacer(modifier = Modifier.height(4.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
fun BulletBlock(title: String, items: List<String>, accent: androidx.compose.ui.graphics.Color) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
    Spacer(modifier = Modifier.height(6.dp))
    items.forEach { item ->
        Text("• $item", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
    }
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
fun GroundingSourcesList(sources: List<GroundingSourceItem>) {
    if (sources.isEmpty()) return
    val context = LocalContext.current
    Spacer(modifier = Modifier.height(10.dp))
    Text("Google Search Grounding Sources", style = MaterialTheme.typography.titleSmall, color = VerifiedEmerald)
    Spacer(modifier = Modifier.height(6.dp))
    sources.forEach { src ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                    }
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = src.title,
                style = MaterialTheme.typography.bodySmall,
                color = ElectricBlueBright
            )
        }
    }
}
