package com.example.model

data class Channel(
    val id: String,
    val number: Int,
    val name: String,
    val streamUrl: String,
    val logoUrl: String,
    val category: ChannelCategory,
    val streamType: StreamType = StreamType.HLS,
    val region: String = "Kurdistan",
    val languageTag: String = "Kurdish",
    val featured: Boolean = false,
    val popular: Boolean = false,
    val isCustom: Boolean = false,
    val enabled: Boolean = true,
    val tvgId: String = id
)

data class EpgProgram(
    val id: String,
    val channelId: String,
    val title: String,
    val description: String,
    val category: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long
) {
    fun isLiveAt(nowMillis: Long): Boolean =
        nowMillis in startTimeMillis until endTimeMillis

    fun progressAt(nowMillis: Long): Float {
        if (endTimeMillis <= startTimeMillis) return 0f
        val elapsed = (nowMillis - startTimeMillis).coerceAtLeast(0L)
        val total = endTimeMillis - startTimeMillis
        return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
