package io.zoupitv.app

import io.zoupitv.app.data.StreamChunker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamChunkerTest {

    @Test
    fun `googlevideo hosts match, others do not`() {
        assertTrue(StreamChunker.isGoogleVideo("rr3---sn-abc.googlevideo.com"))
        assertTrue(StreamChunker.isGoogleVideo("googlevideo.com"))
        assertFalse(StreamChunker.isGoogleVideo("evilgooglevideo.com"))
        assertFalse(StreamChunker.isGoogleVideo("youtube.com"))
        assertFalse(StreamChunker.isGoogleVideo(null))
    }

    @Test
    fun `clen is read from the query`() {
        assertEquals(
            123456L,
            StreamChunker.clenOf("https://r.googlevideo.com/videoplayback?itag=22&clen=123456&x=1")
        )
        assertNull(StreamChunker.clenOf("https://r.googlevideo.com/videoplayback?itag=22"))
        assertNull(StreamChunker.clenOf("https://r.googlevideo.com/videoplayback?clen=0"))
        assertNull(StreamChunker.clenOf("https://r.googlevideo.com/videoplayback?clen=abc"))
        // No query string at all.
        assertNull(StreamChunker.clenOf("https://r.googlevideo.com/videoplayback"))
    }

    @Test
    fun `chunkUrl appends range and rn, preserving other params`() {
        assertEquals(
            "https://h/vp?itag=22&clen=100&range=0-99&rn=1",
            StreamChunker.chunkUrl("https://h/vp?itag=22&clen=100", 0, 99, 1)
        )
    }

    @Test
    fun `chunkUrl replaces stale range and rn params`() {
        assertEquals(
            "https://h/vp?itag=22&range=50-149&rn=2",
            StreamChunker.chunkUrl("https://h/vp?range=0-49&rn=1&itag=22", 50, 149, 2)
        )
    }

    @Test
    fun `chunkUrl handles a bare url without a query`() {
        assertEquals(
            "https://h/vp?range=0-9&rn=0",
            StreamChunker.chunkUrl("https://h/vp", 0, 9, 0)
        )
    }

    @Test
    fun `chunkBytesFor caps audio at thirty seconds of media`() {
        // The 2026-12-16 failing URL: itag 251, 25129644 bytes over 1533 s
        // (~16 KB/s). 2 MiB would be ~128 s per request and got a 403.
        val url = "https://r.googlevideo.com/videoplayback?itag=251&clen=25129644&dur=1533.001"
        val bytes = StreamChunker.chunkBytesFor(url, 25129644)
        assertEquals(491_773L, bytes)
    }

    @Test
    fun `chunkBytesFor keeps full chunks for high-bitrate video`() {
        val url = "https://r.googlevideo.com/videoplayback?itag=299&clen=1019094797&dur=1532.983"
        assertEquals(StreamChunker.CHUNK_BYTES, StreamChunker.chunkBytesFor(url, 1019094797))
        assertEquals(8L shl 20, StreamChunker.chunkBytesFor(url, 1019094797, maxBytes = 8L shl 20))
    }

    @Test
    fun `chunkBytesFor falls back without a usable dur`() {
        assertEquals(StreamChunker.CHUNK_BYTES, StreamChunker.chunkBytesFor("https://h/vp?clen=100", 100))
        assertEquals(StreamChunker.CHUNK_BYTES, StreamChunker.chunkBytesFor("https://h/vp?clen=100&dur=0", 100))
        // A tiny stream over a long dur still asks for a sane minimum.
        assertEquals(64L * 1024, StreamChunker.chunkBytesFor("https://h/vp?clen=1000&dur=3600", 1000))
    }

    @Test
    fun `clientOf reads the c parameter`() {
        assertEquals("VISIONOS", StreamChunker.clientOf("https://r.googlevideo.com/videoplayback?itag=251&c=VISIONOS&clen=1"))
        assertNull(StreamChunker.clientOf("https://r.googlevideo.com/videoplayback?itag=251"))
        assertNull(StreamChunker.clientOf(null))
    }
}
