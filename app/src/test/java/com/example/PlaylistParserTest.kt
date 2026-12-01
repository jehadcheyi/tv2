package com.example

import com.example.data.parser.M3uParser
import com.example.model.ChannelCategory
import com.example.model.StreamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistParserTest {

    @Test
    fun parseM3uPlaylist_extractsKurdishChannelsAndCategories() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="https://example.com/rudaw.png",Rudaw
            https://live.rudaw.net/hls/rudaw-tv/master.m3u8
            #EXTINF:-1 tvg-logo="https://example.com/nrtsport.png",NRT sport
            https://live20.bozztv.com/giatv/giatv-NRT-SPORT/chunks.m3u8
            #EXTINF:-1 tvg-logo="https://example.com/zarok.png",zaroktv
            https://zindisorani.zaroktv.com.tr/hls/0/stream.m3u8
            #EXTINF:-1,Dash Test
            https://cdn.example.com/live/manifest.mpd
        """.trimIndent()

        val channels = M3uParser.parse(sample)
        assertEquals(4, channels.size)
        assertEquals("Rudaw", channels[0].name)
        assertEquals(ChannelCategory.NEWS, channels[0].category)
        assertTrue(channels[0].featured)
        assertEquals(ChannelCategory.SPORTS, channels[1].category)
        assertEquals(ChannelCategory.KIDS, channels[2].category)
        assertEquals(StreamType.DASH, channels[3].streamType)
    }
}
