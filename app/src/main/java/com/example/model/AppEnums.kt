package com.example.model

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val isRtl: Boolean
) {
    SORANI(code = "ckb", nativeLabel = "کوردی (سۆرانی)", isRtl = true),
    KURMANJI(code = "kmr", nativeLabel = "Kurdî (Kurmancî)", isRtl = false),
    ARABIC(code = "ar", nativeLabel = "العربية", isRtl = true),
    ENGLISH(code = "en", nativeLabel = "English", isRtl = false);

    companion object {
        fun fromName(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: SORANI
    }
}

enum class StreamQuality(val label: String, val maxBitrate: Int) {
    AUTO("Auto (Adaptive)", Int.MAX_VALUE),
    Q1080P("1080p Full HD", 6_000_000),
    Q720P("720p HD", 3_000_000),
    Q480P("480p SD", 1_400_000);

    fun toRuleString(): String = when (this) {
        AUTO -> "AUTO"
        Q1080P -> "1080P"
        Q720P -> "720P"
        Q480P -> "480P"
    }

    companion object {
        fun fromRuleString(raw: String?): StreamQuality = when (raw) {
            "1080P" -> Q1080P
            "720P" -> Q720P
            "480P" -> Q480P
            else -> AUTO
        }
    }
}

enum class StreamType {
    HLS,
    DASH;

    companion object {
        fun fromString(raw: String?): StreamType =
            entries.firstOrNull { it.name == raw } ?: HLS
    }
}

enum class ChannelCategory(val key: String) {
    ALL("All"),
    NEWS("News"),
    GENERAL("General"),
    SPORTS("Sports"),
    KIDS("Kids"),
    DOCUMENTARY("Documentary"),
    RELIGIOUS("Religious"),
    ENTERTAINMENT("Entertainment"),
    CUSTOM("Custom");

    companion object {
        fun fromKey(key: String): ChannelCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GENERAL
    }
}
