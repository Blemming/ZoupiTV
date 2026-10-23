package io.pickwick.app.data

/** Keep the original AVI on disk, but browse its same-named MP4 compatibility copy. */
internal fun preferMp4Companions(files: List<NetworkFile>): List<NetworkFile> {
    val mp4Stems = files.filter { !it.directory && it.size > 0 && it.name.endsWith(".mp4", true) }
        .map { it.path.substringBeforeLast('.') }.toSet()
    return files.filterNot {
        !it.directory && it.name.endsWith(".avi", true) && it.path.substringBeforeLast('.') in mp4Stems
    }
}
