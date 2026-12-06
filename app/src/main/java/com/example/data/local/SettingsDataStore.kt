package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiModelOption
import com.example.data.model.AppLanguage
import com.example.data.model.VideoType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kawsar_seo_settings")

data class UserSettings(
    val appLanguage: AppLanguage = AppLanguage.BENGALI,
    val selectedModelId: String = AiModelOption.GEMINI_PRO_CLASS.modelId,
    val defaultCountry: String = "Bangladesh",
    val defaultVideoType: VideoType = VideoType.LONG,
    val useSearchGrounding: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val MODEL_ID = stringPreferencesKey("model_id")
        val DEFAULT_COUNTRY = stringPreferencesKey("default_country")
        val DEFAULT_VIDEO_TYPE = stringPreferencesKey("default_video_type")
        val USE_GROUNDING = booleanPreferencesKey("use_search_grounding")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val langCode = prefs[Keys.APP_LANGUAGE] ?: AppLanguage.BENGALI.code
        val lang = if (langCode == AppLanguage.ENGLISH.code) AppLanguage.ENGLISH else AppLanguage.BENGALI
        val modelId = prefs[Keys.MODEL_ID] ?: AiModelOption.GEMINI_PRO_CLASS.modelId
        val country = prefs[Keys.DEFAULT_COUNTRY] ?: "Bangladesh"
        val videoTypeStr = prefs[Keys.DEFAULT_VIDEO_TYPE] ?: VideoType.LONG.name
        val videoType = runCatching { VideoType.valueOf(videoTypeStr) }.getOrDefault(VideoType.LONG)
        val grounding = prefs[Keys.USE_GROUNDING] ?: true
        UserSettings(
            appLanguage = lang,
            selectedModelId = modelId,
            defaultCountry = country,
            defaultVideoType = videoType,
            useSearchGrounding = grounding
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setModelId(modelId: String) {
        context.settingsDataStore.edit { it[Keys.MODEL_ID] = modelId }
    }

    suspend fun setDefaultCountry(country: String) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_COUNTRY] = country }
    }

    suspend fun setDefaultVideoType(videoType: VideoType) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_VIDEO_TYPE] = videoType.name }
    }

    suspend fun setUseSearchGrounding(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_GROUNDING] = enabled }
    }
}
