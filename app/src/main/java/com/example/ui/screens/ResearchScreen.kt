package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalAppStrings
import com.example.data.model.AiModelOption
import com.example.data.model.AppLanguage
import com.example.data.model.AsyncUiState
import com.example.data.model.FollowUpQuestionResult
import com.example.data.model.SeoReport
import com.example.data.model.SeoResearchRequest
import com.example.data.model.VideoType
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
import com.example.ui.theme.NeonPurpleContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald

private val SUPPORTED_COUNTRIES = listOf(
    "Bangladesh", "India", "United States", "United Kingdom",
    "Canada", "Pakistan", "Saudi Arabia", "UAE", "Malaysia", "Global / Other"
)

private val VIDEO_LANGUAGES = listOf(
    "Bengali", "English", "Bengali + English Mix", "Hindi", "Arabic", "Urdu", "Other"
)

private val VIDEO_CATEGORIES = listOf(
    "Education / Tech", "Entertainment", "Gaming", "Vlog & Lifestyle",
    "Islamic / Motivation", "News & Analysis", "Cooking & Food", "Business & Finance", "Science"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResearchScreen(
    form: SeoResearchRequest,
    appLanguage: AppLanguage,
    reportState: AsyncUiState<SeoReport>,
    followUpState: AsyncUiState<FollowUpQuestionResult>,
    onUpdateForm: ((SeoResearchRequest) -> SeoResearchRequest) -> Unit,
    onCheckMissingInfo: () -> Unit,
    onStartResearch: (String) -> Unit,
    onDismissFollowUp: () -> Unit,
    onQuickJumpModule: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showTopicError by remember { mutableStateOf(false) }
    var customCountryText by remember { mutableStateOf("") }
    var countryExpanded by remember { mutableStateOf(false) }
    var langExpanded by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }
    val clarificationAnswers = remember { mutableStateMapOf<Int, String>() }

    val isLoading = reportState is AsyncUiState.Loading
    val activeModel = AiModelOption.fromId(form.modelId)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    color = NavySurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kawsar_banner),
                            contentDescription = "Kawsar SEO AI Hero Banner",
                            contentScale = ContentScale.Crop,
                            alpha = 0.42f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(NavyVoid.copy(alpha = 0.25f), NavyVoid.copy(alpha = 0.92f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ElectricBlueContainer.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, ElectricBlueBright.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = ElectricBlueBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = activeModel.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlueBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NeonPurpleContainer.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, NeonPurpleBright.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = if (form.useSearchGrounding) "Search Grounded" else "Standard AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonPurpleBright,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.brandHeader,
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ElectricBlueBright
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (appLanguage == AppLanguage.BENGALI) {
                                    "১১টি ইন্টেলিজেন্ট YouTube SEO মডিউল • বাংলা ও ইংরেজি"
                                } else {
                                    "11 Intelligent YouTube SEO Modules • Bengali & English"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Quick-Access Dashboard Module Chips (all 11 dashboard sections 1-tap reachable)
            item {
                val modules = listOf(
                    "titles" to strings.sectionTitleGen,
                    "description" to strings.sectionDescGen,
                    "keywords" to strings.sectionKeywordRes,
                    "hashtags" to strings.sectionHashtagRes,
                    "tags" to strings.sectionTagsGen,
                    "thumbnails" to strings.sectionThumbStudio,
                    "competitor" to strings.sectionCompetitor,
                    "country" to strings.sectionCountry,
                    "history" to strings.sectionHistory,
                    "settings" to strings.sectionSettings
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modules.forEach { (key, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavySurface,
                            border = BorderStroke(1.dp, NavyBorder),
                            modifier = Modifier
                                .clickable { onQuickJumpModule(key) }
                                .testTag("quick_jump_$key")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Main Research Form Card
            item {
                GlassCard {
                    Text(
                        text = strings.sectionSeoResearch,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Video Type Toggle (Long Video vs Shorts)
                    Text(
                        text = strings.videoTypeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VideoType.entries.forEach { type ->
                            val selected = form.videoType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateForm { it.copy(videoType = type) } },
                                label = {
                                    Text(
                                        text = if (type == VideoType.LONG) strings.longVideo else strings.shortsVideo,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (type == VideoType.LONG) Icons.Rounded.Movie else Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (type == VideoType.LONG) ElectricBlueContainer else NeonPurpleContainer,
                                    selectedLabelColor = TextPrimary,
                                    selectedLeadingIconColor = if (type == VideoType.LONG) ElectricBlueBright else NeonPurpleBright
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("video_type_${type.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Video Topic / Main Title
                    OutlinedTextField(
                        value = form.videoTopic,
                        onValueChange = { valTxt ->
                            showTopicError = false
                            onUpdateForm { it.copy(videoTopic = valTxt) }
                        },
                        label = { Text(strings.videoTopicLabel) },
                        placeholder = { Text(strings.videoTopicHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        isError = showTopicError,
                        supportingText = if (showTopicError) {
                            { Text(strings.topicRequiredError) }
                        } else null,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_topic_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Video Description / Explanation
                    OutlinedTextField(
                        value = form.videoDescription,
                        onValueChange = { txt -> onUpdateForm { it.copy(videoDescription = txt) } },
                        label = { Text(strings.videoDescLabel) },
                        placeholder = { Text(strings.videoDescHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        minLines = 3,
                        maxLines = 6,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_description_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Channel Niche
                    OutlinedTextField(
                        value = form.channelNiche,
                        onValueChange = { txt -> onUpdateForm { it.copy(channelNiche = txt) } },
                        label = { Text(strings.nicheLabel) },
                        placeholder = { Text(strings.nicheHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_niche_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target Country Dropdown
                    ExposedDropdownMenuBox(
                        expanded = countryExpanded,
                        onExpandedChange = { countryExpanded = !countryExpanded }
                    ) {
                        OutlinedTextField(
                            value = form.targetCountry,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.targetCountryLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = ElectricBlueBright) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("target_country_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = countryExpanded,
                            onDismissRequest = { countryExpanded = false }
                        ) {
                            SUPPORTED_COUNTRIES.forEach { country ->
                                DropdownMenuItem(
                                    text = { Text(country) },
                                    onClick = {
                                        onUpdateForm { it.copy(targetCountry = country) }
                                        countryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (form.targetCountry == "Global / Other") {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customCountryText,
                            onValueChange = { txt ->
                                customCountryText = txt
                                if (txt.isNotBlank()) onUpdateForm { it.copy(targetCountry = txt) }
                            },
                            label = { Text("Custom Target Country") },
                            singleLine = true,
                            colors = kawsarTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Language & Category Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = langExpanded,
                            onExpandedChange = { langExpanded = !langExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = form.videoLanguage,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.videoLanguageLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                                colors = kawsarTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("video_language_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = langExpanded,
                                onDismissRequest = { langExpanded = false }
                            ) {
                                VIDEO_LANGUAGES.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text(lang) },
                                        onClick = {
                                            onUpdateForm { it.copy(videoLanguage = lang) }
                                            langExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = catExpanded,
                            onExpandedChange = { catExpanded = !catExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = form.videoCategory,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.videoCategoryLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                                colors = kawsarTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("video_category_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = catExpanded,
                                onDismissRequest = { catExpanded = false }
                            ) {
                                VIDEO_CATEGORIES.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            onUpdateForm { it.copy(videoCategory = cat) }
                                            catExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target Audience
                    OutlinedTextField(
                        value = form.targetAudience,
                        onValueChange = { txt -> onUpdateForm { it.copy(targetAudience = txt) } },
                        label = { Text(strings.targetAudienceLabel) },
                        placeholder = { Text(strings.targetAudienceHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_audience_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Optional Competitor URL
                    OutlinedTextField(
                        value = form.competitorUrl,
                        onValueChange = { txt -> onUpdateForm { it.copy(competitorUrl = txt) } },
                        label = { Text(strings.competitorUrlLabel) },
                        placeholder = { Text(strings.competitorUrlHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("competitor_url_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Optional Video Duration / Timings
                    OutlinedTextField(
                        value = form.videoDurationOrTimings,
                        onValueChange = { txt -> onUpdateForm { it.copy(videoDurationOrTimings = txt) } },
                        label = { Text(strings.durationTimingsLabel) },
                        placeholder = { Text(strings.durationTimingsHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, tint = NeonPurpleBright) },
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_timings_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Additional Instructions
                    OutlinedTextField(
                        value = form.additionalInstructions,
                        onValueChange = { txt -> onUpdateForm { it.copy(additionalInstructions = txt) } },
                        label = { Text(strings.extraInstructionsLabel) },
                        placeholder = { Text(strings.extraInstructionsHint, color = TextSecondary.copy(alpha = 0.6f)) },
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("extra_instructions_input")
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Follow-Up Check + Primary Start CTA
                    OutlinedButton(
                        onClick = {
                            if (form.videoTopic.isBlank()) {
                                showTopicError = true
                            } else {
                                clarificationAnswers.clear()
                                onCheckMissingInfo()
                            }
                        },
                        enabled = !isLoading && followUpState !is AsyncUiState.Loading,
                        border = BorderStroke(1.dp, NeonPurpleBright.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_missing_info_button")
                    ) {
                        if (followUpState is AsyncUiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.checkMissingInfo, color = TextPrimary)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (form.videoTopic.isBlank()) {
                                showTopicError = true
                            } else {
                                onStartResearch("")
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ElectricBlue, NeonPurple)
                                )
                            )
                            .testTag("start_seo_research_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = (reportState as AsyncUiState.Loading).statusMessage,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.startAiSeoResearch,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Follow-Up Clarifying Questions Card (Step 1: Video Understanding Engine)
            item {
                AnimatedVisibility(visible = followUpState is AsyncUiState.Success && followUpState.data.needsClarification) {
                    val data = (followUpState as? AsyncUiState.Success)?.data
                    if (data != null && data.needsClarification) {
                        GlassCard(borderColor = NeonPurpleBright.copy(alpha = 0.6f)) {
                            Text(
                                text = strings.followUpTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = NeonPurpleBright
                            )
                            if (data.summarySoFar.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = data.summarySoFar,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            data.questions.forEachIndexed { idx, q ->
                                Text(
                                    text = "${idx + 1}. $q",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = clarificationAnswers[idx] ?: "",
                                    onValueChange = { ans -> clarificationAnswers[idx] = ans },
                                    placeholder = { Text("Your answer...", color = TextSecondary.copy(alpha = 0.5f)) },
                                    colors = kawsarTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onDismissFollowUp()
                                        onStartResearch("")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.proceedAnyway, color = TextSecondary)
                                }
                                Button(
                                    onClick = {
                                        val joined = data.questions.mapIndexedNotNull { idx, q ->
                                            val a = clarificationAnswers[idx]?.trim().orEmpty()
                                            if (a.isNotBlank()) "$q -> $a" else null
                                        }.joinToString("\n")
                                        onStartResearch(joined)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.applyAnswersAndRun, color = NavyVoid, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Errors
            if (followUpState is AsyncUiState.Error) {
                item {
                    ErrorBanner(message = followUpState.message, onRetry = onCheckMissingInfo)
                }
            }
            if (reportState is AsyncUiState.Error) {
                item {
                    ErrorBanner(message = reportState.message, onRetry = { onStartResearch("") })
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun kawsarTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricBlueBright,
    unfocusedBorderColor = NavyBorder,
    focusedLabelColor = ElectricBlueBright,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricBlueBright,
    focusedContainerColor = NavySurface.copy(alpha = 0.6f),
    unfocusedContainerColor = NavySurface.copy(alpha = 0.4f)
)
