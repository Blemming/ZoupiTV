package io.zoupitv.app

import io.zoupitv.app.data.IosProducerClient
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import java.io.IOException

/** Stream selection from an IOS_PRODUCER player response, shaped like a real one. */
class IosProducerClientTest {

    private val id = "woVEjNnAYDI"

    private fun format(itag: Int, mime: String, height: Int = 0, bitrate: Int = 0, ciphered: Boolean = false) =
        JSONObject().put("itag", itag).put("mimeType", mime).put("bitrate", bitrate).apply {
            if (height > 0) put("height", height)
            if (ciphered) put("signatureCipher", "s=x&url=https%3A%2F%2Fexample")
            else put("url", "https://rr.googlevideo.com/videoplayback?itag=$itag")
        }

    private fun response(
        status: String = "OK",
        adaptive: List<JSONObject> = defaultAdaptive,
        muxed: List<JSONObject> = emptyList(),
        videoId: String = id
    ) = JSONObject()
        .put("playabilityStatus", JSONObject().put("status", status).put("reason", "Video unavailable"))
        .put("videoDetails", JSONObject()
            .put("videoId", videoId)
            .put("title", "Save the Fish Family!")
            .put("shortDescription", "Curious George helps")
            .put("keywords", JSONArray(listOf("curious george", "kids")))
            .put("channelId", "UC123"))
        .put("streamingData", JSONObject()
            .put("formats", JSONArray(muxed))
            .put("adaptiveFormats", JSONArray(adaptive)))

    private val defaultAdaptive = listOf(
        format(137, "video/mp4; codecs=\"avc1.640028\"", height = 1080),
        format(136, "video/mp4; codecs=\"avc1.4D401F\"", height = 720),
        format(134, "video/mp4; codecs=\"avc1.4D401E\"", height = 360),
        format(139, "audio/mp4; codecs=\"mp4a.40.5\"", bitrate = 50_000),
        format(140, "audio/mp4; codecs=\"mp4a.40.2\"", bitrate = 130_000)
    )

    @Test
    fun picksBestVideoUnderCapAndBestAudio() {
        val pb = IosProducerClient.toPlayback(id, response(), 720)
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=136", pb.videoUrl)
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=140", pb.audioUrl)
        assertEquals("Save the Fish Family!", pb.title)
        assertEquals("Curious George helps", pb.description)
        assertEquals(listOf("curious george", "kids"), pb.tags)
        assertEquals("https://www.youtube.com/channel/UC123", pb.uploaderUrl)
    }

    @Test
    fun noCapMeansMuxedQualityNotFullHd() {
        val pb = IosProducerClient.toPlayback(id, response(), null)
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=134", pb.videoUrl)
    }

    @Test
    fun capBelowEveryStreamTakesTheSmallest() {
        val pb = IosProducerClient.toPlayback(id, response(), 144)
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=134", pb.videoUrl)
    }

    @Test
    fun cipheredFormatsAreSkipped() {
        val adaptive = listOf(
            format(137, "video/mp4", height = 1080, ciphered = true),
            format(135, "video/mp4", height = 480),
            format(140, "audio/mp4", bitrate = 130_000)
        )
        val pb = IosProducerClient.toPlayback(id, response(adaptive = adaptive), 1080)
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=135", pb.videoUrl)
    }

    @Test
    fun fallsBackToMuxedWithoutAdaptivePair() {
        val pb = IosProducerClient.toPlayback(
            id, response(adaptive = emptyList(), muxed = listOf(format(18, "video/mp4", height = 360))), 720
        )
        assertEquals("https://rr.googlevideo.com/videoplayback?itag=18", pb.videoUrl)
        assertNull(pb.audioUrl)
    }

    @Test(expected = ContentNotAvailableException::class)
    fun unplayableIsPermanent() {
        IosProducerClient.toPlayback(id, response(status = "UNPLAYABLE"), 720)
    }

    @Test(expected = ContentNotAvailableException::class)
    fun loginRequiredIsPermanent() {
        IosProducerClient.toPlayback(id, response(status = "LOGIN_REQUIRED"), 720)
    }

    @Test
    fun botCheckIsItsOwnRetryableType() {
        val bot = JSONObject(response(status = "LOGIN_REQUIRED").toString())
        bot.getJSONObject("playabilityStatus").put("reason", "Sign in to confirm you’re not a bot")
        try {
            IosProducerClient.toPlayback(id, bot, 720)
            org.junit.Assert.fail("expected a bot check")
        } catch (e: IosProducerClient.BotCheckException) {
            org.junit.Assert.assertTrue(e.message!!.contains("not a bot"))
        }
        // Still a ContentNotAvailableException for callers that don't know the subtype.
        org.junit.Assert.assertTrue(
            ContentNotAvailableException::class.java.isAssignableFrom(IosProducerClient.BotCheckException::class.java)
        )
    }

    @Test(expected = IOException::class)
    fun responseForAnotherVideoIsRejected() {
        IosProducerClient.toPlayback(id, response(videoId = "dQw4w9WgXcQ"), 720)
    }

    @Test(expected = IOException::class)
    fun noStreamsIsAnError() {
        IosProducerClient.toPlayback(id, response(adaptive = emptyList()), 720)
    }
}
