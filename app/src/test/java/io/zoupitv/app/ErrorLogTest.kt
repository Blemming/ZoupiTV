package io.zoupitv.app

import io.zoupitv.app.data.ErrorLog
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ErrorLogTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun entryIsOneJsonLineWithCauseChain() {
        val e = RuntimeException("outer", IllegalStateException("root cause"))
        val line = ErrorLog.entry(
            "resolve", "https://www.youtube.com/watch?v=abc", "Title", e, "ERROR_CODE_X",
            nowMs = 0L, version = "1.0", device = "TV"
        ).toString()
        assertFalse(line.contains('\n'))
        val json = JSONObject(line)
        assertEquals("resolve", json.getString("stage"))
        assertEquals("https://www.youtube.com/watch?v=abc", json.getString("url"))
        assertEquals("ERROR_CODE_X", json.getString("detail"))
        assertTrue(json.getString("error").endsWith("IllegalStateException: root cause"))
        assertFalse(json.has("client"))
    }

    @Test
    fun entryRecordsClientAndTheFirstClientsSuppressedFailure() {
        val fallback = RuntimeException("IOS_PRODUCER: Sign in to confirm you're not a bot")
        fallback.addSuppressed(IllegalStateException("Could not get any stream"))
        val json = ErrorLog.entry(
            "resolve", "u", null, fallback, null, nowMs = 0L,
            client = "IOS_PRODUCER (fallback)", version = "1.0", device = "TV"
        )
        assertEquals("IOS_PRODUCER (fallback)", json.getString("client"))
        assertTrue(json.getString("error").contains("[after java.lang.IllegalStateException: Could not get any stream]"))
    }

    @Test
    fun trimKeepsNewestLinesUnderCap() {
        val file = tmp.root.resolve("log.jsonl")
        repeat(100) { ErrorLog.append(file, "line-%03d".format(it), maxBytes = 200) }
        val lines = file.readLines()
        assertTrue(file.length() <= 200)
        assertEquals("line-099", lines.last())
        assertEquals(lines.indices.map { "line-%03d".format(100 - lines.size + it) }, lines)
    }
}
