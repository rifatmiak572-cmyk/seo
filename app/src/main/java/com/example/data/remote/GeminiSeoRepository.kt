package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiModelOption
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.CompetitorAnalysisResult
import com.example.data.model.CountryResearchResult
import com.example.data.model.DescriptionPackage
import com.example.data.model.FollowUpQuestionResult
import com.example.data.model.GroundingSourceItem
import com.example.data.model.HashtagPackage
import com.example.data.model.KeywordItem
import com.example.data.model.ScoreCategoryItem
import com.example.data.model.SeoConversionResult
import com.example.data.model.SeoReport
import com.example.data.model.SeoResearchRequest
import com.example.data.model.SeoScoreBreakdown
import com.example.data.model.TagPackage
import com.example.data.model.ThumbnailConcept
import com.example.data.model.TitleSuggestion
import com.example.data.model.TrendingTopicItem
import com.example.data.model.TrendingTopicsResult
import com.example.data.model.VideoIdeaItem
import com.example.data.model.VideoType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "GeminiSeoRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiSeoRepository(
    private val youtubeFetcher: YouTubeMetadataFetcher = YouTubeMetadataFetcher()
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun todayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun thinkingLevelFor(modelId: String): ThinkingLevel = when (modelId) {
        AiModelOption.GEMINI_FLASH_FAST.modelId -> ThinkingLevel.MINIMAL
        else -> ThinkingLevel.LOW // gemini-4-hydrogen & gemini-3.8-flash reject MINIMAL with HTTP 400
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildTextModel(
        modelId: String,
        systemPrompt: String,
        withSearchGrounding: Boolean = false
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelId,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelId)
            }
        },
        tools = if (withSearchGrounding) listOf(Tool.googleSearch()) else null,
        systemInstruction = content { text(systemPrompt) }
    )

    private fun buildJsonModel(
        modelId: String,
        schema: Schema,
        maxTokens: Int = 4096,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelId,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelId)
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private val thumbnailImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private suspend fun <T> runWithFallback(
        primaryModelId: String,
        primaryFactory: (String) -> GenerativeModel,
        fallbackFactory: (String) -> GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = primaryFactory(primaryModelId)
        val fallbackId = AiModelOption.GEMINI_FLASH_FAST.modelId
        if (primaryModelId == fallbackId) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($primaryModelId) timed out; failing over to $fallbackId", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($primaryModelId) hit transient error; failing over to $fallbackId", e)
        }
        val fallback = fallbackFactory(fallbackId)
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        model: GenerativeModel,
        promptText: String,
        onChunkProgress: ((Int) -> Unit)? = null
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(promptText).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunkProgress?.invoke(buffer.length)
            }
        }
        return buffer.toString()
    }

    private fun extractGroundingSources(response: GenerateContentResponse): List<GroundingSourceItem> {
        val chunks = response.candidates.firstOrNull()?.groundingMetadata?.groundingChunks ?: return emptyList()
        return chunks.mapNotNull { chunk ->
            val web = chunk.web ?: return@mapNotNull null
            val url = web.uri ?: return@mapNotNull null
            val title = web.title?.takeIf { it.isNotBlank() } ?: url
            GroundingSourceItem(title = title, url = url)
        }.distinctBy { it.url }
    }

    private suspend fun runGroundedContextPass(
        queryPrompt: String,
        modelId: String
    ): Pair<String, List<GroundingSourceItem>> {
        val response = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id ->
                buildTextModel(
                    modelId = id,
                    systemPrompt = "You are a YouTube SEO research assistant. Use Google Search to gather real, current, verifiable search trends and factual context. Never invent search volume numbers, rankings, or statistics.",
                    withSearchGrounding = true
                )
            },
            fallbackFactory = { id ->
                buildTextModel(
                    modelId = id,
                    systemPrompt = "You are a YouTube SEO research assistant. Use Google Search to gather real, current, verifiable search trends and factual context. Never invent search volume numbers, rankings, or statistics.",
                    withSearchGrounding = true
                )
            }
        ) { model ->
            model.generateContent(queryPrompt)
        }
        return response.text.orEmpty() to extractGroundingSources(response)
    }

    private fun kawsarCoreSystemInstruction(uiLanguage: AppLanguage): String {
        val uiLangNote = if (uiLanguage == AppLanguage.BENGALI) {
            "Write analytical explanations, audience insights, strengths/weaknesses, and strategy notes primarily in clear, natural Bengali (বাংলা), while keeping YouTube SEO technical terms clear."
        } else {
            "Write analytical explanations, audience insights, strengths/weaknesses, and strategy notes in clear, professional English."
        }
        return """
            You are KAWSAR SEO — an expert YouTube SEO researcher, content analyst, audience behavior strategist, and video optimization specialist.
            CRITICAL INTEGRITY RULES:
            1. Deeply understand the actual video topic, storyline, niche, format (Shorts vs Long Video), language, and target country BEFORE generating SEO. Never produce generic filler.
            2. Clearly distinguish: [Verified] facts, [Estimated Opportunity] SEO inferences, and [AI Suggestion] creative ideas.
            3. NEVER fabricate search volume numbers, exact competition scores, rankings, or YouTube statistics. If exact search volume or competition metrics are unavailable, write "Data unavailable".
            4. NEVER invent video chapters/timestamps unless actual video timings were supplied by the creator.
            5. Keep YouTube tags concise and relevant (avoid keyword stuffing).
            6. All 5 thumbnail concepts MUST specify 16:9 aspect ratio and reflect the real video subject.
            7. $uiLangNote
        """.trimIndent()
    }

    // ------------------------------------------------------------------------
    // STEP 1: Check Missing Info & Ask Follow-up Questions
    // ------------------------------------------------------------------------
    suspend fun checkMissingInfo(
        request: SeoResearchRequest,
        uiLanguage: AppLanguage
    ): FollowUpQuestionResult {
        val schema = Schema.obj(
            properties = mapOf(
                "needsClarification" to Schema.boolean("True if critical context like video explanation, main attraction, or audience is missing or vague"),
                "summarySoFar" to Schema.string("1-sentence summary of what Kawsar SEO understood so far"),
                "questions" to Schema.array(Schema.string(), "Up to 3 short, specific follow-up questions to improve SEO accuracy")
            )
        )
        val prompt = """
            Analyze this creator input for a YouTube video:
            - Topic: ${request.videoTopic}
            - Description/Storyline: ${request.videoDescription.ifBlank { "(Not provided)" }}
            - Channel Niche: ${request.channelNiche.ifBlank { "(Not provided)" }}
            - Target Country: ${request.targetCountry}
            - Video Language: ${request.videoLanguage}
            - Video Type: ${request.videoType.apiLabel}
            - Target Audience: ${request.targetAudience.ifBlank { "(Not provided)" }}
            - Timings/Duration: ${request.videoDurationOrTimings.ifBlank { "(Not provided)" }}

            If important details are missing that would make SEO generic, set needsClarification=true and ask 2 to 3 targeted questions in ${if (uiLanguage == AppLanguage.BENGALI) "Bengali" else "English"}. If the description and niche are already clear enough, set needsClarification=false with an empty questions array.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 2048, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 2048, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val obj = JSONObject(jsonStr)
        val qArr = obj.optJSONArray("questions") ?: JSONArray()
        val questions = (0 until qArr.length()).mapNotNull { qArr.optString(it).takeIf { s -> s.isNotBlank() } }
        return FollowUpQuestionResult(
            needsClarification = obj.optBoolean("needsClarification", false) && questions.isNotEmpty(),
            summarySoFar = obj.optString("summarySoFar", ""),
            questions = questions
        )
    }

    // ------------------------------------------------------------------------
    // FULL 12-PART KAWSAR SEO REPORT
    // ------------------------------------------------------------------------
    suspend fun generateFullSeoReport(
        request: SeoResearchRequest,
        uiLanguage: AppLanguage,
        onStatus: (String) -> Unit
    ): SeoReport {
        val today = todayString()

        // 1. Optional public competitor metadata fetch
        var competitorMetaContext = ""
        if (request.competitorUrl.isNotBlank()) {
            onStatus(if (uiLanguage == AppLanguage.BENGALI) "কম্পিটিটর URL-এর পাবলিক তথ্য যাচাই করা হচ্ছে..." else "Fetching public competitor metadata...")
            val meta = youtubeFetcher.fetchPublicMetadata(request.competitorUrl)
            competitorMetaContext = """
                Public Competitor URL Provided: ${meta.url}
                Fetched Public Title: ${meta.title.ifBlank { "Unavailable" }}
                Fetched Author/Channel: ${meta.authorName.ifBlank { "Unavailable" }}
                Fetched Description Snippet: ${meta.descriptionSnippet.ifBlank { "Unavailable" }}
                Fetch Note: ${meta.fetchNote}
            """.trimIndent()
        }

        // 2. Optional Google Search Grounding pass
        var groundedContext = ""
        var groundingSources: List<GroundingSourceItem> = emptyList()
        if (request.useSearchGrounding) {
            onStatus(if (uiLanguage == AppLanguage.BENGALI) "Google Search দিয়ে সাম্প্রতিক ট্রেন্ড গবেষণা হচ্ছে..." else "Grounding research with Google Search...")
            val groundQuery = """
                Research current YouTube & Google search trends and audience questions as of $today for:
                Topic: ${request.videoTopic}
                Niche: ${request.channelNiche}
                Target Country: ${request.targetCountry}
                Video Language: ${request.videoLanguage}
                Format: ${request.videoType.apiLabel}
                Provide verifiable current search angles, related questions people actually ask, and regional language phrasing. Do NOT fabricate search volumes.
            """.trimIndent()
            val (gText, gSources) = runGroundedContextPass(groundQuery, request.modelId)
            groundedContext = gText
            groundingSources = gSources
        }

        onStatus(if (uiLanguage == AppLanguage.BENGALI) "Gemini AI দিয়ে ১২-ধাপের SEO রিপোর্ট তৈরি হচ্ছে..." else "Synthesizing 12-part Gemini AI SEO report...")

        val fullSchema = buildFullReportSchema()
        val hasActualTimings = request.videoDurationOrTimings.isNotBlank()

        val prompt = """
            Generate a complete, deeply tailored KAWSAR SEO 12-part YouTube SEO Report as of $today.

            VIDEO INPUTS:
            - Video Topic / Main Title: ${request.videoTopic}
            - Video Description / Storyline: ${request.videoDescription.ifBlank { "Not provided — infer carefully from topic without fabricating specific scenes." }}
            - Channel Niche: ${request.channelNiche.ifBlank { "General / Creator" }}
            - Target Country: ${request.targetCountry}
            - Video Language: ${request.videoLanguage}
            - Video Category: ${request.videoCategory}
            - Video Format: ${request.videoType.apiLabel}
            - Target Audience: ${request.targetAudience.ifBlank { "General interested viewers in ${request.targetCountry}" }}
            - Actual Video Duration/Timings Provided: ${request.videoDurationOrTimings.ifBlank { "NONE PROVIDED — DO NOT INVENT TIMESTAMPS" }}
            - Additional Creator Instructions: ${request.additionalInstructions.ifBlank { "None" }}

            ${if (competitorMetaContext.isNotBlank()) "COMPETITOR PUBLIC DATA:\n$competitorMetaContext\n" else ""}
            ${if (groundedContext.isNotBlank()) "LIVE SEARCH GROUNDING CONTEXT ($today):\n$groundedContext\n" else ""}

            REQUIREMENTS:
            1. titles: Generate EXACTLY 15 diverse, non-clickbait titles across categories:
               - Search-focused (3)
               - Curiosity-focused (3)
               - Emotional (2)
               - Informative (3)
               - Shorts-friendly (2)
               - Country-specific (2)
               Include both Bengali and English title options where appropriate for ${request.videoLanguage} / ${request.targetCountry}.
               Mark the best 3 with isTopRecommended = true and explain why in topReason.
            2. description: Write a natural, high-retention, ready-to-publish description. ${if (hasActualTimings) "Include chapters based ONLY on the creator's provided timings." else "Leave chaptersSection empty — NEVER invent video timestamps."}
            3. keywords: Generate 18 keywords across groups ("Primary", "Secondary", "Long-tail", "Related Query", "Question-based", "Trending", "Country-specific"). Set competitionEstimate to "Data unavailable" unless grounded evidence exists; NEVER invent search volume numbers. Tag epistemicTag as "Verified", "Estimated Opportunity", or "AI Suggestion". Set researchSourceAndDate to "Gemini + Search Grounding ($today)" or "Gemini SEO Analysis ($today)".
            4. hashtags: 5 primaryHashtags, 8-10 nicheHashtags, 6-8 broadHashtags, 4 countryHashtags, and ${if (request.videoType == VideoType.SHORTS) "4 shortsHashtags including #shorts" else "2 shortsHashtags if adaptable"}.
            5. tags: mainTopicTags, relatedTopicTags, longTailTags, languageSpecificTags, countrySpecificTags (concise, total under 500 chars when joined).
            6. thumbnailConcepts: Generate EXACTLY 5 distinct 16:9 thumbnail concepts based on the real video subject, with hex color palettes (e.g. ["#0B1120", "#3B82F6", "#FACC15"]) and detailed 16:9 AI image prompts.
            7. scoreBreakdown: Honest 0-100 scores for all 7 categories + overallScore + explicit disclaimer that this is Kawsar SEO's estimated optimization score, not an official YouTube ranking score.
            8. verifiedSummary, estimatedOpportunities, aiSuggestions: 2-4 crisp bullet items each distinguishing verified facts vs estimated opportunities vs AI suggestions.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = request.modelId,
            primaryFactory = { id ->
                buildJsonModel(id, fullSchema, maxTokens = 8192, systemPrompt = kawsarCoreSystemInstruction(uiLanguage))
            },
            fallbackFactory = { id ->
                buildJsonModel(id, fullSchema, maxTokens = 8192, systemPrompt = kawsarCoreSystemInstruction(uiLanguage))
            }
        ) { model ->
            streamJson(model, prompt) { charCount ->
                val msg = if (uiLanguage == AppLanguage.BENGALI) {
                    "রিপোর্ট তৈরি হচ্ছে... ($charCount অক্ষর)"
                } else {
                    "Streaming SEO report... ($charCount chars)"
                }
                onStatus(msg)
            }
        }

        return parseFullReport(jsonStr, request, groundingSources)
    }

    // ------------------------------------------------------------------------
    // SECTION REGENERATION METHODS
    // ------------------------------------------------------------------------
    suspend fun regenerateTitles(report: SeoReport, uiLanguage: AppLanguage): List<TitleSuggestion> {
        val schema = Schema.obj(
            properties = mapOf("titles" to Schema.array(titleItemSchema()))
        )
        val prompt = """
            Regenerate 15 fresh, non-clickbait YouTube titles for:
            Topic: ${report.request.videoTopic}
            Understanding: ${report.videoUnderstanding}
            Country: ${report.request.targetCountry} | Language: ${report.request.videoLanguage} | Format: ${report.request.videoType.apiLabel}
            Include Search-focused, Curiosity-focused, Emotional, Informative, Shorts-friendly, and Country-specific categories, and mark top 3 with isTopRecommended=true.
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseTitles(JSONObject(jsonStr).optJSONArray("titles"))
    }

    suspend fun regenerateDescription(report: SeoReport, uiLanguage: AppLanguage): DescriptionPackage {
        val schema = Schema.obj(properties = mapOf("description" to descriptionSchema()))
        val kwList = report.keywords.take(8).joinToString(", ") { it.keyword }
        val prompt = """
            Regenerate a fresh, high-retention, ready-to-publish YouTube description for:
            Topic: ${report.request.videoTopic}
            Understanding: ${report.videoUnderstanding}
            Target Keywords: $kwList
            Language: ${report.request.videoLanguage} | Country: ${report.request.targetCountry}
            Actual Timings Provided: ${report.request.videoDurationOrTimings.ifBlank { "NONE — DO NOT INVENT TIMESTAMPS" }}
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseDescription(JSONObject(jsonStr).optJSONObject("description"))
    }

    suspend fun regenerateKeywords(report: SeoReport, uiLanguage: AppLanguage): List<KeywordItem> {
        val schema = Schema.obj(properties = mapOf("keywords" to Schema.array(keywordItemSchema())))
        val today = todayString()
        val prompt = """
            Regenerate 18 highly relevant YouTube keywords for:
            Topic: ${report.request.videoTopic}
            Country: ${report.request.targetCountry} | Language: ${report.request.videoLanguage}
            Cover Primary, Secondary, Long-tail, Related Query, Question-based, Trending, and Country-specific groups.
            Use "Data unavailable" when exact search volume/competition data is unavailable. Date: $today.
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseKeywords(JSONObject(jsonStr).optJSONArray("keywords"))
    }

    suspend fun regenerateHashtags(report: SeoReport, uiLanguage: AppLanguage): HashtagPackage {
        val schema = Schema.obj(properties = mapOf("hashtags" to hashtagSchema()))
        val prompt = """
            Regenerate 15-30 relevant, non-spammy YouTube hashtags grouped by primaryHashtags (5), nicheHashtags (8-10), broadHashtags (5-8), countryHashtags (3-5), and shortsHashtags for:
            Topic: ${report.request.videoTopic} | Country: ${report.request.targetCountry} | Format: ${report.request.videoType.apiLabel}
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseHashtags(JSONObject(jsonStr).optJSONObject("hashtags"))
    }

    suspend fun regenerateTags(report: SeoReport, uiLanguage: AppLanguage): TagPackage {
        val schema = Schema.obj(properties = mapOf("tags" to tagSchema()))
        val prompt = """
            Regenerate YouTube video tags (staying concise under 500 total characters) for:
            Topic: ${report.request.videoTopic} | Country: ${report.request.targetCountry} | Language: ${report.request.videoLanguage}
            Include mainTopicTags, relatedTopicTags, longTailTags, languageSpecificTags, countrySpecificTags.
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseTags(JSONObject(jsonStr).optJSONObject("tags"))
    }

    suspend fun regenerateThumbnails(report: SeoReport, uiLanguage: AppLanguage): List<ThumbnailConcept> {
        val schema = Schema.obj(properties = mapOf("thumbnailConcepts" to Schema.array(thumbnailSchema())))
        val prompt = """
            Regenerate 5 fresh, high-CTR 16:9 YouTube thumbnail concepts based strictly on:
            Topic: ${report.request.videoTopic}
            Understanding: ${report.videoUnderstanding}
            Country: ${report.request.targetCountry}
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = report.request.modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }
        return parseThumbnails(JSONObject(jsonStr).optJSONArray("thumbnailConcepts"))
    }

    // ------------------------------------------------------------------------
    // THUMBNAIL STUDIO: 16:9 IMAGE GENERATION (Nano Banana 2.1)
    // ------------------------------------------------------------------------
    suspend fun generateThumbnailImage(promptText: String): Bitmap? {
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val enhancedPrompt = "YouTube 16:9 video thumbnail, ultra sharp high-contrast editorial visual: $promptText"
            val response = thumbnailImageModel.generateContent(enhancedPrompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }

    // ------------------------------------------------------------------------
    // MARKET INTELLIGENCE: COUNTRY, COMPETITOR, TRENDING
    // ------------------------------------------------------------------------
    suspend fun analyzeCountry(
        country: String,
        niche: String,
        topic: String,
        uiLanguage: AppLanguage,
        modelId: String,
        useGrounding: Boolean
    ): CountryResearchResult {
        var groundedContext = ""
        var sources = emptyList<GroundingSourceItem>()
        if (useGrounding) {
            val (text, src) = runGroundedContextPass(
                "YouTube viewer search behavior, local language phrasing, cultural preferences, and prime YouTube publishing hours in $country for niche '$niche' and topic '$topic'. Do not fabricate competition scores or search volume.",
                modelId
            )
            groundedContext = text
            sources = src
        }

        val schema = Schema.obj(
            properties = mapOf(
                "country" to Schema.string(),
                "targetAudienceLanguage" to Schema.string(),
                "localSearchPhrases" to Schema.array(Schema.string()),
                "culturalRelevance" to Schema.string(),
                "localKeywordVariations" to Schema.array(Schema.string()),
                "audienceInterests" to Schema.array(Schema.string()),
                "regionalCompetitionNote" to Schema.string(),
                "bestPublishingTimesWithTimezone" to Schema.array(Schema.string()),
                "epistemicDisclaimer" to Schema.string()
            )
        )
        val prompt = """
            Conduct a deep YouTube Country Audience Research for:
            Target Country: $country
            Channel Niche: ${niche.ifBlank { "General Creators" }}
            Topic Focus: ${topic.ifBlank { "Popular educational & creator content" }}
            ${if (groundedContext.isNotBlank()) "Live Grounded Context:\n$groundedContext" else ""}
            Do NOT assume a country-specific keyword is popular without evidence; disclose limitations clearly in epistemicDisclaimer.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val o = JSONObject(jsonStr)
        return CountryResearchResult(
            country = o.optString("country", country),
            targetAudienceLanguage = o.optString("targetAudienceLanguage"),
            localSearchPhrases = jsonStringList(o.optJSONArray("localSearchPhrases")),
            culturalRelevance = o.optString("culturalRelevance"),
            localKeywordVariations = jsonStringList(o.optJSONArray("localKeywordVariations")),
            audienceInterests = jsonStringList(o.optJSONArray("audienceInterests")),
            regionalCompetitionNote = o.optString("regionalCompetitionNote"),
            bestPublishingTimesWithTimezone = jsonStringList(o.optJSONArray("bestPublishingTimesWithTimezone")),
            epistemicDisclaimer = o.optString("epistemicDisclaimer"),
            sources = sources
        )
    }

    suspend fun analyzeCompetitor(
        url: String,
        userTopic: String,
        targetCountry: String,
        uiLanguage: AppLanguage,
        modelId: String,
        useGrounding: Boolean
    ): CompetitorAnalysisResult {
        val fetched = youtubeFetcher.fetchPublicMetadata(url)

        var groundedContext = ""
        var sources = emptyList<GroundingSourceItem>()
        if (useGrounding) {
            val searchTarget = fetched.title.ifBlank { url }
            val (text, src) = runGroundedContextPass(
                "Analyze public YouTube topic patterns, viewer questions, and content gaps around '$searchTarget' and user topic '$userTopic' in $targetCountry. Never claim private YouTube analytics.",
                modelId
            )
            groundedContext = text
            sources = src
        }

        val schema = Schema.obj(
            properties = mapOf(
                "videoTopicSummary" to Schema.string(),
                "titlePatternAnalysis" to Schema.string(),
                "descriptionStructureNotes" to Schema.string(),
                "thumbnailApproachNotes" to Schema.string(),
                "publicEngagementNotes" to Schema.string(),
                "contentOpportunities" to Schema.array(Schema.string()),
                "keywordGaps" to Schema.array(Schema.string()),
                "topicVariations" to Schema.array(Schema.string()),
                "differentiationWays" to Schema.array(Schema.string()),
                "limitationDisclosure" to Schema.string()
            )
        )

        val prompt = """
            Analyze this public YouTube competitor URL for a creator planning a video on: "${userTopic.ifBlank { fetched.title.ifBlank { "Related topic" } }}" in $targetCountry.
            URL: ${fetched.url}
            Fetched Public Title: ${fetched.title.ifBlank { "Unavailable" }}
            Fetched Channel/Author: ${fetched.authorName.ifBlank { "Unavailable" }}
            Fetched Public Description Snippet: ${fetched.descriptionSnippet.ifBlank { "Unavailable" }}
            Metadata Status: ${fetched.fetchNote}
            ${if (groundedContext.isNotBlank()) "Grounded Search Context:\n$groundedContext" else ""}

            STRICT RULES:
            - Do NOT claim access to private YouTube Studio analytics, CTR, or private tags.
            - Do NOT copy competitor titles or descriptions; identify original differentiation angles and keyword gaps.
            - In limitationDisclosure, explicitly state what public info was accessible vs unavailable.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val o = JSONObject(jsonStr)
        return CompetitorAnalysisResult(
            urlAnalyzed = fetched.url,
            fetchedPublicTitle = fetched.title,
            fetchedAuthorName = fetched.authorName,
            fetchedThumbnailUrl = fetched.thumbnailUrl,
            videoTopicSummary = o.optString("videoTopicSummary"),
            titlePatternAnalysis = o.optString("titlePatternAnalysis"),
            descriptionStructureNotes = o.optString("descriptionStructureNotes"),
            thumbnailApproachNotes = o.optString("thumbnailApproachNotes"),
            publicEngagementNotes = o.optString("publicEngagementNotes"),
            contentOpportunities = jsonStringList(o.optJSONArray("contentOpportunities")),
            keywordGaps = jsonStringList(o.optJSONArray("keywordGaps")),
            topicVariations = jsonStringList(o.optJSONArray("topicVariations")),
            differentiationWays = jsonStringList(o.optJSONArray("differentiationWays")),
            limitationDisclosure = o.optString("limitationDisclosure"),
            sources = sources
        )
    }

    suspend fun researchTrendingTopics(
        niche: String,
        country: String,
        uiLanguage: AppLanguage,
        modelId: String,
        useGrounding: Boolean
    ): TrendingTopicsResult {
        val today = todayString()
        var groundedContext = ""
        var sources = emptyList<GroundingSourceItem>()
        if (useGrounding) {
            val (text, src) = runGroundedContextPass(
                "Current trending YouTube topics, viral creator discussions, and rising searches in $country for niche '$niche' around $today.",
                modelId
            )
            groundedContext = text
            sources = src
        }

        val schema = Schema.obj(
            properties = mapOf(
                "topics" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "topic" to Schema.string(),
                            "whyTrending" to Schema.string(),
                            "epistemicTag" to Schema.enumeration(listOf("Verified", "Estimated Opportunity", "AI Suggestion")),
                            "suggestedAngle" to Schema.string(),
                            "recommendedFormat" to Schema.enumeration(listOf("Long Video", "Shorts", "Both"))
                        )
                    )
                )
            )
        )
        val prompt = """
            Identify 6 high-potential YouTube video topics for niche "$niche" in "$country" as of $today.
            ${if (groundedContext.isNotBlank()) "Grounded Search Results:\n$groundedContext" else "No live search grounding enabled — label suggestions honestly as Estimated Opportunity or AI Suggestion."}
            Never invent fake view counts or trend percentages.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val arr = JSONObject(jsonStr).optJSONArray("topics") ?: JSONArray()
        val items = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            TrendingTopicItem(
                topic = obj.optString("topic"),
                whyTrending = obj.optString("whyTrending"),
                epistemicTag = obj.optString("epistemicTag", "Estimated Opportunity"),
                suggestedAngle = obj.optString("suggestedAngle"),
                recommendedFormat = obj.optString("recommendedFormat", "Long Video")
            )
        }
        return TrendingTopicsResult(
            niche = niche,
            country = country,
            researchDate = today,
            topics = items,
            sources = sources
        )
    }

    // ------------------------------------------------------------------------
    // AI STUDIO: CONVERTER, VIDEO IDEAS, STREAMING ASSISTANT
    // ------------------------------------------------------------------------
    suspend fun convertSeoLanguage(
        sourceText: String,
        bengaliToEnglish: Boolean,
        targetCountry: String,
        uiLanguage: AppLanguage,
        modelId: String
    ): SeoConversionResult {
        val direction = if (bengaliToEnglish) "Bengali → English SEO" else "English → Bengali SEO"
        val schema = Schema.obj(
            properties = mapOf(
                "convertedTitles" to Schema.array(Schema.string()),
                "convertedDescription" to Schema.string(),
                "convertedKeywords" to Schema.array(Schema.string()),
                "culturalAdaptationNotes" to Schema.string()
            )
        )
        val prompt = """
            Perform a cultural + SEO adaptation ($direction) for YouTube targeting $targetCountry:
            Source SEO Text / Topic:
            $sourceText

            Provide 5 localized SEO titles, 1 natural localized description, 10 localized search keywords, and cultural adaptation notes explaining why phrasing changed.
        """.trimIndent()

        val jsonStr = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val o = JSONObject(jsonStr)
        return SeoConversionResult(
            direction = direction,
            convertedTitles = jsonStringList(o.optJSONArray("convertedTitles")),
            convertedDescription = o.optString("convertedDescription"),
            convertedKeywords = jsonStringList(o.optJSONArray("convertedKeywords")),
            culturalAdaptationNotes = o.optString("culturalAdaptationNotes")
        )
    }

    suspend fun generateVideoIdeas(
        niche: String,
        country: String,
        language: String,
        uiLanguage: AppLanguage,
        modelId: String
    ): List<VideoIdeaItem> {
        val schema = Schema.obj(
            properties = mapOf(
                "ideas" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "titleIdea" to Schema.string(),
                            "hookConcept" to Schema.string(),
                            "targetKeyword" to Schema.string(),
                            "contentGapAddressed" to Schema.string(),
                            "formatRecommendation" to Schema.enumeration(listOf("Long Video", "Shorts"))
                        )
                    )
                )
            )
        )
        val prompt = """
            Generate 6 original YouTube video ideas and content gap opportunities for:
            Niche: $niche | Country: $country | Video Language: $language
        """.trimIndent()
        val jsonStr = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) },
            fallbackFactory = { id -> buildJsonModel(id, schema, 4096, kawsarCoreSystemInstruction(uiLanguage)) }
        ) { model -> streamJson(model, prompt) }

        val arr = JSONObject(jsonStr).optJSONArray("ideas") ?: JSONArray()
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            VideoIdeaItem(
                titleIdea = obj.optString("titleIdea"),
                hookConcept = obj.optString("hookConcept"),
                targetKeyword = obj.optString("targetKeyword"),
                contentGapAddressed = obj.optString("contentGapAddressed"),
                formatRecommendation = obj.optString("formatRecommendation", "Long Video")
            )
        }
    }

    suspend fun streamAssistantReply(
        history: List<ChatMessage>,
        userMessage: String,
        uiLanguage: AppLanguage,
        modelId: String,
        useGrounding: Boolean,
        onChunk: (String) -> Unit
    ): Pair<String, List<GroundingSourceItem>> {
        val systemInstruction = """
            You are Kawsar SEO's AI YouTube Strategist. Help creators with YouTube SEO, CTR, thumbnails, Shorts vs Long strategy, Bengali & English optimization, retention hooks, and metadata.
            Always label verified facts vs estimated opportunities vs AI suggestions, and never fabricate search volume or YouTube analytics.
            Respond in ${if (uiLanguage == AppLanguage.BENGALI) "Bengali (with clear English SEO terms where helpful)" else "English"}.
        """.trimIndent()

        val sdkHistory: List<Content> = history.takeLast(12).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        var collectedSources = emptyList<GroundingSourceItem>()
        val reply = runWithFallback(
            primaryModelId = modelId,
            primaryFactory = { id -> buildTextModel(id, systemInstruction, withSearchGrounding = useGrounding) },
            fallbackFactory = { id -> buildTextModel(id, systemInstruction, withSearchGrounding = false) }
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            val sources = mutableListOf<GroundingSourceItem>()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
                val chunkSources = extractGroundingSources(chunk)
                if (chunkSources.isNotEmpty()) {
                    sources.addAll(chunkSources)
                }
            }
            collectedSources = sources.distinctBy { it.url }
            buffer.toString()
        }
        return reply to collectedSources
    }

    // ------------------------------------------------------------------------
    // JSON SCHEMAS & PARSERS
    // ------------------------------------------------------------------------
    private fun titleItemSchema() = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "category" to Schema.enumeration(listOf("Search-focused", "Curiosity-focused", "Emotional", "Informative", "Shorts-friendly", "Country-specific")),
            "targetKeyword" to Schema.string(),
            "searchIntent" to Schema.string(),
            "curiosityFactor" to Schema.string(),
            "readability" to Schema.string(),
            "score" to Schema.integer(),
            "scoreExplanation" to Schema.string(),
            "strengths" to Schema.string(),
            "weaknesses" to Schema.string(),
            "isTopRecommended" to Schema.boolean(),
            "topReason" to Schema.string(),
            "languageTag" to Schema.enumeration(listOf("bn", "en", "mixed"))
        )
    )

    private fun descriptionSchema() = Schema.obj(
        properties = mapOf(
            "openingHook" to Schema.string(),
            "videoIntroduction" to Schema.string(),
            "mainExplanation" to Schema.string(),
            "primaryKeywordsIncluded" to Schema.array(Schema.string()),
            "secondaryKeywordsIncluded" to Schema.array(Schema.string()),
            "engagementQuestion" to Schema.string(),
            "callToAction" to Schema.string(),
            "chaptersSection" to Schema.string(),
            "hashtagsLine" to Schema.string(),
            "fullReadyToPublish" to Schema.string()
        )
    )

    private fun keywordItemSchema() = Schema.obj(
        properties = mapOf(
            "keyword" to Schema.string(),
            "group" to Schema.enumeration(listOf("Primary", "Secondary", "Long-tail", "Related Query", "Question-based", "Trending", "Country-specific")),
            "searchRelevance" to Schema.enumeration(listOf("High", "Medium-High", "Medium")),
            "competitionEstimate" to Schema.string(),
            "searchIntent" to Schema.string(),
            "opportunityLevel" to Schema.string(),
            "epistemicTag" to Schema.enumeration(listOf("Verified", "Estimated Opportunity", "AI Suggestion")),
            "researchSourceAndDate" to Schema.string()
        )
    )

    private fun hashtagSchema() = Schema.obj(
        properties = mapOf(
            "primaryHashtags" to Schema.array(Schema.string()),
            "nicheHashtags" to Schema.array(Schema.string()),
            "broadHashtags" to Schema.array(Schema.string()),
            "countryHashtags" to Schema.array(Schema.string()),
            "shortsHashtags" to Schema.array(Schema.string())
        )
    )

    private fun tagSchema() = Schema.obj(
        properties = mapOf(
            "mainTopicTags" to Schema.array(Schema.string()),
            "relatedTopicTags" to Schema.array(Schema.string()),
            "longTailTags" to Schema.array(Schema.string()),
            "languageSpecificTags" to Schema.array(Schema.string()),
            "countrySpecificTags" to Schema.array(Schema.string())
        )
    )

    private fun thumbnailSchema() = Schema.obj(
        properties = mapOf(
            "conceptNumber" to Schema.integer(),
            "headline" to Schema.string(),
            "visualConcept" to Schema.string(),
            "backgroundIdea" to Schema.string(),
            "composition" to Schema.string(),
            "subjectPlacement" to Schema.string(),
            "textPlacement" to Schema.string(),
            "colorPaletteHex" to Schema.array(Schema.string()),
            "colorCombinationDesc" to Schema.string(),
            "emotionOrHook" to Schema.string(),
            "aiImagePrompt" to Schema.string()
        )
    )

    private fun scoreCatSchema() = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(),
            "score" to Schema.integer(),
            "reason" to Schema.string()
        )
    )

    private fun buildFullReportSchema() = Schema.obj(
        properties = mapOf(
            "videoUnderstanding" to Schema.string(),
            "recommendedAudience" to Schema.string(),
            "titles" to Schema.array(titleItemSchema()),
            "description" to descriptionSchema(),
            "keywords" to Schema.array(keywordItemSchema()),
            "hashtags" to hashtagSchema(),
            "tags" to tagSchema(),
            "thumbnailConcepts" to Schema.array(thumbnailSchema()),
            "competitorInsights" to Schema.string(),
            "seoImprovements" to Schema.array(Schema.string()),
            "publishingStrategy" to Schema.string(),
            "scoreBreakdown" to Schema.obj(
                properties = mapOf(
                    "overallScore" to Schema.integer(),
                    "titleRelevance" to scoreCatSchema(),
                    "keywordRelevance" to scoreCatSchema(),
                    "descriptionQuality" to scoreCatSchema(),
                    "topicConsistency" to scoreCatSchema(),
                    "hashtagRelevance" to scoreCatSchema(),
                    "audienceTargeting" to scoreCatSchema(),
                    "thumbnailQuality" to scoreCatSchema(),
                    "disclaimer" to Schema.string()
                )
            ),
            "verifiedSummary" to Schema.array(Schema.string()),
            "estimatedOpportunities" to Schema.array(Schema.string()),
            "aiSuggestions" to Schema.array(Schema.string())
        )
    )

    private fun parseFullReport(
        jsonStr: String,
        request: SeoResearchRequest,
        sources: List<GroundingSourceItem>
    ): SeoReport {
        val o = JSONObject(jsonStr)
        val sbObj = o.optJSONObject("scoreBreakdown")
        val scoreBreakdown = if (sbObj != null) {
            SeoScoreBreakdown(
                overallScore = sbObj.optInt("overallScore", 82).coerceIn(0, 100),
                titleRelevance = parseScoreCat(sbObj.optJSONObject("titleRelevance"), "Title Relevance"),
                keywordRelevance = parseScoreCat(sbObj.optJSONObject("keywordRelevance"), "Keyword Relevance"),
                descriptionQuality = parseScoreCat(sbObj.optJSONObject("descriptionQuality"), "Description Quality"),
                topicConsistency = parseScoreCat(sbObj.optJSONObject("topicConsistency"), "Topic Consistency"),
                hashtagRelevance = parseScoreCat(sbObj.optJSONObject("hashtagRelevance"), "Hashtag Relevance"),
                audienceTargeting = parseScoreCat(sbObj.optJSONObject("audienceTargeting"), "Audience Targeting"),
                thumbnailQuality = parseScoreCat(sbObj.optJSONObject("thumbnailQuality"), "Thumbnail Concept Quality"),
                disclaimer = sbObj.optString(
                    "disclaimer",
                    "This is Kawsar SEO's estimated optimization score, not an official YouTube ranking score."
                )
            )
        } else {
            SeoScoreBreakdown()
        }

        return SeoReport(
            id = UUID.randomUUID().toString(),
            createdAtMillis = System.currentTimeMillis(),
            modelUsed = request.modelId,
            request = request,
            videoUnderstanding = o.optString("videoUnderstanding"),
            recommendedAudience = o.optString("recommendedAudience"),
            titles = parseTitles(o.optJSONArray("titles")),
            description = parseDescription(o.optJSONObject("description")),
            keywords = parseKeywords(o.optJSONArray("keywords")),
            hashtags = parseHashtags(o.optJSONObject("hashtags")),
            tags = parseTags(o.optJSONObject("tags")),
            thumbnailConcepts = parseThumbnails(o.optJSONArray("thumbnailConcepts")),
            competitorInsights = o.optString("competitorInsights"),
            seoImprovements = jsonStringList(o.optJSONArray("seoImprovements")),
            publishingStrategy = o.optString("publishingStrategy"),
            scoreBreakdown = scoreBreakdown,
            verifiedSummary = jsonStringList(o.optJSONArray("verifiedSummary")),
            estimatedOpportunities = jsonStringList(o.optJSONArray("estimatedOpportunities")),
            aiSuggestions = jsonStringList(o.optJSONArray("aiSuggestions")),
            groundingSources = sources
        )
    }

    private fun parseScoreCat(obj: JSONObject?, fallbackName: String): ScoreCategoryItem {
        if (obj == null) return ScoreCategoryItem(fallbackName, 75, "")
        return ScoreCategoryItem(
            name = obj.optString("name", fallbackName).ifBlank { fallbackName },
            score = obj.optInt("score", 75).coerceIn(0, 100),
            reason = obj.optString("reason")
        )
    }

    private fun parseTitles(arr: JSONArray?): List<TitleSuggestion> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            TitleSuggestion(
                title = o.optString("title"),
                category = o.optString("category", "Search-focused"),
                targetKeyword = o.optString("targetKeyword"),
                searchIntent = o.optString("searchIntent"),
                curiosityFactor = o.optString("curiosityFactor"),
                readability = o.optString("readability"),
                score = o.optInt("score", 80).coerceIn(0, 100),
                scoreExplanation = o.optString("scoreExplanation"),
                strengths = o.optString("strengths"),
                weaknesses = o.optString("weaknesses"),
                isTopRecommended = o.optBoolean("isTopRecommended", false),
                topReason = o.optString("topReason"),
                languageTag = o.optString("languageTag", "bn")
            )
        }
    }

    private fun parseDescription(o: JSONObject?): DescriptionPackage {
        if (o == null) return DescriptionPackage()
        return DescriptionPackage(
            openingHook = o.optString("openingHook"),
            videoIntroduction = o.optString("videoIntroduction"),
            mainExplanation = o.optString("mainExplanation"),
            primaryKeywordsIncluded = jsonStringList(o.optJSONArray("primaryKeywordsIncluded")),
            secondaryKeywordsIncluded = jsonStringList(o.optJSONArray("secondaryKeywordsIncluded")),
            engagementQuestion = o.optString("engagementQuestion"),
            callToAction = o.optString("callToAction"),
            chaptersSection = o.optString("chaptersSection"),
            hashtagsLine = o.optString("hashtagsLine"),
            fullReadyToPublish = o.optString("fullReadyToPublish")
        )
    }

    private fun parseKeywords(arr: JSONArray?): List<KeywordItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            KeywordItem(
                keyword = o.optString("keyword"),
                group = o.optString("group", "Primary"),
                searchRelevance = o.optString("searchRelevance", "High"),
                competitionEstimate = o.optString("competitionEstimate", "Data unavailable").ifBlank { "Data unavailable" },
                searchIntent = o.optString("searchIntent"),
                opportunityLevel = o.optString("opportunityLevel"),
                epistemicTag = o.optString("epistemicTag", "Estimated Opportunity"),
                researchSourceAndDate = o.optString("researchSourceAndDate", "Gemini SEO Analysis (${todayString()})")
            )
        }
    }

    private fun parseHashtags(o: JSONObject?): HashtagPackage {
        if (o == null) return HashtagPackage()
        return HashtagPackage(
            primaryHashtags = jsonStringList(o.optJSONArray("primaryHashtags")),
            nicheHashtags = jsonStringList(o.optJSONArray("nicheHashtags")),
            broadHashtags = jsonStringList(o.optJSONArray("broadHashtags")),
            countryHashtags = jsonStringList(o.optJSONArray("countryHashtags")),
            shortsHashtags = jsonStringList(o.optJSONArray("shortsHashtags"))
        )
    }

    private fun parseTags(o: JSONObject?): TagPackage {
        if (o == null) return TagPackage()
        return TagPackage(
            mainTopicTags = jsonStringList(o.optJSONArray("mainTopicTags")),
            relatedTopicTags = jsonStringList(o.optJSONArray("relatedTopicTags")),
            longTailTags = jsonStringList(o.optJSONArray("longTailTags")),
            languageSpecificTags = jsonStringList(o.optJSONArray("languageSpecificTags")),
            countrySpecificTags = jsonStringList(o.optJSONArray("countrySpecificTags"))
        )
    }

    private fun parseThumbnails(arr: JSONArray?): List<ThumbnailConcept> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val colors = jsonStringList(o.optJSONArray("colorPaletteHex"))
                .ifEmpty { listOf("#0B1120", "#3B82F6", "#FACC15") }
            ThumbnailConcept(
                conceptNumber = o.optInt("conceptNumber", idx + 1),
                headline = o.optString("headline"),
                visualConcept = o.optString("visualConcept"),
                backgroundIdea = o.optString("backgroundIdea"),
                composition = o.optString("composition"),
                subjectPlacement = o.optString("subjectPlacement"),
                textPlacement = o.optString("textPlacement"),
                colorPaletteHex = colors,
                colorCombinationDesc = o.optString("colorCombinationDesc"),
                emotionOrHook = o.optString("emotionOrHook"),
                aiImagePrompt = o.optString("aiImagePrompt"),
                aspectRatio = "16:9"
            )
        }
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
