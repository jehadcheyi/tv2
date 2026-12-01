package com.example.ui

import android.content.Context
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KurdVisionRepository
import com.example.data.local.CustomChannelEntity
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.RegisteredDeviceEntity
import com.example.data.local.UserPreferences
import com.example.data.parser.XmltvParser
import com.example.model.AppLanguage
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import com.example.model.StreamQuality
import com.example.model.StreamType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: KurdVisionRepository,
    private val localPrefs: LocalPreferencesStore,
    appContext: Context,
    isTvDevice: Boolean,
    isTabletDevice: Boolean
) : ViewModel() {

    val currentDeviceId: String = Settings.Secure.getString(
        appContext.contentResolver,
        Settings.Secure.ANDROID_ID
    )?.takeIf { it.isNotBlank() } ?: "kurdvision_local_device"

    private val _bundledChannels = MutableStateFlow<List<Channel>>(emptyList())
    private val _remoteChannels = MutableStateFlow<List<Channel>>(emptyList())
    private val _xmltvPrograms = MutableStateFlow<Map<String, List<EpgProgram>>>(emptyMap())

    private val _selectedCategory = MutableStateFlow(ChannelCategory.ALL)
    val selectedCategory: StateFlow<ChannelCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activePlayerChannel = MutableStateFlow<Channel?>(null)
    val activePlayerChannel: StateFlow<Channel?> = _activePlayerChannel.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val preferences: StateFlow<UserPreferences> = localPrefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val activeLanguage: StateFlow<AppLanguage> = preferences.map { it.language }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.SORANI)

    val preferredQuality: StateFlow<StreamQuality> = preferences.map { it.preferredQuality }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamQuality.AUTO)

    val subtitlesEnabled: StateFlow<Boolean> = preferences.map { it.subtitlesEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val customChannels: StateFlow<List<CustomChannelEntity>> = repository.observeCustomChannels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val devices: StateFlow<List<RegisteredDeviceEntity>> = repository.observeDevices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val favoritesFlow = repository.observeFavorites()
    private val historyFlow = repository.observeHistory()

    val allChannels: StateFlow<List<Channel>> = combine(
        _bundledChannels,
        _remoteChannels,
        customChannels
    ) { bundled, remote, customList ->
        val customMapped = customList.filter { it.enabled }.mapIndexed { index, entity ->
            Channel(
                id = entity.id,
                number = 900 + index,
                name = entity.name,
                streamUrl = entity.streamUrl,
                logoUrl = entity.logoUrl,
                category = ChannelCategory.fromKey(entity.category),
                streamType = StreamType.fromString(entity.streamType),
                region = "Custom",
                languageTag = "Kurdish",
                featured = false,
                popular = false,
                isCustom = true,
                enabled = entity.enabled
            )
        }
        (customMapped + remote + bundled).distinctBy { it.streamUrl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favoriteIds: StateFlow<Set<String>> = favoritesFlow
        .map { list -> list.map { it.channelId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val favoriteChannels: StateFlow<List<Channel>> = combine(allChannels, favoritesFlow) { channels, favList ->
        val channelMap = channels.associateBy { it.id }
        favList.map { entity ->
            channelMap[entity.channelId] ?: Channel(
                id = entity.channelId,
                number = 0,
                name = entity.channelName,
                streamUrl = entity.streamUrl,
                logoUrl = entity.logoUrl,
                category = ChannelCategory.fromKey(entity.category)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentlyWatchedChannels: StateFlow<List<Channel>> = combine(allChannels, historyFlow) { channels, histList ->
        val channelMap = channels.associateBy { it.id }
        histList.map { entity ->
            channelMap[entity.channelId] ?: Channel(
                id = entity.channelId,
                number = 0,
                name = entity.channelName,
                streamUrl = entity.streamUrl,
                logoUrl = entity.logoUrl,
                category = ChannelCategory.fromKey(entity.category)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            _bundledChannels.value = repository.loadBundledChannels()
        }
        viewModelScope.launch {
            repository.registerCurrentDevice(
                deviceId = currentDeviceId,
                isTv = isTvDevice,
                isTablet = isTabletDevice,
                appVersion = "1.0.0"
            )
        }
    }

    fun selectCategory(category: ChannelCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun openPlayer(channel: Channel) {
        _activePlayerChannel.value = channel
        viewModelScope.launch {
            localPrefs.saveLastChannelId(channel.id)
            repository.recordWatchHistory(channel)
        }
    }

    fun closePlayer() {
        _activePlayerChannel.value = null
    }

    fun switchChannelRelative(delta: Int) {
        val list = allChannels.value
        val current = _activePlayerChannel.value ?: return
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }.takeIf { it >= 0 } ?: 0
        val nextIdx = (idx + delta + list.size) % list.size
        openPlayer(list[nextIdx])
    }

    fun toggleFavorite(channel: Channel) {
        val isFav = favoriteIds.value.contains(channel.id)
        viewModelScope.launch {
            repository.toggleFavorite(channel, isFav)
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            localPrefs.saveLanguage(language)
        }
    }

    fun updateQuality(quality: StreamQuality) {
        viewModelScope.launch {
            localPrefs.saveQuality(quality)
        }
    }

    fun updateSubtitlesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.saveSubtitles(enabled, activeLanguage.value.code)
        }
    }

    fun syncRemoteSources(m3uUrl: String, xmltvUrl: String, apiServerUrl: String) {
        viewModelScope.launch {
            localPrefs.saveSourceUrls(m3uUrl, xmltvUrl, apiServerUrl)
            if (m3uUrl.isNotBlank()) {
                val res = repository.fetchRemoteChannels(m3uUrl, startNumber = 500)
                res.onSuccess { fetched ->
                    _remoteChannels.value = fetched
                    _statusBanner.value = "Loaded ${fetched.size} channels from playlist"
                }.onFailure { err ->
                    _statusBanner.value = "Playlist sync failed: ${err.localizedMessage}"
                }
            } else {
                _remoteChannels.value = emptyList()
            }
            if (xmltvUrl.isNotBlank()) {
                val epgRes = repository.fetchRemoteXmltv(xmltvUrl)
                epgRes.onSuccess { map ->
                    _xmltvPrograms.value = map
                    _statusBanner.value = "XMLTV EPG synced (${map.size} channels)"
                }.onFailure { err ->
                    _statusBanner.value = "XMLTV sync failed: ${err.localizedMessage}"
                }
            }
        }
    }

    fun addCustomChannel(
        name: String,
        streamUrl: String,
        logoUrl: String,
        category: ChannelCategory,
        streamType: StreamType
    ) {
        viewModelScope.launch {
            val res = repository.addCustomChannel(name, streamUrl, logoUrl, category, streamType)
            res.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save channel"
            }
        }
    }

    fun deleteCustomChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteCustomChannel(channelId)
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.removeDevice(deviceId)
        }
    }

    fun getSchedule(channel: Channel, nowMillis: Long = System.currentTimeMillis()): List<EpgProgram> =
        XmltvParser.getScheduleForChannel(
            channel = channel,
            xmltvPrograms = _xmltvPrograms.value,
            language = activeLanguage.value,
            nowMillis = nowMillis
        )
}
