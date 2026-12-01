package com.example.data.parser

import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.StreamType
import java.security.MessageDigest

object M3uParser {

    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val tvgIdRegex = Regex("""tvg-id="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")

    private val featuredKeywords = setOf(
        "rudaw", "kurdistan24", "nrt", "ava media", "kenal 8", "kurdsat",
        "waar hd", "kurdistan tv", "trt kurdi", "zaroktv", "nrt sport", "ava sport"
    )

    private val popularKeywords = setOf(
        "rudaw", "kurdistan24", "nrt", "ava media", "kenal 8", "kurdsat",
        "kurdsat news", "waar hd", "kurdistan tv", "welat tv", "speda",
        "payam tv", "trt kurdi", "nrt sport", "ava sport", "al-jazeera", "bbc news", "cnn news"
    )

    fun parse(rawContent: String, startNumber: Int = 1): List<Channel> {
        val lines = rawContent.lines()
        val channels = mutableListOf<Channel>()
        var pendingMeta: String? = null
        var channelNum = startNumber

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTM3U")) continue

            if (line.startsWith("#EXTINF")) {
                pendingMeta = line
                continue
            }

            if (line.startsWith("#")) continue

            // URL line
            if (line.startsWith("http://", ignoreCase = true) || line.startsWith("https://", ignoreCase = true)) {
                val meta = pendingMeta ?: "#EXTINF:-1,Channel $channelNum"
                val name = meta.substringAfterLast(",", "").trim().ifBlank { "Channel $channelNum" }
                val logoUrl = logoRegex.find(meta)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val tvgId = tvgIdRegex.find(meta)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val groupTitle = groupRegex.find(meta)?.groupValues?.getOrNull(1)?.trim().orEmpty()

                val category = inferCategory(name, groupTitle)
                val streamType = if (line.contains(".mpd", ignoreCase = true)) StreamType.DASH else StreamType.HLS
                val stableId = buildStableId(name, line)
                val lowerName = name.lowercase()
                val region = inferRegion(lowerName, line)
                val languageTag = inferLanguageTag(lowerName, region)

                channels.add(
                    Channel(
                        id = stableId,
                        number = channelNum++,
                        name = formatDisplayName(name),
                        streamUrl = line,
                        logoUrl = logoUrl,
                        category = category,
                        streamType = streamType,
                        region = region,
                        languageTag = languageTag,
                        featured = featuredKeywords.any { lowerName.contains(it) },
                        popular = popularKeywords.any { lowerName.contains(it) },
                        tvgId = tvgId.ifBlank { stableId }
                    )
                )
                pendingMeta = null
            }
        }
        return channels.distinctBy { it.id }
    }

    fun buildStableId(name: String, url: String): String {
        val slug = name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "ch" }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray())
            .take(4)
            .joinToString("") { "%02x".format(it) }
        return "${slug}_$hash"
    }

    private fun formatDisplayName(raw: String): String {
        return raw.replace("_", " ").trim()
    }

    private fun inferCategory(name: String, groupTitle: String): ChannelCategory {
        val combined = "$name $groupTitle".lowercase()
        return when {
            combined.contains("sport") || combined.contains("varzesh") || combined.contains("world cup") || combined.contains("fifa") ->
                ChannelCategory.SPORTS
            combined.contains("kid") || combined.contains("zarok") || combined.contains("cocuk") || combined.contains("baxcha") || combined.contains("cbeebies") ->
                ChannelCategory.KIDS
            combined.contains("quran") || combined.contains("eman") || combined.contains("iman") ||
                combined.contains("bangawaz") || combined.contains("mihrab") || combined.contains("sunna") ||
                combined.contains("makkah") || combined.contains("huda") || combined.contains("amozhgary") ||
                combined.contains("farmoda") || combined.contains("shna") ->
                ChannelCategory.RELIGIOUS
            combined.contains("doc") || combined.contains("geo") || combined.contains("earth") ||
                combined.contains("nature") || combined.contains("discovery") || combined.contains("mostanad") ||
                combined.contains("animal") || combined.contains("parwarda") ->
                ChannelCategory.DOCUMENTARY
            combined.contains("news") || combined.contains("rudaw") || combined.contains("kurdistan24") ||
                combined.contains("jazeera") || combined.contains("bbc arabic") || combined.contains("bbc news") ||
                combined.contains("arabiya") || combined.contains("hadath") || combined.contains("cnn") ||
                combined.contains("dw ") || combined.contains("rt arabic") || combined.contains("sharq") ||
                combined.contains("mubasher") || combined.contains("iraqia news") || combined.contains("sharqiya") ->
                ChannelCategory.NEWS
            combined.contains("drama") || combined.contains("entertainment") || combined.contains("kitchen") ||
                combined.contains("mix") || combined.contains("speda drama") ->
                ChannelCategory.ENTERTAINMENT
            else -> ChannelCategory.GENERAL
        }
    }

    private fun inferRegion(lowerName: String, url: String): String {
        return when {
            lowerName.contains("rudaw") || lowerName.contains("kurd") || lowerName.contains("nrt") ||
                lowerName.contains("ava") || lowerName.contains("kenal 8") || lowerName.contains("waar") ||
                lowerName.contains("welat") || lowerName.contains("speda") || lowerName.contains("payam") ||
                lowerName.contains("halabja") || lowerName.contains("rojhelat") || lowerName.contains("zarok") ||
                lowerName.contains("gali") || lowerName.contains("ranya") || lowerName.contains("kirkuk") ||
                lowerName.contains("kikuk") || lowerName.contains("znar") || lowerName.contains("amozhgary") ||
                lowerName.contains("tishk") || lowerName.contains("parwarda") || lowerName.contains("shna") ||
                lowerName.contains("khak") || lowerName.contains("bask") || lowerName.contains("barin") ||
                lowerName.contains("garyan") || lowerName.contains("qalat") || lowerName.contains("niroj") ||
                lowerName.contains("soran") || lowerName.contains("afarin") || lowerName.contains("derin") ||
                url.contains("kurd", ignoreCase = true) || url.contains("badinan", ignoreCase = true) ||
                url.contains("halabja", ignoreCase = true) -> "Kurdistan"
            lowerName.contains("irib") || lowerName.contains("iran") || lowerName.contains("mostanad") -> "Iran"
            lowerName.contains("bbc") || lowerName.contains("cnn") || lowerName.contains("nat geo") ||
                lowerName.contains("love nature") -> "International"
            lowerName.contains("trt") -> "Turkey"
            else -> "Middle East"
        }
    }

    private fun inferLanguageTag(lowerName: String, region: String): String {
        return when {
            region == "Kurdistan" -> "Kurdish"
            lowerName.contains("bbc news") || lowerName.contains("cnn") ||
                lowerName.contains("bbc earth") || lowerName.contains("bbc kids") ||
                lowerName.contains("love nature") || lowerName.contains("nat geo wild") -> "English"
            region == "Iran" -> "Persian"
            lowerName.contains("trt 1") || lowerName.contains("trt cocuk") -> "Turkish"
            else -> "Arabic"
        }
    }
}
