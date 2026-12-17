package io.zoupitv.app.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import java.io.IOException

/**
 * Stream fallback for YouTube videos marked "made for kids".
 *
 * Since late 2026 YouTube answers those videos as UNPLAYABLE to the VISIONOS
 * client NewPipeExtractor asks, so `StreamInfo.getInfo` ends in "Could not get
 * any stream" — and on a kids' player that is most of the catalog
 * (TeamNewPipe/NewPipe#14015). The IOS_PRODUCER client still serves them, with
 * plain stream URLs: no poToken, no signature cipher, no `n` parameter, so the
 * response is usable as-is. This mirrors yt-dlp and the pending upstream fix
 * (TeamNewPipe/NewPipeExtractor#1597); drop this file once an extractor release
 * that contains that fix is adopted.
 *
 * The client only returns H.264 (≤1080p) + AAC and no captions — fine here, and
 * H.264 is what the Hisense decoder handles best anyway.
 */
internal object IosProducerClient {

    // Values from yt-dlp's ios_producer client (yt_dlp/extractor/youtube/_base.py).
    private const val CLIENT_NAME = "IOS_PRODUCER"
    private const val CLIENT_ID = "92"
    private const val CLIENT_VERSION = "0.147.945"
    private const val DEVICE_MODEL = "iPhone16,2"
    private const val OS_VERSION = "18.3.2.22D82"
    private const val USER_AGENT =
        "com.google.ios.youtubeproducer/$CLIENT_VERSION ($DEVICE_MODEL; U; CPU iOS 18_3_2 like Mac OS X;)"
    private const val PLAYER_URL = "https://youtubei.googleapis.com/youtubei/v1/player"

    /**
     * Height used when the caller passes no cap. Without a cap the NewPipe path
     * returns its best muxed stream, which YouTube serves at ~360p; this client
     * has no muxed streams, so the equivalent is a 360p video-only + audio pair
     * rather than the 1080p a missing cap would otherwise pick.
     */
    internal const val UNCAPPED_HEIGHT = 360

    /**
     * YouTube's "Sign in to confirm you're not a bot" answer. Unlike the other
     * non-OK statuses it is about this client's recent traffic, not the video:
     * the same video resolved fine an hour after a bot check (2026-12-17), so
     * callers retry it after a pause. Still a [ContentNotAvailableException]
     * so anything that doesn't know about it keeps treating it as permanent.
     */
    class BotCheckException(message: String) : ContentNotAvailableException(message)

    /** The raw player response. Blocking: call from an IO dispatcher. */
    fun fetchPlayerResponse(videoId: String, languageCode: String, countryCode: String): JSONObject {
        val body = JSONObject()
            .put("context", JSONObject()
                .put("client", JSONObject()
                    .put("clientName", CLIENT_NAME)
                    .put("clientVersion", CLIENT_VERSION)
                    .put("deviceMake", "Apple")
                    .put("deviceModel", DEVICE_MODEL)
                    .put("osName", "iPhone")
                    .put("osVersion", OS_VERSION)
                    .put("platform", "MOBILE")
                    .put("hl", languageCode)
                    .put("gl", countryCode)
                    .put("utcOffsetMinutes", 0))
                .put("request", JSONObject().put("useSsl", true))
                .put("user", JSONObject().put("lockedSafetyMode", false)))
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)

        val request = Request.Builder()
            .url("$PLAYER_URL?prettyPrint=false&id=$videoId")
            .header("User-Agent", USER_AGENT)
            .header("X-YouTube-Client-Name", CLIENT_ID)
            .header("X-YouTube-Client-Version", CLIENT_VERSION)
            .header("X-Goog-Api-Format-Version", "2")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        Http.client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("$CLIENT_NAME player answered HTTP ${resp.code}")
            return JSONObject(resp.body?.string() ?: throw IOException("$CLIENT_NAME player sent no body"))
        }
    }

    /**
     * Picks streams the same way [YouTubeRepository.resolvePlayback] does: the
     * best mp4 video-only stream up to [maxHeight] plus the best audio, else the
     * best muxed stream. A non-OK playability status (private, members-only,
     * age-gated — this client is never signed in) is reported as content that
     * isn't available, so callers don't retry it — except a bot check, which is
     * a [BotCheckException].
     */
    fun toPlayback(videoId: String, response: JSONObject, maxHeight: Int?): YouTubeRepository.Playback {
        val playability = response.optJSONObject("playabilityStatus")
        val status = playability?.optString("status").orEmpty()
        if (!status.equals("OK", ignoreCase = true)) {
            val reason = playability?.optString("reason").orEmpty().ifBlank { status.ifBlank { "no status" } }
            if (reason.contains("not a bot", ignoreCase = true)) throw BotCheckException("$CLIENT_NAME: $reason")
            throw ContentNotAvailableException("$CLIENT_NAME: $reason")
        }

        val details = response.optJSONObject("videoDetails")
        // A response for another video means YouTube redirected the request.
        details?.optString("videoId")?.takeIf { it.isNotEmpty() && it != videoId }?.let {
            throw IOException("$CLIENT_NAME answered for $it instead of $videoId")
        }
        val streaming = response.optJSONObject("streamingData")
        val adaptive = streaming?.optJSONArray("adaptiveFormats").urlFormats()
        val muxed = streaming?.optJSONArray("formats").urlFormats()

        val cap = maxHeight ?: UNCAPPED_HEIGHT
        val videos = adaptive.filter { it.mime.startsWith("video/") && it.height > 0 }
        val inCap = videos.filter { it.height <= cap }
        // Same preference as the NewPipe path: mp4 at the best height, then any
        // container; if nothing fits the cap, the smallest stream beats nothing.
        val bestVideo = inCap.filter { it.mime.startsWith("video/mp4") }.maxByOrNull { it.height }
            ?: inCap.maxByOrNull { it.height }
            ?: videos.minByOrNull { it.height }
        val audios = adaptive.filter { it.mime.startsWith("audio/") }
        val bestAudio = audios.filter { it.mime.startsWith("audio/mp4") }.maxByOrNull { it.bitrate }
            ?: audios.maxByOrNull { it.bitrate }

        val title = details?.optString("title").orEmpty()
        val description = details?.optString("shortDescription").orEmpty()
        val tags = details?.optJSONArray("keywords")?.let { k -> (0 until k.length()).mapNotNull { k.optString(it).ifEmpty { null } } }
            .orEmpty()
        val uploaderUrl = details?.optString("channelId")?.takeIf { it.isNotEmpty() }
            ?.let { "https://www.youtube.com/channel/$it" }

        if (bestVideo != null && bestAudio != null) {
            return YouTubeRepository.Playback(
                title, bestVideo.url, bestAudio.url,
                description = description, tags = tags, uploaderUrl = uploaderUrl
            )
        }
        val bestMuxed = muxed.filter { it.mime.startsWith("video/") }.maxByOrNull { it.height }
            ?: throw IOException("$CLIENT_NAME returned no playable stream")
        return YouTubeRepository.Playback(
            title, bestMuxed.url, null,
            description = description, tags = tags, uploaderUrl = uploaderUrl
        )
    }

    private class Format(val url: String, val mime: String, val height: Int, val bitrate: Int)

    /** Formats with a direct URL; ciphered ones would need the JS player, which this client never needs. */
    private fun JSONArray?.urlFormats(): List<Format> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i ->
            val f = optJSONObject(i) ?: return@mapNotNull null
            val url = f.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            Format(url, f.optString("mimeType"), f.optInt("height", 0), f.optInt("bitrate", 0))
        }
    }
}
