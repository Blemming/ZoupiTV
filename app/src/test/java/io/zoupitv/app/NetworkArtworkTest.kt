package io.zoupitv.app

import io.zoupitv.app.data.NetworkArtwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkArtworkTest {
    @Test fun posterBeatsFolderBeatsCover() {
        assertEquals("poster.jpg", NetworkArtwork.folderArt(listOf("cover.jpg", "folder.jpg", "poster.jpg")))
        assertEquals("folder.png", NetworkArtwork.folderArt(listOf("cover.jpg", "folder.png")))
        assertEquals("cover.jpeg", NetworkArtwork.folderArt(listOf("cover.jpeg", "fanart.jpg")))
    }
    @Test fun folderArtKeepsTheShareSpelling() {
        assertEquals("Poster.JPG", NetworkArtwork.folderArt(listOf("Poster.JPG")))
    }
    @Test fun unrelatedImagesAreNotFolderArt() {
        assertNull(NetworkArtwork.folderArt(listOf("fanart.jpg", "poster.gif", "Episode 01.jpg")))
    }
    @Test fun episodeArtMatchesStemOrKodiThumb() {
        assertEquals("Episode 01.jpg", NetworkArtwork.episodeArt("Episode 01.mkv", listOf("Episode 01.jpg", "Episode 01-thumb.jpg")))
        assertEquals("episode 02-thumb.png", NetworkArtwork.episodeArt("Episode 02.mp4", listOf("episode 02-thumb.png")))
        assertNull(NetworkArtwork.episodeArt("Episode 03.mp4", listOf("Episode 30.jpg", "poster.jpg")))
    }
    @Test fun sampleSizeKeepsLongEdgeAtLeastMaxEdge() {
        assertEquals(2, NetworkArtwork.sampleSize(1000, 1500))
        assertEquals(1, NetworkArtwork.sampleSize(800, 1100))
        assertEquals(4, NetworkArtwork.sampleSize(2000, 3000))
        assertEquals(1, NetworkArtwork.sampleSize(300, 450))
    }
}
