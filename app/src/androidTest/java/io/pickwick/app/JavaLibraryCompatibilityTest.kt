package io.pickwick.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.extractor.utils.Utils
import java.util.stream.Collectors
import java.util.stream.Stream

@RunWith(AndroidJUnit4::class)
class JavaLibraryCompatibilityTest {
    @Test
    fun extractorParsesArtworkAndUrls() {
        assertEquals("a b", Utils.decodeUrlUtf8("a%20b"))
        val images = Stream.of("thumbnail").collect(Collectors.toUnmodifiableList())
        assertEquals(listOf("thumbnail"), images)
    }
}
