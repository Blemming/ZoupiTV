package io.zoupitv.app.data

/** Artwork a media folder can carry in the Kodi/Jellyfin layout; network videos are never frame-grabbed. */
internal object NetworkArtwork {
    const val SUFFIX = "-art-v1.jpg"
    // Frames grabbed by builds before frame grabbing was removed; still shown, never made.
    const val LEGACY_FRAME_SUFFIX = "-scene-v2.jpg"
    // Bounds the single read buffer: the image is fetched whole before decoding.
    const val MAX_BYTES = 15L * 1024 * 1024
    // Tiles are ~150dp; this keeps a 1080p TV sharp without caching full posters.
    const val MAX_EDGE = 600
    private val EXTENSIONS = listOf("jpg", "jpeg", "png")
    private val FOLDER_NAMES = listOf("poster", "folder", "cover")

    fun isImage(name: String) = name.substringAfterLast('.', "").lowercase() in EXTENSIONS

    /** poster beats folder beats cover; within one name, jpg beats jpeg beats png. */
    fun folderArt(names: Collection<String>): String? {
        val byLower = names.associateBy { it.lowercase() }
        return FOLDER_NAMES.firstNotNullOfOrNull { n -> EXTENSIONS.firstNotNullOfOrNull { byLower["$n.$it"] } }
    }

    /** `Episode 01.jpg`, or Kodi's `Episode 01-thumb.jpg`, beside the video. */
    fun episodeArt(video: String, names: Collection<String>): String? {
        val stem = video.substringBeforeLast('.').lowercase()
        val byLower = names.associateBy { it.lowercase() }
        return listOf("", "-thumb").firstNotNullOfOrNull { s ->
            EXTENSIONS.firstNotNullOfOrNull { byLower["$stem$s.$it"] }
        }
    }

    /** Power-of-two downsample so the longer edge stays at or above [MAX_EDGE]. */
    fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_EDGE) sample *= 2
        return sample
    }
}
