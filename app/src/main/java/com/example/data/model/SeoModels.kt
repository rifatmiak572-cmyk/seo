package com.example.data.model

import com.squareup.moshi.JsonClass

enum class VideoType(val apiLabel: String) {
    LONG("Long Video"),
    SHORTS("Shorts")
}

enum class AppLanguage(val code: String, val displayName: String) {
    BENGALI("bn", "বাংলা (Bengali)"),
    ENGLISH("en", "English")
}

enum class AiModelOption(
    val modelId: String,
    val labelBn: String,
    val labelEn: String,
    val badge: String,
    val isFastTier: Boolean
) {
    GEMINI_PRO_CLASS(
        modelId = "gemini-4-hydrogen",
        labelBn = "Gemini 4 Hydrogen (গভীর SEO গবেষণা)",
        labelEn = "Gemini 4 Hydrogen (Deep SEO Research)",
        badge = "PRO-CLASS",
        isFastTier = false
    ),
    GEMINI_FLASH_BALANCED(
        modelId = "gemini-3.8-flash",
        labelBn = "Gemini 3.8 Flash (ব্যালেন্সড)",
        labelEn = "Gemini 3.8 Flash (Balanced)",
        badge = "BALANCED",
        isFastTier = false
    ),
    GEMINI_FLASH_FAST(
        modelId = "gemini-3.5-flash-lite",
        labelBn = "Gemini 3.5 Flash-Lite (দ্রুত জেনারেশন)",
        labelEn = "Gemini 3.5 Flash-Lite (Fast Generation)",
        badge = "FLASH-FAST",
        isFastTier = true
    );

    companion object {
        fun fromId(id: String): AiModelOption =
            entries.firstOrNull { it.modelId == id } ?: GEMINI_PRO_CLASS
    }
}

@JsonClass(generateAdapter = true)
data class SeoResearchRequest(
    val videoTopic: String = "",
    val videoDescription: String = "",
    val channelNiche: String = "",
    val targetCountry: String = "Bangladesh",
    val videoLanguage: String = "Bengali",
    val videoCategory: String = "Education / Tech",
    val videoType: VideoType = VideoType.LONG,
    val targetAudience: String = "",
    val competitorUrl: String = "",
    val videoDurationOrTimings: String = "",
    val additionalInstructions: String = "",
    val modelId: String = AiModelOption.GEMINI_PRO_CLASS.modelId,
    val useSearchGrounding: Boolean = true
)

