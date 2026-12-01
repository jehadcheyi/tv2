package com.example.data

import android.content.Context
import android.os.Build
import com.example.data.local.CustomChannelEntity
import com.example.data.local.FavoriteChannelEntity
import com.example.data.local.KurdVisionDao
import com.example.data.local.RegisteredDeviceEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.parser.M3uParser
import com.example.data.parser.XmltvParser
import com.example.data.remote.PlaylistFetcher
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import com.example.model.StreamType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class KurdVisionRepository(
    private val dao: KurdVisionDao,
    private val appContext: Context,
    private val fetcher: PlaylistFetcher = PlaylistFetcher()
) {

    suspend fun loadBundledChannels(): List<Channel> = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open("channels.m3u").bufferedReader().use { it.readText() }
        M3uParser.parse(raw)
    }

    suspend fun fetchRemoteChannels(m3uUrl: String, startNumber: Int): Result<List<Channel>> =
        fetcher.fetchText(m3uUrl).map { raw -> M3uParser.parse(raw, startNumber = startNumber) }

    suspend fun fetchRemoteXmltv(xmltvUrl: String): Result<Map<String, List<EpgProgram>>> =
        fetcher.fetchText(xmltvUrl).map { raw -> XmltvParser.parseXmltv(raw) }

    fun observeFavorites(): Flow<List<FavoriteChannelEntity>> = dao.observeFavorites()

    suspend fun toggleFavorite(channel: Channel, isCurrentlyFavorite: Boolean) {
        if (isCurrentlyFavorite) {
            dao.deleteFavorite(channel.id)
        } else {
            dao.insertFavorite(
                FavoriteChannelEntity(
                    channelId = channel.id,
                    channelName = channel.name,
                    category = channel.category.key,
                    logoUrl = channel.logoUrl,
                    streamUrl = channel.streamUrl
                )
            )
        }
    }

    fun observeHistory(): Flow<List<WatchHistoryEntity>> = dao.observeHistory()

    suspend fun recordWatchHistory(channel: Channel) {
        dao.upsertHistory(
            WatchHistoryEntity(
                channelId = channel.id,
                channelName = channel.name,
                category = channel.category.key,
                logoUrl = channel.logoUrl,
                streamUrl = channel.streamUrl,
                lastWatchedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observeDevices(): Flow<List<RegisteredDeviceEntity>> = dao.observeDevices()

    suspend fun registerCurrentDevice(
        deviceId: String,
        isTv: Boolean,
        isTablet: Boolean,
        appVersion: String
    ) {
        val platform = when {
            isTv -> "ANDROID_TV"
            isTablet -> "TABLET"
            else -> "MOBILE"
        }
        val deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            .trim()
            .ifBlank { "Android Device" }
        dao.upsertDevice(
            RegisteredDeviceEntity(
                deviceId = deviceId,
                deviceName = deviceName,
                platform = platform,
                appVersion = appVersion,
                active = true,
                lastSeenAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeDevice(deviceId: String) {
        dao.deleteDevice(deviceId)
    }

    fun observeCustomChannels(): Flow<List<CustomChannelEntity>> = dao.observeCustomChannels()

    suspend fun addCustomChannel(
        name: String,
        streamUrl: String,
        logoUrl: String,
        category: ChannelCategory,
        streamType: StreamType
    ): Result<Unit> = try {
        val cleanName = name.trim().take(120)
        val cleanUrl = streamUrl.trim().take(1000)
        require(cleanName.isNotEmpty()) { "Channel name is required" }
        require(cleanUrl.startsWith("http://", ignoreCase = true) || cleanUrl.startsWith("https://", ignoreCase = true)) {
            "Stream URL must start with http:// or https://"
        }
        val id = "custom_${M3uParser.buildStableId(cleanName, cleanUrl)}"
        dao.insertCustomChannel(
            CustomChannelEntity(
                id = id,
                name = cleanName,
                streamUrl = cleanUrl,
                logoUrl = logoUrl.trim(),
                category = category.key,
                streamType = streamType.name,
                enabled = true
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteCustomChannel(channelId: String) {
        dao.deleteCustomChannel(channelId)
    }
}
