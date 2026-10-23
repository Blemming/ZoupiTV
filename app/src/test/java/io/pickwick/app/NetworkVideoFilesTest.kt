package io.pickwick.app

import io.pickwick.app.data.NetworkFile
import io.pickwick.app.data.preferMp4Companions
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkVideoFilesTest {
    private fun file(path: String, size: Long = 100) = NetworkFile(path.substringAfterLast('/'), path, false, size)

    @Test fun sameFolderMp4ReplacesOnlyItsAviCompanion() {
        val avi = file("Season 1/Episode.avi")
        val mp4 = file("Season 1/Episode.mp4")
        val other = file("Season 1/Other.avi")
        val mkv = file("Season 1/Episode.mkv")
        assertEquals(listOf(mp4, other, mkv), preferMp4Companions(listOf(avi, mp4, other, mkv)))
    }
    @Test fun anotherSeasonOrDifferentCaseTitleDoesNotHideOriginal() {
        val files = listOf(file("Season 1/Episode.avi"), file("Season 2/Episode.mp4"), file("Season 1/episode.mp4"))
        assertEquals(files, preferMp4Companions(files))
    }
    @Test fun emptyCopyAndFoldersDoNotReplaceOriginal() {
        val files = listOf(file("Episode.avi"), file("Episode.mp4", 0), NetworkFile("Other.mp4", "Other.mp4", true), file("Other.avi"))
        assertEquals(files, preferMp4Companions(files))
    }
    @Test fun extensionsAreCaseInsensitiveAndEmptyLibraryIsValid() {
        val mp4 = file("Episode.MP4")
        assertEquals(listOf(mp4), preferMp4Companions(listOf(file("Episode.AVI"), mp4)))
        assertEquals(emptyList<NetworkFile>(), preferMp4Companions(emptyList()))
    }
}
