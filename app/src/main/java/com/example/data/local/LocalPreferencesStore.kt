package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.StreamQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kurdVisionDataStore by preferencesDataStore(name = "kurdvision_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.SORANI,
    val preferredQuality: StreamQuality = StreamQuality.AUTO,
    val subtitlesEnabled: Boolean = true,
    val subtitleLanguage: String = "ckb",
    val customM3uUrl: String = "",
    val customXmltvUrl: String = "",
    val apiServerUrl: String = "",
    val lastChannelId: String? = null
)

class LocalPreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val QUALITY = stringPreferencesKey("preferred_quality")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val SUBTITLE_LANG = stringPreferencesKey("subtitle_language")
        val CUSTOM_M3U_URL = stringPreferencesKey("custom_m3u_url")
        val CUSTOM_XMLTV_URL = stringPreferencesKey("custom_xmltv_url")
        val API_SERVER_URL = stringPreferencesKey("api_server_url")
        val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.kurdVisionDataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromName(prefs[Keys.LANGUAGE]),
            preferredQuality = StreamQuality.fromRuleString(prefs[Keys.QUALITY]),
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            subtitleLanguage = prefs[Keys.SUBTITLE_LANG] ?: "ckb",
            customM3uUrl = prefs[Keys.CUSTOM_M3U_URL].orEmpty(),
            customXmltvUrl = prefs[Keys.CUSTOM_XMLTV_URL].orEmpty(),
            apiServerUrl = prefs[Keys.API_SERVER_URL].orEmpty(),
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID]
        )
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.kurdVisionDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
            prefs[Keys.SUBTITLE_LANG] = language.code
        }
    }

    suspend fun saveQuality(quality: StreamQuality) {
        context.kurdVisionDataStore.edit { prefs ->
            prefs[Keys.QUALITY] = quality.toRuleString()
        }
    }

    suspend fun saveSubtitles(enabled: Boolean, languageCode: String) {
        context.kurdVisionDataStore.edit { prefs ->
            prefs[Keys.SUBTITLES_ENABLED] = enabled
            prefs[Keys.SUBTITLE_LANG] = languageCode
        }
    }

    suspend fun saveSourceUrls(m3uUrl: String, xmltvUrl: String, apiServerUrl: String) {
        context.kurdVisionDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_M3U_URL] = m3uUrl.trim()
            prefs[Keys.CUSTOM_XMLTV_URL] = xmltvUrl.trim()
            prefs[Keys.API_SERVER_URL] = apiServerUrl.trim()
        }
    }

    suspend fun saveLastChannelId(channelId: String) {
        context.kurdVisionDataStore.edit { prefs ->
            prefs[Keys.LAST_CHANNEL_ID] = channelId
        }
    }
}