@JsonClass(generateAdapter = true)
data class FollowUpQuestionResult(
    val needsClarification: Boolean = false,
    val summarySoFar: String = "",
    val questions: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TitleSuggestion(
    val title: String = "",
    val category: String = "",
    val targetKeyword: String = "",
    val searchIntent: String = "",
    val curiosityFactor: String = "",
    val readability: String = "",
    val score: Int = 80,
    val scoreExplanation: String = "",
    val strengths: String = "",
    val weaknesses: String = "",
    val isTopRecommended: Boolean = false,
    val topReason: String = "",
    val languageTag: String = "bn"
)

@JsonClass(generateAdapter = true)
data class DescriptionPackage(
    val openingHook: String = "",
    val videoIntroduction: String = "",
    val mainExplanation: String = "",
    val primaryKeywordsIncluded: List<String> = emptyList(),
    val secondaryKeywordsIncluded: List<String> = emptyList(),
    val engagementQuestion: String = "",
    val callToAction: String = "",
    val chaptersSection: String = "",
    val hashtagsLine: String = "",
    val fullReadyToPublish: String = ""
)

@JsonClass(generateAdapter = true)
data class KeywordItem(
    val keyword: String = "",
    val group: String = "Primary",
    val searchRelevance: String = "High",
    val competitionEstimate: String = "Data unavailable",
    val searchIntent: String = "Informational",
    val opportunityLevel: String = "Estimated Opportunity",
    val epistemicTag: String = "Estimated Opportunity",
    val researchSourceAndDate: String = "Gemini SEO Analysis"
)

@JsonClass(generateAdapter = true)
data class HashtagPackage(
    val primaryHashtags: List<String> = emptyList(),
    val nicheHashtags: List<String> = emptyList(),
    val broadHashtags: List<String> = emptyList(),
    val countryHashtags: List<String> = emptyList(),
    val shortsHashtags: List<String> = emptyList()
) {
    fun allUnique(): List<String> =
        (primaryHashtags + nicheHashtags + broadHashtags + countryHashtags + shortsHashtags)
            .map { if (it.startsWith("#")) it.trim() else "#${it.trim()}" }
            .filter { it.length > 1 }
            .distinct()
}

@JsonClass(generateAdapter = true)
data class TagPackage(
    val mainTopicTags: List<String> = emptyList(),
    val relatedTopicTags: List<String> = emptyList(),
    val longTailTags: List<String> = emptyList(),
    val languageSpecificTags: List<String> = emptyList(),
    val countrySpecificTags: List<String> = emptyList()
) {
    fun allJoinedWithinLimit(limit: Int = 500): String {
        val all = (mainTopicTags + relatedTopicTags + longTailTags + languageSpecificTags + countrySpecificTags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val sb = StringBuilder()
        for (tag in all) {
            val candidate = if (sb.isEmpty()) tag else "$sb, $tag"
            if (candidate.length <= limit) {
                if (sb.isNotEmpty()) sb.append(", ")
                sb.append(tag)
            }
        }
        return sb.toString()
    }

    fun allList(): List<String> =
        (mainTopicTags + relatedTopicTags + longTailTags + languageSpecificTags + countrySpecificTags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
}

@JsonClass(generateAdapter = true)
data class ThumbnailConcept(
    val conceptNumber: Int = 1,
    val headline: String = "",
    val visualConcept: String = "",
    val backgroundIdea: String = "",
    val composition: String = "",
    val subjectPlacement: String = "",
    val textPlacement: String = "",
    val colorPaletteHex: List<String> = listOf("#0B1120", "#3B82F6", "#FACC15"),
    val colorCombinationDesc: String = "",
    val emotionOrHook: String = "",
    val aiImagePrompt: String = "",
    val aspectRatio: String = "16:9"
)

@JsonClass(generateAdapter = true)
data class ScoreCategoryItem(
    val name: String = "",
    val score: Int = 0,
    val reason: String = ""
)

@JsonClass(generateAdapter = true)
data class SeoScoreBreakdown(
    val overallScore: Int = 0,
    val titleRelevance: ScoreCategoryItem = ScoreCategoryItem("Title Relevance", 0, ""),
    val keywordRelevance: ScoreCategoryItem = ScoreCategoryItem("Keyword Relevance", 0, ""),
    val descriptionQuality: ScoreCategoryItem = ScoreCategoryItem("Description Quality", 0, ""),
    val topicConsistency: ScoreCategoryItem = ScoreCategoryItem("Topic Consistency", 0, ""),
    val hashtagRelevance: ScoreCategoryItem = ScoreCategoryItem("Hashtag Relevance", 0, ""),
    val audienceTargeting: ScoreCategoryItem = ScoreCategoryItem("Audience Targeting", 0, ""),
    val thumbnailQuality: ScoreCategoryItem = ScoreCategoryItem("Thumbnail Concept Quality", 0, ""),
    val disclaimer: String = "This is Kawsar SEO's estimated optimization score, not an official YouTube ranking score."
) {
    fun asList(): List<ScoreCategoryItem> = listOf(
        titleRelevance,
        keywordRelevance,
        descriptionQuality,
        topicConsistency,
        hashtagRelevance,
        audienceTargeting,
        thumbnailQuality
    )
}

@JsonClass(generateAdapter = true)
data class GroundingSourceItem(
    val title: String = "",
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class SeoReport(
    val id: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val modelUsed: String = AiModelOption.GEMINI_PRO_CLASS.modelId,
    val request: SeoResearchRequest = SeoResearchRequest(),
    val videoUnderstanding: String = "",
    val recommendedAudience: String = "",
    val titles: List<TitleSuggestion> = emptyList(),
    val description: DescriptionPackage = DescriptionPackage(),
    val keywords: List<KeywordItem> = emptyList(),
    val hashtags: HashtagPackage = HashtagPackage(),
    val tags: TagPackage = TagPackage(),
    val thumbnailConcepts: List<ThumbnailConcept> = emptyList(),
    val competitorInsights: String = "",
    val seoImprovements: List<String> = emptyList(),
    val publishingStrategy: String = "",
    val scoreBreakdown: SeoScoreBreakdown = SeoScoreBreakdown(),
    val verifiedSummary: List<String> = emptyList(),
    val estimatedOpportunities: List<String> = emptyList(),
    val aiSuggestions: List<String> = emptyList(),
    val groundingSources: List<GroundingSourceItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CountryResearchResult(
    val country: String = "",
    val targetAudienceLanguage: String = "",
    val localSearchPhrases: List<String> = emptyList(),
    val culturalRelevance: String = "",
    val localKeywordVariations: List<String> = emptyList(),
    val audienceInterests: List<String> = emptyList(),
    val regionalCompetitionNote: String = "",
    val bestPublishingTimesWithTimezone: List<String> = emptyList(),
    val epistemicDisclaimer: String = "",
    val sources: List<GroundingSourceItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CompetitorAnalysisResult(
    val urlAnalyzed: String = "",
    val fetchedPublicTitle: String = "",
    val fetchedAuthorName: String = "",
    val fetchedThumbnailUrl: String = "",
    val videoTopicSummary: String = "",
    val titlePatternAnalysis: String = "",
    val descriptionStructureNotes: String = "",
    val thumbnailApproachNotes: String = "",
    val publicEngagementNotes: String = "",
    val contentOpportunities: List<String> = emptyList(),
    val keywordGaps: List<String> = emptyList(),
    val topicVariations: List<String> = emptyList(),
    val differentiationWays: List<String> = emptyList(),
    val limitationDisclosure: String = "",
    val sources: List<GroundingSourceItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TrendingTopicItem(
    val topic: String = "",
    val whyTrending: String = "",
    val epistemicTag: String = "Estimated Opportunity",
    val suggestedAngle: String = "",
    val recommendedFormat: String = "Long Video"
)

@JsonClass(generateAdapter = true)
data class TrendingTopicsResult(
    val niche: String = "",
    val country: String = "",
    val researchDate: String = "",
    val topics: List<TrendingTopicItem> = emptyList(),
    val sources: List<GroundingSourceItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SeoConversionResult(
    val direction: String = "",
    val convertedTitles: List<String> = emptyList(),
    val convertedDescription: String = "",
    val convertedKeywords: List<String> = emptyList(),
    val culturalAdaptationNotes: String = ""
)

@JsonClass(generateAdapter = true)
data class VideoIdeaItem(
    val titleIdea: String = "",
    val hookConcept: String = "",
    val targetKeyword: String = "",
    val contentGapAddressed: String = "",
    val formatRecommendation: String = "Long Video"
)

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val id: String = "",
    val isUser: Boolean = true,
    val text: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val sources: List<GroundingSourceItem> = emptyList()
)

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data class Loading(val statusMessage: String = "") : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}
