package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.LocalAppStrings
import com.example.core.ReportExporter
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.model.AppLanguage
import com.example.data.model.SeoReport
import com.example.ui.KawsarSeoViewModel
import com.example.ui.components.DeepTelemetryBackground
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.LibrarySettingsScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.ReportHubScreen
import com.example.ui.screens.ReportModule
import com.example.ui.screens.ResearchScreen
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.KawsarSeoTheme
import com.example.ui.theme.NavyBase
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before setContent, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            KawsarSeoTheme {
                KawsarSeoApp()
            }
        }
    }
}

enum class MainNavDestination(
    val routeKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    RESEARCH("research", Icons.Rounded.Search, Icons.Outlined.Search),
    REPORT("report", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    MARKET("market", Icons.Rounded.Public, Icons.Outlined.Public),
    STUDIO("studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    LIBRARY("library", Icons.Rounded.History, Icons.Outlined.History)
}

@Composable
fun KawsarSeoApp(
    viewModel: KawsarSeoViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val historyReports by viewModel.historyReports.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val researchForm by viewModel.researchForm.collectAsStateWithLifecycle()
    val reportGenState by viewModel.reportGenState.collectAsStateWithLifecycle()
    val followUpState by viewModel.followUpState.collectAsStateWithLifecycle()
    val sectionRegenLoading by viewModel.sectionRegenLoading.collectAsStateWithLifecycle()
    val sectionError by viewModel.sectionError.collectAsStateWithLifecycle()
    val thumbnailImages by viewModel.thumbnailImages.collectAsStateWithLifecycle()
    val countryState by viewModel.countryState.collectAsStateWithLifecycle()
    val competitorState by viewModel.competitorState.collectAsStateWithLifecycle()
    val trendingState by viewModel.trendingState.collectAsStateWithLifecycle()
    val converterState by viewModel.converterState.collectAsStateWithLifecycle()
    val ideasState by viewModel.ideasState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingChatText by viewModel.streamingChatText.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    val strings = remember(settings.appLanguage) { stringsFor(settings.appLanguage) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(MainNavDestination.RESEARCH) }
    var activeReportModule by remember { mutableStateOf(ReportModule.OVERVIEW) }
    var marketInitialTab by remember { mutableIntStateOf(0) }
    var libraryInitialTab by remember { mutableIntStateOf(0) }

    var pendingExportReport by remember { mutableStateOf<SeoReport?>(null) }

    val txtSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val rpt = pendingExportReport
        if (uri != null && rpt != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportExporter.writeTextReport(out, rpt)
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("TXT report saved!") }
            }.onFailure { err ->
                scope.launch { snackbarHostState.showSnackbar("Failed to save TXT: ${err.localizedMessage}") }
            }
        }
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val rpt = pendingExportReport
        if (uri != null && rpt != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportExporter.writePdfReport(out, rpt)
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("PDF report saved!") }
            }.onFailure { err ->
                scope.launch { snackbarHostState.showSnackbar("Failed to save PDF: ${err.localizedMessage}") }
            }
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Kawsar SEO", text))
        scope.launch { snackbarHostState.showSnackbar(strings.copiedToast) }
    }

    if (currentTab != MainNavDestination.RESEARCH) {
        BackHandler {
            currentTab = MainNavDestination.RESEARCH
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        DeepTelemetryBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                val navLabels = mapOf(
                    MainNavDestination.RESEARCH to strings.navResearch,
                    MainNavDestination.REPORT to strings.navReport,
                    MainNavDestination.MARKET to strings.navMarket,
                    MainNavDestination.STUDIO to strings.navStudio,
                    MainNavDestination.LIBRARY to strings.navLibrary
                )

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Surface(
                            color = NavyBase.copy(alpha = 0.92f),
                            border = BorderStroke(0.5.dp, NavyBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.kawsar_seo_icon_1796570324942),
                                        contentDescription = "Kawsar SEO Logo",
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.brandHeader,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Gemini AI Studio",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlueBright
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NavySurface,
                                        border = BorderStroke(1.dp, NavyBorder),
                                        modifier = Modifier
                                            .clickable {
                                                val next = if (settings.appLanguage == AppLanguage.BENGALI) {
                                                    AppLanguage.ENGLISH
                                                } else {
                                                    AppLanguage.BENGALI
                                                }
                                                viewModel.setAppLanguage(next)
                                            }
                                            .testTag("top_language_toggle")
                                    ) {
                                        Text(
                                            text = if (settings.appLanguage == AppLanguage.BENGALI) "বাংলা / EN" else "EN / বাংলা",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonPurpleBright,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            libraryInitialTab = 1
                                            currentTab = MainNavDestination.LIBRARY
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("top_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = strings.sectionSettings,
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar(
                                containerColor = NavyBase.copy(alpha = 0.96f),
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainNavDestination.entries.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (dest == MainNavDestination.LIBRARY) libraryInitialTab = 0
                                            currentTab = dest
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = navLabels[dest]
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = navLabels[dest] ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricBlueBright,
                                            selectedTextColor = ElectricBlueBright,
                                            indicatorColor = ElectricBlueContainer,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.routeKey}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen) {
                            NavigationRail(
                                containerColor = NavyBase.copy(alpha = 0.95f),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainNavDestination.entries.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            if (dest == MainNavDestination.LIBRARY) libraryInitialTab = 0
                                            currentTab = dest
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = navLabels[dest]
                                            )
                                        },
                                        label = { Text(navLabels[dest] ?: "", maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricBlueBright,
                                            selectedTextColor = ElectricBlueBright,
                                            indicatorColor = ElectricBlueContainer,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                MainNavDestination.RESEARCH -> ResearchScreen(
                                    form = researchForm,
                                    appLanguage = settings.appLanguage,
                                    reportState = reportGenState,
                                    followUpState = followUpState,
                                    onUpdateForm = viewModel::updateForm,
                                    onCheckMissingInfo = viewModel::checkMissingInfoBeforeResearch,
                                    onStartResearch = { clarification ->
                                        viewModel.startAiSeoResearch(clarification) {
                                            activeReportModule = ReportModule.OVERVIEW
                                            currentTab = MainNavDestination.REPORT
                                        }
                                    },
                                    onDismissFollowUp = viewModel::dismissFollowUp,
                                    onQuickJumpModule = { key ->
                                        when (key) {
                                            "titles" -> {
                                                activeReportModule = ReportModule.TITLES
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "description" -> {
                                                activeReportModule = ReportModule.DESCRIPTION
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "keywords" -> {
                                                activeReportModule = ReportModule.KEYWORDS
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "hashtags" -> {
                                                activeReportModule = ReportModule.HASHTAGS
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "tags" -> {
                                                activeReportModule = ReportModule.TAGS
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "thumbnails" -> {
                                                activeReportModule = ReportModule.THUMBNAILS
                                                currentTab = MainNavDestination.REPORT
                                            }
                                            "competitor" -> {
                                                marketInitialTab = 0
                                                currentTab = MainNavDestination.MARKET
                                            }
                                            "country" -> {
                                                marketInitialTab = 1
                                                currentTab = MainNavDestination.MARKET
                                            }
                                            "history" -> {
                                                libraryInitialTab = 0
                                                currentTab = MainNavDestination.LIBRARY
                                            }
                                            "settings" -> {
                                                libraryInitialTab = 1
                                                currentTab = MainNavDestination.LIBRARY
                                            }
                                        }
                                    }
                                )

                                MainNavDestination.REPORT -> ReportHubScreen(
                                    report = activeReport,
                                    activeModule = activeReportModule,
                                    sectionRegenLoading = sectionRegenLoading,
                                    sectionError = sectionError,
                                    thumbnailImages = thumbnailImages,
                                    onSelectModule = { activeReportModule = it },
                                    onGoToResearch = { currentTab = MainNavDestination.RESEARCH },
                                    onCopyText = ::copyToClipboard,
                                    onRegenerateSection = viewModel::regenerateSection,
                                    onEditTitle = viewModel::updateTitleAt,
                                    onEditDescription = viewModel::updateDescriptionText,
                                    onEditTags = viewModel::updateTagsFromCommaText,
                                    onEditHashtags = viewModel::updateHashtagsFromText,
                                    onGenerateThumbnailPreview = viewModel::generateThumbnailPreview,
                                    onExportTxt = { rpt ->
                                        pendingExportReport = rpt
                                        val safeName = rpt.request.videoTopic.take(24).replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "kawsar_seo" }
                                        txtSaveLauncher.launch("${safeName}_seo_report.txt")
                                    },
                                    onExportPdf = { rpt ->
                                        pendingExportReport = rpt
                                        val safeName = rpt.request.videoTopic.take(24).replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "kawsar_seo" }
                                        pdfSaveLauncher.launch("${safeName}_seo_report.pdf")
                                    },
                                    onShareReport = { rpt ->
                                        runCatching {
                                            val shareIntent = ReportExporter.createShareIntent(context, rpt, isPdf = true)
                                            context.startActivity(Intent.createChooser(shareIntent, strings.shareReport))
                                        }.onFailure { err ->
                                            scope.launch { snackbarHostState.showSnackbar("Share failed: ${err.localizedMessage}") }
                                        }
                                    },
                                    onDismissSectionError = viewModel::clearSectionError
                                )

                                MainNavDestination.MARKET -> MarketScreen(
                                    initialTab = marketInitialTab,
                                    defaultCountry = researchForm.targetCountry,
                                    defaultNiche = researchForm.channelNiche,
                                    defaultTopic = researchForm.videoTopic,
                                    competitorState = competitorState,
                                    countryState = countryState,
                                    trendingState = trendingState,
                                    onAnalyzeCompetitor = viewModel::runCompetitorAnalysis,
                                    onAnalyzeCountry = viewModel::runCountryResearch,
                                    onResearchTrending = viewModel::runTrendingTopicsResearch,
                                    onUseTopicForSeo = { chosenTopic ->
                                        viewModel.updateForm { it.copy(videoTopic = chosenTopic) }
                                        currentTab = MainNavDestination.RESEARCH
                                    }
                                )

                                MainNavDestination.STUDIO -> AiStudioScreen(
                                    defaultCountry = researchForm.targetCountry,
                                    defaultNiche = researchForm.channelNiche,
                                    chatMessages = chatMessages,
                                    streamingText = streamingChatText,
                                    chatError = chatError,
                                    converterState = converterState,
                                    ideasState = ideasState,
                                    onSendChat = viewModel::sendAssistantMessage,
                                    onClearChat = viewModel::clearChat,
                                    onRunConversion = viewModel::runSeoConversion,
                                    onGenerateIdeas = viewModel::runVideoIdeaGenerator,
                                    onCopyText = ::copyToClipboard,
                                    onUseIdeaInResearch = { ideaTitle ->
                                        viewModel.updateForm { it.copy(videoTopic = ideaTitle) }
                                        currentTab = MainNavDestination.RESEARCH
                                    }
                                )

                                MainNavDestination.LIBRARY -> LibrarySettingsScreen(
                                    initialTab = libraryInitialTab,
                                    historyReports = historyReports,
                                    settings = settings,
                                    onSelectHistoryReport = { rpt ->
                                        viewModel.selectHistoryReport(rpt)
                                        activeReportModule = ReportModule.OVERVIEW
                                        currentTab = MainNavDestination.REPORT
                                    },
                                    onDeleteHistory = viewModel::deleteHistoryReport,
                                    onClearAllHistory = viewModel::clearAllHistory,
                                    onSetLanguage = viewModel::setAppLanguage,
                                    onSetModel = viewModel::setSelectedModel,
                                    onSetGrounding = viewModel::setSearchGrounding,
                                    onSetDefaultCountry = viewModel::setDefaultCountry,
                                    onSetDefaultVideoType = viewModel::setDefaultVideoType
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
