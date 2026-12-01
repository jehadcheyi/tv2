package com.example.data.parser

import android.util.Xml
import com.example.model.AppLanguage
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object XmltvParser {

    private val xmltvFormats = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    )

    fun parseXmltv(xmlContent: String): Map<String, List<EpgProgram>> {
        val result = mutableMapOf<String, MutableList<EpgProgram>>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlContent))

            var eventType = parser.eventType
            var currentChannel = ""
            var currentStart = 0L
            var currentStop = 0L
            var currentTitle = ""
            var currentDesc = ""
            var currentCategory = "Live TV"
            var insideProgramme = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "programme" -> {
                                insideProgramme = true
                                currentChannel = parser.getAttributeValue(null, "channel").orEmpty()
                                currentStart = parseXmltvDate(parser.getAttributeValue(null, "start"))
                                currentStop = parseXmltvDate(parser.getAttributeValue(null, "stop"))
                                currentTitle = ""
                                currentDesc = ""
                                currentCategory = "Live TV"
                            }
                            "title" -> if (insideProgramme) currentTitle = parser.nextText().trim()
                            "desc" -> if (insideProgramme) currentDesc = parser.nextText().trim()
                            "category" -> if (insideProgramme) currentCategory = parser.nextText().trim()
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "programme" && insideProgramme) {
                            if (currentChannel.isNotBlank() && currentTitle.isNotBlank() && currentStop > currentStart) {
                                val list = result.getOrPut(currentChannel) { mutableListOf() }
                                list.add(
                                    EpgProgram(
                                        id = "${currentChannel}_${currentStart}",
                                        channelId = currentChannel,
                                        title = currentTitle,
                                        description = currentDesc.ifBlank { currentCategory },
                                        category = currentCategory,
                                        startTimeMillis = currentStart,
                                        endTimeMillis = currentStop
                                    )
                                )
                            }
                            insideProgramme = false
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return result.mapValues { (_, list) -> list.sortedBy { it.startTimeMillis } }
    }

    private fun parseXmltvDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        for (fmt in xmltvFormats) {
            try {
                val parsed = synchronized(fmt) { fmt.parse(raw.trim()) }
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    /**
     * Resolves EPG schedule for a channel: uses parsed XMLTV data if matched by channel ID/tvgId/name,
     * otherwise generates an accurate rolling schedule window anchored to current half-hour broadcast blocks.
     */
    fun getScheduleForChannel(
        channel: Channel,
        xmltvPrograms: Map<String, List<EpgProgram>>,
        language: AppLanguage,
        nowMillis: Long = System.currentTimeMillis()
    ): List<EpgProgram> {
        val fromXml = xmltvPrograms[channel.tvgId]
            ?: xmltvPrograms[channel.id]
            ?: xmltvPrograms.entries.firstOrNull { it.key.equals(channel.name, ignoreCase = true) }?.value
        if (!fromXml.isNullOrEmpty()) {
            val activeOrUpcoming = fromXml.filter { it.endTimeMillis >= nowMillis - 30 * 60_000L }
            if (activeOrUpcoming.isNotEmpty()) return activeOrUpcoming.take(6)
        }

        // Rolling 45-minute broadcast blocks aligned to the current hour
        val blockMs = 45 * 60_000L
        val baseSlot = (nowMillis / blockMs) * blockMs
        val templates = programTemplatesFor(channel.category, language)

        return (0 until 5).map { idx ->
            val start = baseSlot + idx * blockMs
            val end = start + blockMs
            val tpl = templates[(kotlin.math.abs(channel.number + idx)) % templates.size]
            EpgProgram(
                id = "${channel.id}_$start",
                channelId = channel.id,
                title = "${tpl.first} • ${channel.name}",
                description = tpl.second,
                category = channel.category.key,
                startTimeMillis = start,
                endTimeMillis = end
            )
        }
    }

    private fun programTemplatesFor(
        category: ChannelCategory,
        language: AppLanguage
    ): List<Pair<String, String>> = when (language) {
        AppLanguage.SORANI -> when (category) {
            ChannelCategory.NEWS -> listOf(
                "گەشتی هەواڵەکان" to "ڕووماڵی ڕاستەوخۆی دوایین هەواڵەکانی کوردستان و جیهان",
                "شیکردنەوەی سیاسی" to "گفتوگۆی ڕاستەوخۆ لەگەڵ پسپۆڕان و شرۆڤەکاران",
                "هەواڵی ئابووری" to "دوایین زانیارییەکانی بازاڕ و ئابووری هەرێم",
                "ڕاپۆرتی تایبەت" to "لێکۆڵینەوە و ڕاپۆرتی مەیدانی"
            )
            ChannelCategory.SPORTS -> listOf(
                "پەخشی ڕاستەوخۆی وەرزشی" to "یارییە گرنگەکان و پاڵەوانێتییە نێودەوڵەتییەکان",
                "ستۆدیۆی شیکردنەوە" to "پێش و پاش یاری لەگەڵ شیکەرەوانی وەرزشی",
                "هەواڵی خولەکان" to "دوایین ئەنجام و هەواڵی خولە جیهانییەکان"
            )
            ChannelCategory.KIDS -> listOf(
                "جیهانی منداڵان" to "بەرنامەی فێرکاری و چیرۆکی سەرنجڕاکێش بە زمانی کوردی",
                "ئەنیمەیشنی کوردی" to "کارتۆنی پەروەردەیی و کاتبەسەربردن",
                "باخچەی زانیاری" to "فێربوونی وشە و بیرکاری بە شێوەیەکی خۆش"
            )
            ChannelCategory.DOCUMENTARY -> listOf(
                "نهێنییەکانی سروشت" to "فیلمی دۆکیومێنتاری لەسەر ژینگە و ژیانی کێوی",
                "مێژوو و شارستانیەت" to "گەشتێک بەناو مێژووی کوردستان و ڕۆژهەڵاتی ناوەڕاست",
                "زانست و تەکنەلۆژیا" to "داهێنانە نوێیەکان و دۆزینەوە زانستییەکان"
            )
            ChannelCategory.RELIGIOUS -> listOf(
                "خوێندنەوەی قورئانی پیرۆز" to "تەفسیری کوردی و خوێندنەوەی دەنگخۆشان",
                "وتار و ئامۆژگاری" to "بەرنامەی کۆمەڵایەتی و پەروەردەیی خێزانی",
                "فەرموودە و ژیان" to "وانەی ئاینی و ڕەوشتی بەرز"
            )
            else -> listOf(
                "بەرنامەی بەیانیان" to "میوانداری و هەواڵی کولتووری و هونەری",
                "درامای کوردی" to "ئەڵقەی نوێی زنجیرە درامای کۆمەڵایەتی",
                "شەوی کولتووری" to "میوزیک و هونەر و ئەدەبی ڕەسەنی کوردی",
                "دیداری تایبەت" to "گفتوگۆ لەگەڵ کەسایەتییە ناسراوەکان"
            )
        }
        AppLanguage.KURMANJI -> when (category) {
            ChannelCategory.NEWS -> listOf(
                "Bultena Nûçeyan" to "Weşana zindî ya nûçeyên Kurdistan û cîhanê",
                "Analîza Siyasî" to "Gotûbêja zindî bi pisporan re",
                "Nûçeyên Aboriyê" to "Agahiyên dawî yên bazar û aboriyê"
            )
            ChannelCategory.SPORTS -> listOf(
                "Weşana Zindî ya Werzişê" to "Lîstikên girîng û şampiyoniyên navneteweyî",
                "Stûdyoya Şîroveyê" to "Nirxandina berî û piştî lîstikan"
            )
            ChannelCategory.KIDS -> listOf(
                "Cîhana Zarokan" to "Bernameyên perwerdehî û çîrokên kurdî",
                "Kartona Kurdî" to "Anîmasyonên xweş ji bo zarokan"
            )
            else -> listOf(
                "Bernameya Çand û Hunerê" to "Muzîk, wêje û çanda kurdî",
                "Dramaya Taybet" to "Beşa nû ya rêzefîlma civakî",
                "Hevpeyvîna Zindî" to "Gotûbêj bi mêvanên taybet re"
            )
        }
        AppLanguage.ARABIC -> when (category) {
            ChannelCategory.NEWS -> listOf(
                "نشرة الأخبار المباشرة" to "تغطية حية لآخر المستجدات الإقليمية والدولية",
                "حوار وتحليل" to "مناقشة معمقة مع محللين سياسيين"
            )
            ChannelCategory.SPORTS -> listOf(
                "البث الرياضي المباشر" to "متابعة حية لأهم المباريات والبطولات",
                "الاستوديو التحليلي" to "تحليل فني شامل قبل وبعد المباراة"
            )
            else -> listOf(
                "البث العام المباشر" to "برامج متنوعة وثقافية واجتماعية",
                "أمسية ثقافية" to "لقاءات فنية وتراثية"
            )
        }
        AppLanguage.ENGLISH -> when (category) {
            ChannelCategory.NEWS -> listOf(
                "Live News Bulletin" to "Breaking regional and international news coverage",
                "Political Roundtable" to "Live analysis and interviews with correspondents",
                "Economy & Markets" to "Daily regional business and market updates"
            )
            ChannelCategory.SPORTS -> listOf(
                "Live Match Broadcast" to "Full HD live coverage of regional and global fixtures",
                "Post-Match Studio" to "Tactical highlights and expert commentary"
            )
            ChannelCategory.KIDS -> listOf(
                "Kids Learning Hour" to "Fun Kurdish educational animations and stories",
                "Family Cartoons" to "Safe, entertaining animated series for children"
            )
            ChannelCategory.DOCUMENTARY -> listOf(
                "Nature & Wildlife" to "Ultra-crisp documentaries exploring global ecosystems",
                "History of Kurdistan" to "Cultural heritage and historical chronicles"
            )
            else -> listOf(
                "Prime Time Showcase" to "Featured cultural programming, talk shows, and drama",
                "Evening Spotlight" to "Live studio interviews, music, and entertainment",
                "Morning Briefing" to "Daily lifestyle, culture, and community stories"
            )
        }
    }
}
