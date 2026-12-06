package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KawsarSeoDatabase
import com.example.data.local.SeoHistoryRepository
import com.example.data.local.SettingsRepository
import com.example.data.local.UserSettings
import com.example.data.model.AppLanguage
import com.example.data.model.AsyncUiState
import com.example.data.model.ChatMessage
import com.example.data.model.CompetitorAnalysisResult
import com.example.data.model.CountryResearchResult
import com.example.data.model.FollowUpQuestionResult
import com.example.data.model.HashtagPackage
import com.example.data.model.SeoConversionResult
import com.example.data.model.SeoReport
import com.example.data.model.SeoResearchRequest
import com.example.data.model.TagPackage
import com.example.data.model.TrendingTopicsResult
import com.example.data.model.VideoIdeaItem
import com.example.data.model.VideoType
import com.example.data.remote.GeminiSeoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "KawsarSeoViewModel"

class KawsarSeoViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val historyRepo = SeoHistoryRepository(
        KawsarSeoDatabase.getInstance(application).seoHistoryDao()
    )
    private val aiRepo = GeminiSeoRepository()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val historyReports: StateFlow<List<SeoReport>> = historyRepo.historyReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _researchForm = MutableStateFlow(SeoResearchRequest())
    val researchForm: StateFlow<SeoResearchRequest> = _researchForm.asStateFlow()

    private val _activeReport = MutableStateFlow<SeoReport?>(null)
    val activeReport: StateFlow<SeoReport?> = _activeReport.asStateFlow()

    private val _reportGenState = MutableStateFlow<AsyncUiState<SeoReport>>(AsyncUiState.Idle)
    val reportGenState: StateFlow<AsyncUiState<SeoReport>> = _reportGenState.asStateFlow()

    private val _followUpState = MutableStateFlow<AsyncUiState<FollowUpQuestionResult>>(AsyncUiState.Idle)
    val followUpState: StateFlow<AsyncUiState<FollowUpQuestionResult>> = _followUpState.asStateFlow()

    private val _sectionRegenLoading = MutableStateFlow<String?>(null)
    val sectionRegenLoading: StateFlow<String?> = _sectionRegenLoading.asStateFlow()

    private val _sectionError = MutableStateFlow<String?>(null)
    val sectionError: StateFlow<String?> = _sectionError.asStateFlow()

    private val _thumbnailImages = MutableStateFlow<Map<Int, AsyncUiState<Bitmap>>>(emptyMap())
    val thumbnailImages: StateFlow<Map<Int, AsyncUiState<Bitmap>>> = _thumbnailImages.asStateFlow()

    private val _countryState = MutableStateFlow<AsyncUiState<CountryResearchResult>>(AsyncUiState.Idle)
    val countryState: StateFlow<AsyncUiState<CountryResearchResult>> = _countryState.asStateFlow()

    private val _competitorState = MutableStateFlow<AsyncUiState<CompetitorAnalysisResult>>(AsyncUiState.Idle)
    val competitorState: StateFlow<AsyncUiState<CompetitorAnalysisResult>> = _competitorState.asStateFlow()

    private val _trendingState = MutableStateFlow<AsyncUiState<TrendingTopicsResult>>(AsyncUiState.Idle)
    val trendingState: StateFlow<AsyncUiState<TrendingTopicsResult>> = _trendingState.asStateFlow()

    private val _converterState = MutableStateFlow<AsyncUiState<SeoConversionResult>>(AsyncUiState.Idle)
    val converterState: StateFlow<AsyncUiState<SeoConversionResult>> = _converterState.asStateFlow()

    private val _ideasState = MutableStateFlow<AsyncUiState<List<VideoIdeaItem>>>(AsyncUiState.Idle)
    val ideasState: StateFlow<AsyncUiState<List<VideoIdeaItem>>> = _ideasState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingChatText = MutableStateFlow<String?>(null)
    val streamingChatText: StateFlow<String?> = _streamingChatText.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = settingsRepo.settingsFlow.first()
            _researchForm.update {
                it.copy(
                    targetCountry = initial.defaultCountry,
                    videoType = initial.defaultVideoType,
                    modelId = initial.selectedModelId,
                    useSearchGrounding = initial.useSearchGrounding
                )
            }
        }
    }

    fun updateForm(transform: (SeoResearchRequest) -> SeoResearchRequest) {
        _researchForm.update(transform)
    }

    fun clearSectionError() {
        _sectionError.value = null
    }

    fun dismissFollowUp() {
        _followUpState.value = AsyncUiState.Idle
    }

    // ------------------------------------------------------------------------
    // STEP 1 FOLLOW-UP CHECK & FULL SEO RESEARCH
    // ------------------------------------------------------------------------
    fun checkMissingInfoBeforeResearch() {
        val currentSettings = settings.value
        val req = _researchForm.value.copy(
            modelId = currentSettings.selectedModelId,
            useSearchGrounding = currentSettings.useSearchGrounding
        )
        if (req.videoTopic.isBlank()) return

        viewModelScope.launch {
            _followUpState.value = AsyncUiState.Loading(
                if (currentSettings.appLanguage == AppLanguage.BENGALI) "ভিডিওর তথ্য যাচাই হচ্ছে..." else "Analyzing video details..."
            )
            try {
                val res = aiRepo.checkMissingInfo(req, currentSettings.appLanguage)
                _followUpState.value = AsyncUiState.Success(res)
                if (!res.needsClarification) {
                    startAiSeoResearch()
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Follow-up check timed out", e)
                _followUpState.value = AsyncUiState.Error("Request timed out. You can still run SEO research directly.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Follow-up check failed", e)
                _followUpState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to check video details.")
            }
        }
    }

    fun startAiSeoResearch(
        extraClarificationText: String = "",
        onSuccessNavigate: () -> Unit = {}
    ) {
        val currentSettings = settings.value
        val mergedInstructions = buildString {
            if (_researchForm.value.additionalInstructions.isNotBlank()) {
                append(_researchForm.value.additionalInstructions.trim())
            }
            if (extraClarificationText.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append("Creator Clarifications:\n")
                append(extraClarificationText.trim())
            }
        }
        val req = _researchForm.value.copy(
            additionalInstructions = mergedInstructions,
            modelId = currentSettings.selectedModelId,
            useSearchGrounding = currentSettings.useSearchGrounding
        )
        if (req.videoTopic.isBlank()) return
        _followUpState.value = AsyncUiState.Idle

        viewModelScope.launch {
            _reportGenState.value = AsyncUiState.Loading(
                if (currentSettings.appLanguage == AppLanguage.BENGALI) {
                    "Gemini AI গবেষণা শুরু করছে..."
                } else {
                    "Starting Gemini AI SEO research..."
                }
            )
            try {
                val report = aiRepo.generateFullSeoReport(
                    request = req,
                    uiLanguage = currentSettings.appLanguage,
                    onStatus = { status ->
                        _reportGenState.value = AsyncUiState.Loading(status)
                    }
                )
                historyRepo.saveReport(report)
                _activeReport.value = report
                _thumbnailImages.value = emptyMap()
                _reportGenState.value = AsyncUiState.Success(report)
                onSuccessNavigate()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "SEO research timed out", e)
                _reportGenState.value = AsyncUiState.Error("SEO research timed out after fallback. Please try again or switch to Flash-Lite in Settings.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SEO research failed", e)
                _reportGenState.value = AsyncUiState.Error(e.localizedMessage ?: "SEO research failed.")
            }
        }
    }

    // ------------------------------------------------------------------------
    // PER-SECTION REGENERATE & EDIT
    // ------------------------------------------------------------------------
    fun regenerateSection(sectionKey: String) {
        val report = _activeReport.value ?: return
        val lang = settings.value.appLanguage
        viewModelScope.launch {
            _sectionRegenLoading.value = sectionKey
            _sectionError.value = null
            try {
                val updated = when (sectionKey) {
                    "titles" -> report.copy(titles = aiRepo.regenerateTitles(report, lang))
                    "description" -> report.copy(description = aiRepo.regenerateDescription(report, lang))
                    "keywords" -> report.copy(keywords = aiRepo.regenerateKeywords(report, lang))
                    "hashtags" -> report.copy(hashtags = aiRepo.regenerateHashtags(report, lang))
                    "tags" -> report.copy(tags = aiRepo.regenerateTags(report, lang))
                    "thumbnails" -> {
                        _thumbnailImages.value = emptyMap()
                        report.copy(thumbnailConcepts = aiRepo.regenerateThumbnails(report, lang))
                    }
                    else -> report
                }
                _activeReport.value = updated
                historyRepo.saveReport(updated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Section regeneration timed out: $sectionKey", e)
                _sectionError.value = "Regeneration timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Section regeneration failed: $sectionKey", e)
                _sectionError.value = e.localizedMessage ?: "Failed to regenerate section."
            } finally {
                _sectionRegenLoading.value = null
            }
        }
    }

    fun updateDescriptionText(newFullText: String) {
        val report = _activeReport.value ?: return
        val updated = report.copy(
            description = report.description.copy(fullReadyToPublish = newFullText)
        )
        saveEditedReport(updated)
    }

    fun updateTitleAt(index: Int, newTitle: String) {
        val report = _activeReport.value ?: return
        if (index !in report.titles.indices) return
        val mutable = report.titles.toMutableList()
        mutable[index] = mutable[index].copy(title = newTitle)
        saveEditedReport(report.copy(titles = mutable))
    }

    fun updateTagsFromCommaText(commaText: String) {
        val report = _activeReport.value ?: return
        val list = commaText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val updatedTags = TagPackage(
            mainTopicTags = list,
            relatedTopicTags = emptyList(),
            longTailTags = emptyList(),
            languageSpecificTags = emptyList(),
            countrySpecificTags = emptyList()
        )
        saveEditedReport(report.copy(tags = updatedTags))
    }

    fun updateHashtagsFromText(text: String) {
        val report = _activeReport.value ?: return
        val parsed = text.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
        val updated = HashtagPackage(primaryHashtags = parsed)
        saveEditedReport(report.copy(hashtags = updated))
    }

    private fun saveEditedReport(updated: SeoReport) {
        _activeReport.value = updated
        viewModelScope.launch {
            historyRepo.saveReport(updated)
        }
    }

    // ------------------------------------------------------------------------
    // THUMBNAIL STUDIO 16:9 IMAGE GENERATION
    // ------------------------------------------------------------------------
    fun generateThumbnailPreview(conceptIndex: Int, prompt: String) {
        viewModelScope.launch {
            _thumbnailImages.update { it + (conceptIndex to AsyncUiState.Loading("Synthesizing 16:9 preview...")) }
            try {
                val bitmap = aiRepo.generateThumbnailImage(prompt)
                if (bitmap != null) {
                    _thumbnailImages.update { it + (conceptIndex to AsyncUiState.Success(bitmap)) }
                } else {
                    _thumbnailImages.update { it + (conceptIndex to AsyncUiState.Error("No image returned by Nano Banana model.")) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Thumbnail generation timed out", e)
                _thumbnailImages.update { it + (conceptIndex to AsyncUiState.Error("Image generation timed out after 60s.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Thumbnail generation failed", e)
                _thumbnailImages.update {
                    it + (conceptIndex to AsyncUiState.Error(e.localizedMessage ?: "Thumbnail generation failed."))
                }
            }
        }
    }

    // ------------------------------------------------------------------------
    // MARKET INTELLIGENCE: COUNTRY, COMPETITOR, TRENDING
    // ------------------------------------------------------------------------
    fun runCountryResearch(country: String, niche: String, topic: String) {
        val s = settings.value
        viewModelScope.launch {
            _countryState.value = AsyncUiState.Loading()
            try {
                val res = aiRepo.analyzeCountry(country, niche, topic, s.appLanguage, s.selectedModelId, s.useSearchGrounding)
                _countryState.value = AsyncUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _countryState.value = AsyncUiState.Error("Country research timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Country research failed", e)
                _countryState.value = AsyncUiState.Error(e.localizedMessage ?: "Country research failed.")
            }
        }
    }

    fun runCompetitorAnalysis(url: String, userTopic: String, country: String) {
        if (url.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            _competitorState.value = AsyncUiState.Loading()
            try {
                val res = aiRepo.analyzeCompetitor(url, userTopic, country, s.appLanguage, s.selectedModelId, s.useSearchGrounding)
                _competitorState.value = AsyncUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _competitorState.value = AsyncUiState.Error("Competitor analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Competitor analysis failed", e)
                _competitorState.value = AsyncUiState.Error(e.localizedMessage ?: "Competitor analysis failed.")
            }
        }
    }

    fun runTrendingTopicsResearch(niche: String, country: String) {
        if (niche.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            _trendingState.value = AsyncUiState.Loading()
            try {
                val res = aiRepo.researchTrendingTopics(niche, country, s.appLanguage, s.selectedModelId, s.useSearchGrounding)
                _trendingState.value = AsyncUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _trendingState.value = AsyncUiState.Error("Trending topic research timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trending topic research failed", e)
                _trendingState.value = AsyncUiState.Error(e.localizedMessage ?: "Trending topic research failed.")
            }
        }
    }

    // ------------------------------------------------------------------------
    // AI STUDIO: CONVERTER, IDEAS, ASSISTANT CHAT
    // ------------------------------------------------------------------------
    fun runSeoConversion(sourceText: String, bnToEn: Boolean, country: String) {
        if (sourceText.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            _converterState.value = AsyncUiState.Loading()
            try {
                val res = aiRepo.convertSeoLanguage(sourceText, bnToEn, country, s.appLanguage, s.selectedModelId)
                _converterState.value = AsyncUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _converterState.value = AsyncUiState.Error("Conversion timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Conversion failed", e)
                _converterState.value = AsyncUiState.Error(e.localizedMessage ?: "SEO conversion failed.")
            }
        }
    }

    fun runVideoIdeaGenerator(niche: String, country: String, videoLanguage: String) {
        if (niche.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            _ideasState.value = AsyncUiState.Loading()
            try {
                val res = aiRepo.generateVideoIdeas(niche, country, videoLanguage, s.appLanguage, s.selectedModelId)
                _ideasState.value = AsyncUiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _ideasState.value = AsyncUiState.Error("Idea generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Idea generation failed", e)
                _ideasState.value = AsyncUiState.Error(e.localizedMessage ?: "Failed to generate video ideas.")
            }
        }
    }

    fun sendAssistantMessage(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return
        val s = settings.value
        val previousHistory = _chatMessages.value
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        _chatMessages.value = previousHistory + userMsg
        _chatError.value = null
        _streamingChatText.value = ""

        viewModelScope.launch {
            try {
                val (reply, sources) = aiRepo.streamAssistantReply(
                    history = previousHistory,
                    userMessage = trimmed,
                    uiLanguage = s.appLanguage,
                    modelId = s.selectedModelId,
                    useGrounding = s.useSearchGrounding,
                    onChunk = { partial -> _streamingChatText.value = partial }
                )
                _streamingChatText.value = null
                if (reply.isNotBlank()) {
                    val botMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply,
                        sources = sources
                    )
                    _chatMessages.update { it + botMsg }
                } else {
                    _chatError.value = "Assistant returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                _streamingChatText.value = null
                _chatError.value = "Assistant timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant chat failed", e)
                _streamingChatText.value = null
                _chatError.value = e.localizedMessage ?: "Assistant request failed."
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        _chatError.value = null
        _streamingChatText.value = null
    }

    // ------------------------------------------------------------------------
    // HISTORY & SETTINGS
    // ------------------------------------------------------------------------
    fun selectHistoryReport(report: SeoReport) {
        _activeReport.value = report
        _thumbnailImages.value = emptyMap()
        _reportGenState.value = AsyncUiState.Success(report)
    }

    fun deleteHistoryReport(id: String) {
        viewModelScope.launch {
            historyRepo.deleteReport(id)
            if (_activeReport.value?.id == id) {
                _activeReport.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.clearAll()
            _activeReport.value = null
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(language) }
    }

    fun setSelectedModel(modelId: String) {
        viewModelScope.launch {
            settingsRepo.setModelId(modelId)
            _researchForm.update { it.copy(modelId = modelId) }
        }
    }

    fun setDefaultCountry(country: String) {
        viewModelScope.launch {
            settingsRepo.setDefaultCountry(country)
            _researchForm.update { it.copy(targetCountry = country) }
        }
    }

    fun setDefaultVideoType(videoType: VideoType) {
        viewModelScope.launch {
            settingsRepo.setDefaultVideoType(videoType)
            _researchForm.update { it.copy(videoType = videoType) }
        }
    }

    fun setSearchGrounding(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setUseSearchGrounding(enabled)
            _researchForm.update { it.copy(useSearchGrounding = enabled) }
        }
    }
}
