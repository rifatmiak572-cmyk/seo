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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.local.UserSettings
import com.example.data.model.AiModelOption
import com.example.data.model.AppLanguage
import com.example.data.model.SeoReport
import com.example.data.model.VideoType
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibrarySettingsScreen(
    initialTab: Int = 0,
    historyReports: List<SeoReport>,
    settings: UserSettings,
    onSelectHistoryReport: (SeoReport) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetModel: (String) -> Unit,
    onSetGrounding: (Boolean) -> Unit,
    onSetDefaultCountry: (String) -> Unit,
    onSetDefaultVideoType: (VideoType) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredHistory = remember(historyReports, searchQuery) {
        if (searchQuery.isBlank()) historyReports
        else historyReports.filter {
            it.request.videoTopic.contains(searchQuery, ignoreCase = true) ||
                it.request.targetCountry.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val tabs = listOf(strings.sectionHistory, strings.sectionSettings)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("library_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricBlueBright) },
                        placeholder = { Text("Search saved SEO reports...", color = TextSecondary.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = kawsarTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("history_search_input")
                    )
                }

                if (historyReports.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onClearAllHistory,
                                border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRose)
                            ) {
                                Text(strings.clearHistory)
                            }
                        }
                    }
                }

                if (filteredHistory.isEmpty()) {
                    item {
                        GlassCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = ElectricBlueBright, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(strings.historyEmptyTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(strings.historyEmptyDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                } else {
                    items(filteredHistory, key = { it.id }) { report ->
                        val dateStr = remember(report.createdAtMillis) {
                            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(report.createdAtMillis))
                        }
                        GlassCard(
                            modifier = Modifier
                                .clickable { onSelectHistoryReport(report) }
                                .testTag("history_item_${report.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(report.request.videoTopic, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${report.request.targetCountry} • ${report.request.videoType.apiLabel} • $dateStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = VerifiedEmerald.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${report.scoreBreakdown.overallScore}/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VerifiedEmerald,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteHistory(report.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ErrorRose)
                                }
                            }
                        }
                    }
                }
            } else {
                // SETTINGS TAB
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = ElectricBlueBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.languageSettingTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.appLanguage == lang,
                                    onClick = { onSetLanguage(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("setting_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = NeonPurpleBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.modelSettingTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AiModelOption.entries.forEach { opt ->
                            val selected = settings.selectedModelId == opt.modelId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricBlueBright.copy(alpha = 0.12f) else NavySurface,
                                border = BorderStroke(1.dp, if (selected) ElectricBlueBright else NavyBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onSetModel(opt.modelId) }
                                    .testTag("setting_model_${opt.modelId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { onSetModel(opt.modelId) })
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (settings.appLanguage == AppLanguage.BENGALI) opt.labelBn else opt.labelEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                        Text(opt.badge, style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.groundingSettingTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(strings.groundingSettingDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.useSearchGrounding,
                                onCheckedChange = onSetGrounding,
                                modifier = Modifier.testTag("setting_grounding_switch")
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(strings.defaultVideoTypeTitle, style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VideoType.entries.forEach { vt ->
                                FilterChip(
                                    selected = settings.defaultVideoType == vt,
                                    onClick = { onSetDefaultVideoType(vt) },
                                    label = { Text(vt.apiLabel) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(strings.defaultCountryTitle, style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Bangladesh", "India", "United States", "United Kingdom").forEach { c ->
                                FilterChip(
                                    selected = settings.defaultCountry == c,
                                    onClick = { onSetDefaultCountry(c) },
                                    label = { Text(c) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
