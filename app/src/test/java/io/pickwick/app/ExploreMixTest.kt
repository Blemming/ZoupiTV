package io.pickwick.app

import io.pickwick.app.data.Video
import io.pickwick.app.data.Source
import io.pickwick.app.data.SourceKind
import io.pickwick.app.ui.VideoItem
import io.pickwick.app.ui.exploreMix
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExploreMixTest {
    private fun item(id: Int, channel: String = "Channel", progress: Float? = null) = VideoItem(
        Video("https://www.youtube.com/watch?v=${id.toString().padStart(11, '0')}",
            "Video $id", channel, null, 300), progress
    )

    @Test
    fun balancesSourcesWithDifferentLibrarySizes() {
        val large = (1..30).map { item(it, "Large") }
        val small = (31..32).map { item(it, "Small") }
        val result = exploreMix(listOf(large, small), random = Random(1), limit = 4)
        assertEquals(mapOf("Large" to 2, "Small" to 2), result.groupingBy { it.video.channelName }.eachCount())
    }

    @Test
    fun deduplicatesTheSameVideoAcrossChannelsAndPlaylists() {
        val original = item(1)
        val alternate = original.copy(video = original.video.copy(url = original.video.url + "&t=10"))
        val result = exploreMix(listOf(listOf(original, item(2)), listOf(alternate, item(3))))
        assertEquals(3, result.size)
        assertEquals(3, result.map { it.video.videoId }.toSet().size)
    }

    @Test
    fun preservesSelectionAndOrderWhenTheCachesRefresh() {
        val groups = listOf((1..10).map { item(it) }, (11..20).map { item(it) })
        val initial = exploreMix(groups, random = Random(1), limit = 6)
        val refreshed = exploreMix(groups.reversed(), initial, Random(99), limit = 6)
        assertEquals(initial.map { it.video.url }, refreshed.map { it.video.url })
        val shuffled = exploreMix(groups, random = Random(99), limit = 6)
        assertNotEquals(initial.map { it.video.url }, shuffled.map { it.video.url })
    }

    @Test
    fun dropsRemovedContentAndUpdatesProgressWithoutMovingExistingVideos() {
        val previous = listOf(item(1), item(2), item(3))
        val allowed = listOf(item(2, progress = 1f), item(3, progress = 0.5f), item(4), item(5, progress = 1f))
        val result = exploreMix(listOf(allowed), previous, Random(1))
        assertEquals(listOf(item(2).video.url, item(3).video.url, item(4).video.url), result.map { it.video.url })
        assertEquals(1f, result[0].progress)
        assertEquals(0.5f, result[1].progress)
    }

    @Test
    fun handlesEmptyAndFullyWatchedLibraries() {
        assertTrue(exploreMix(emptyList()).isEmpty())
        assertTrue(exploreMix(listOf(listOf(item(1, progress = 1f)))).isEmpty())
        assertEquals(listOf(item(2, progress = 0.5f)),
            exploreMix(listOf(listOf(item(1, progress = 1f), item(2, progress = 0.5f)))))
    }

    @Test
    fun capsTheFeedAndDoesNotMergeUnrecognizedUrls() {
        val many = (1..100).map { item(it) }
        assertEquals(24, exploreMix(listOf(many)).size)
        val unknown = listOf("https://example.com/a", "https://example.com/b").map {
            item(1).copy(video = item(1).video.copy(url = it))
        }
        assertEquals(2, exploreMix(listOf(unknown)).size)
    }

    @Test
    fun replacesRevokedSourceContextWithTheRemainingAllowedPlaylist() {
        val old = Source("old", "https://www.youtube.com/playlist?list=old", "Old", null, SourceKind.PLAYLIST, 100)
        val allowed = old.copy(id = "allowed", url = "https://www.youtube.com/playlist?list=allowed", timeMultiplierPercent = 25)
        val previous = item(1).copy(source = old)
        val current = previous.copy(source = allowed)
        assertEquals(allowed, exploreMix(listOf(listOf(current)), listOf(previous)).single().source)
    }
}
