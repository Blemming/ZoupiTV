package io.zoupitv.app.data

import android.content.Context
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** One bounded connection per operation; SMBJ negotiates SMB2/3, never SMB1. */
class SmbConnection(val catalog: SmbCatalog) : Closeable {
    private val client = SMBClient(SmbConfig.builder()
        .withTimeout(15, TimeUnit.SECONDS).withSoTimeout(15, TimeUnit.SECONDS).build())
    private val connection = try { client.connect(catalog.host, catalog.port) } catch (e: Exception) { client.close(); throw e }
    val session = try {
        connection.authenticate(if (catalog.guest) AuthenticationContext.anonymous()
            else AuthenticationContext(catalog.username, catalog.password.toCharArray(), catalog.domain))
    } catch (e: Exception) { connection.close(); client.close(); throw e }
    private var diskShare: DiskShare? = null
    val share: DiskShare get() = diskShare ?: (session.connectShare(catalog.share) as DiskShare).also { diskShare = it }

    fun open(relative: String): com.hierynomus.smbj.share.File = share.openFile(
        SmbPaths.join(catalog.root, relative).replace('/', '\\'),
        setOf(AccessMask.GENERIC_READ), setOf(FileAttributes.FILE_ATTRIBUTE_NORMAL),
        SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN,
        setOf(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE, SMB2CreateOptions.FILE_OPEN_REPARSE_POINT)
    )
    override fun close() {
        runCatching { diskShare?.close() }; runCatching { session.close() }
        runCatching { connection.close() }; runCatching { client.close() }
    }
}

data class NetworkFile(val name: String, val path: String, val directory: Boolean,
    val size: Long = 0, val modified: Long = 0, val duration: Long = 0, val thumbnail: String? = null,
    /** Share-relative sidecar image for a video; see [NetworkArtwork.episodeArt]. */
    val artwork: String? = null, val artworkModified: Long = 0)

class SmbLibrary(private val context: Context) {
    private val cache by lazy { File(context.filesDir, "network_library").apply { mkdirs() } }
    private fun key(c: SmbCatalog, path: String) = LocalLibrary.idFor("${c.id}|${c.host}|${c.port}|${c.share}|${c.root}|$path")
    private fun snapshot(c: SmbCatalog, path: String) = File(cache, key(c, path) + ".json")

    fun isFresh(c: SmbCatalog, path: String): Boolean {
        val file = snapshot(c, path)
        return file.exists() && System.currentTimeMillis() - file.lastModified() in 0 until 15 * 60 * 1000L
    }

    /**
     * Only reads local state: folder art already fetched, then thumbnails in
     * previously visited folders. Never crawls the share for cover art.
     */
    fun cover(c: SmbCatalog, path: String): String? {
        val pending = java.util.ArrayDeque<String>().apply { add(path) }
        val visited = mutableSetOf<String>()
        while (pending.isNotEmpty() && visited.size < 32) {
            val next = pending.removeFirst()
            if (!visited.add(next)) continue
            folderArt(c, next)?.let { return it }
            val entries = cached(c, next)
            entries.firstNotNullOfOrNull { it.thumbnail }?.let { return it }
            entries.filter { it.directory }.forEach { pending.add(it.path) }
        }
        return null
    }

    fun cached(c: SmbCatalog, path: String): List<NetworkFile> = runCatching {
        val file = snapshot(c, path)
        val legacy = File(context.cacheDir, "network_library/${key(c, path)}.json")
        val a = JSONArray((if (file.exists()) file else legacy).readText())
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
            NetworkFile(o.getString("name"), o.getString("path"), o.getBoolean("directory"),
                o.optLong("size"), o.optLong("modified"), o.optLong("duration"),
                o.optString("thumbnail").takeIf {
                    it.endsWith(NetworkThumbnailPolicy.SUFFIX) || it.endsWith(NetworkArtwork.SUFFIX)
                }?.let { uri ->
                    runCatching {
                    val old = File(java.net.URI(uri))
                    val local = File(cache, old.name)
                    if (!old.exists() && !local.exists()) null else {
                        if (old != local && !local.exists()) old.copyTo(local)
                        local.toURI().toString()
                    }
                    }.getOrNull()
                }, o.optString("artwork").ifEmpty { null }, o.optLong("artworkModified"))
        } }
    }.getOrDefault(emptyList()).let(::preferMp4Companions)

    fun list(c: SmbCatalog, path: String): List<NetworkFile> {
        val old = cached(c, path).associateBy { it.path }
        val result = SmbConnection(c).use { smb ->
            smb.share.openDirectory(SmbPaths.join(c.root, path).replace('/', '\\'),
                setOf(AccessMask.GENERIC_READ), setOf(FileAttributes.FILE_ATTRIBUTE_DIRECTORY),
                SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN,
                setOf(SMB2CreateOptions.FILE_DIRECTORY_FILE, SMB2CreateOptions.FILE_OPEN_REPARSE_POINT)).use { directory ->
            val entries = directory.asSequence().take(10001).toList()
            if (entries.size > 10000) throw IOException("This folder has too many entries. Select a smaller folder.")
            val all = entries.asSequence()
                .filter { it.fileName != "." && it.fileName != ".." }
                .filter { it.fileAttributes and FileAttributes.FILE_ATTRIBUTE_REPARSE_POINT.value == 0L }
                .map { f ->
                    val dir = f.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value != 0L
                    val p = SmbPaths.join(path, f.fileName)
                    val previous = old[p]?.takeIf { it.size == f.endOfFile && it.modified == f.lastWriteTime.toEpochMillis() }
                    NetworkFile(f.fileName, p, dir, f.endOfFile, f.lastWriteTime.toEpochMillis(),
                        previous?.duration ?: 0, previous?.thumbnail, previous?.artwork, previous?.artworkModified ?: 0)
                }.toList()
            val images = all.filter { !it.directory && NetworkArtwork.isImage(it.name) }.associateBy { it.name }
            applyFolderArt(c, path, NetworkArtwork.folderArt(images.keys)?.let(images::get),
                readArt(c, path)?.optLong("dirModified") ?: 0, smb)
            all.filter { it.directory || isVideo(it.name) }.map { f ->
                if (f.directory) return@map f
                val art = NetworkArtwork.episodeArt(f.name, images.keys)?.let(images::get)
                // A new, changed or removed sidecar invalidates whichever thumbnail was cached.
                val same = f.artwork == art?.path && f.artworkModified == (art?.modified ?: 0)
                f.copy(artwork = art?.path, artworkModified = art?.modified ?: 0, thumbnail = f.thumbnail.takeIf { same })
            }
            }
        }
        if (result.size > 10000) throw IOException("This folder has too many entries. Select a smaller folder.")
        val sorted = preferMp4Companions(result).sortedWith { a, b ->
            if (a.directory != b.directory) if (a.directory) -1 else 1
            else SmbPaths.naturalOrder.compare(a.name, b.name)
        }
        save(c, path, sorted)
        return sorted
    }

    fun metadata(c: SmbCatalog, f: NetworkFile): NetworkFile {
        if (f.directory || (f.duration > 0 && f.thumbnail != null)) return f
        return SmbConnection(c).use { metadata(c, f, it) }
    }

    fun metadata(c: SmbCatalog, f: NetworkFile, smb: SmbConnection): NetworkFile {
        if (f.directory || (f.duration > 0 && f.thumbnail != null)) return f
        val sidecar = if (f.thumbnail != null) null else f.artwork?.let { rel ->
            val dest = File(cache, key(c, "art|$rel|${f.artworkModified}") + NetworkArtwork.SUFFIX)
            dest.takeIf { it.exists() || runCatching { fetchImage(smb, rel, dest) }.getOrDefault(false) }?.toURI()?.toString()
        }
        val known = if (sidecar != null) f.copy(thumbnail = sidecar) else f
        if (known.duration > 0 && known.thumbnail != null) return known
        return smb.open(f.path).use { file ->
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(object : MediaDataSource() {
                    private val block = ByteArray(256 * 1024)
                    private var start = -1L
                    private var count = 0
                    override fun getSize() = f.size
                    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
                        if (size == 0) return 0
                        if (position >= f.size) return -1
                        if (position < start || position >= start + count) {
                            start = position
                            count = file.read(block, position, 0, minOf(block.size.toLong(), f.size - position).toInt())
                            if (count <= 0) return -1
                        }
                        val index = (position - start).toInt()
                        val length = minOf(size, count - index)
                        block.copyInto(buffer, offset, index, index + length)
                        return length
                    }
                    override fun close() = Unit
                })
                val duration = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0) / 1000
                val thumbnail = File(cache, key(c, "${f.path}|${f.size}|${f.modified}") + NetworkThumbnailPolicy.SUFFIX)
                // Skip recurring intros; retry only when a candidate is unusable.
                var frame: android.graphics.Bitmap? = null
                if (known.thumbnail == null) for (time in NetworkThumbnailPolicy.timesUs(duration)) {
                    val candidate = runCatching {
                        if (android.os.Build.VERSION.SDK_INT >= 27)
                            retriever.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 180)
                        else null
                    }.getOrNull() ?: continue
                    val pixels = IntArray(32 * 18) { index ->
                        candidate.getPixel((index % 32) * candidate.width / 32,
                            (index / 32) * candidate.height / 18)
                    }
                    if (NetworkThumbnailPolicy.isNearBlack(pixels)) candidate.recycle()
                    else { frame = candidate; break }
                }
                frame?.let { bitmap ->
                    try { thumbnail.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, it) } }
                    finally { bitmap.recycle() }
                }
                f.copy(duration = duration.takeIf { it > 0 } ?: f.duration,
                    thumbnail = known.thumbnail ?: thumbnail.takeIf { it.exists() }?.toURI()?.toString())
            } finally { retriever.release() }
        }
    }

    fun save(c: SmbCatalog, path: String, files: List<NetworkFile>) {
        val a = JSONArray()
        files.forEach { f -> a.put(JSONObject().put("name", f.name).put("path", f.path)
            .put("directory", f.directory).put("size", f.size).put("modified", f.modified)
            .put("duration", f.duration).put("thumbnail", f.thumbnail.orEmpty())
            .put("artwork", f.artwork.orEmpty()).put("artworkModified", f.artworkModified)) }
        val atomic = android.util.AtomicFile(snapshot(c, path))
        synchronized(CACHE_LOCK) {
            val stream = atomic.startWrite()
            try { stream.write(a.toString().toByteArray()); atomic.finishWrite(stream) }
            catch (e: Exception) { atomic.failWrite(stream); throw e }
        }
    }

    // Folder art lives in its own record rather than the listing snapshot: a
    // folder's poster is found from inside it, but drawn on its parent's page.
    private fun artRecord(c: SmbCatalog, path: String) = File(cache, key(c, "art|$path") + ".art.json")
    private fun readArt(c: SmbCatalog, path: String): JSONObject? =
        runCatching { JSONObject(artRecord(c, path).readText()) }.getOrNull()

    /** The fetched poster/folder/cover image for [path], if it has one. */
    fun folderArt(c: SmbCatalog, path: String): String? = readArt(c, path)?.optString("uri")
        ?.takeIf { it.endsWith(NetworkArtwork.SUFFIX) && runCatching { File(java.net.URI(it)).exists() }.getOrDefault(false) }

    /**
     * True when [dir]'s art has never been looked for, or the folder changed
     * since. A directory's write time moves when entries are added, removed or
     * renamed in it, so an unchanged folder costs no network round trip.
     */
    fun artStale(c: SmbCatalog, dir: NetworkFile) = readArt(c, dir.path)?.optLong("dirModified") != dir.modified

    /** Looks inside a subfolder for its art without listing it as a page. Returns true when its cover changed. */
    fun probeFolderArt(c: SmbCatalog, dir: NetworkFile, smb: SmbConnection): Boolean {
        val images = smb.share.openDirectory(SmbPaths.join(c.root, dir.path).replace('/', '\\'),
            setOf(AccessMask.GENERIC_READ), setOf(FileAttributes.FILE_ATTRIBUTE_DIRECTORY),
            SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN,
            setOf(SMB2CreateOptions.FILE_DIRECTORY_FILE, SMB2CreateOptions.FILE_OPEN_REPARSE_POINT)).use { directory ->
            directory.asSequence().take(10001)
                .filter { it.fileAttributes and (FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value or FileAttributes.FILE_ATTRIBUTE_REPARSE_POINT.value) == 0L }
                .filter { NetworkArtwork.isImage(it.fileName) }
                .associate { it.fileName to NetworkFile(it.fileName, SmbPaths.join(dir.path, it.fileName), false,
                    it.endOfFile, it.lastWriteTime.toEpochMillis()) }
        }
        return applyFolderArt(c, dir.path, NetworkArtwork.folderArt(images.keys)?.let(images::get), dir.modified, smb)
    }

    private fun applyFolderArt(c: SmbCatalog, path: String, image: NetworkFile?, dirModified: Long, smb: SmbConnection): Boolean {
        val record = readArt(c, path)
        val oldUri = folderArt(c, path)
        val unchanged = record != null && record.optString("source") == image?.path.orEmpty() &&
            record.optLong("size") == (image?.size ?: 0) && record.optLong("modified") == (image?.modified ?: 0) &&
            (image == null || oldUri != null)
        if (unchanged && record?.optLong("dirModified") == dirModified) return false
        var uri = oldUri
        if (!unchanged) {
            uri = image?.let {
                val dest = File(cache, key(c, "art|${it.path}|${it.modified}") + NetworkArtwork.SUFFIX)
                if (fetchImage(smb, it.path, dest)) dest.toURI().toString() else null
            }
            if (oldUri != null && oldUri != uri) runCatching { File(java.net.URI(oldUri)).delete() }
        }
        val json = JSONObject().put("source", image?.path.orEmpty()).put("size", image?.size ?: 0)
            .put("modified", image?.modified ?: 0).put("dirModified", dirModified).put("uri", uri.orEmpty())
        val atomic = android.util.AtomicFile(artRecord(c, path))
        synchronized(CACHE_LOCK) {
            val stream = atomic.startWrite()
            try { stream.write(json.toString().toByteArray()); atomic.finishWrite(stream) }
            catch (e: Exception) { atomic.failWrite(stream); throw e }
        }
        return uri != oldUri
    }

    /** Downsamples [relative] into a JPEG at [dest]; false for oversized or undecodable files. */
    private fun fetchImage(smb: SmbConnection, relative: String, dest: File): Boolean {
        val bytes = smb.open(relative).use { file ->
            val size = file.fileInformation.standardInformation.endOfFile
            if (size <= 0 || size > NetworkArtwork.MAX_BYTES) return false
            val buffer = ByteArray(size.toInt())
            var read = 0
            while (read < buffer.size) {
                val n = file.read(buffer, read.toLong(), read, buffer.size - read)
                if (n <= 0) break
                read += n
            }
            buffer.copyOf(read)
        }
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
            android.graphics.BitmapFactory.Options().apply {
                inSampleSize = NetworkArtwork.sampleSize(bounds.outWidth, bounds.outHeight)
            }) ?: return false
        val partial = File(dest.path + ".part")
        try { partial.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) } }
        finally { bitmap.recycle() }
        return partial.renameTo(dest)
    }

    companion object {
        private val CACHE_LOCK = Any()
        fun shares(c: SmbCatalog): List<String> = SmbConnection(c).use { smb ->
            val transport = com.rapid7.client.dcerpc.transport.SMBTransportFactories.SRVSVC.getTransport(smb.session)
            com.rapid7.client.dcerpc.mssrvs.ServerService(transport).shares0
                .map { it.netName }.filterNot { it.endsWith("$") }.sortedWith(SmbPaths.naturalOrder)
        }
        fun isVideo(name: String) = name.substringAfterLast('.', "").lowercase() in
            setOf("mp4", "mkv", "m4v", "avi", "webm", "mov", "ts", "m2ts", "mpeg", "mpg", "3gp")
        fun message(e: Throwable): String {
            val text = e.message.orEmpty()
            return when {
                text.contains("too many entries", true) -> "This folder is too large. Select a smaller folder."
                text.contains("LOGON", true) || text.contains("ACCESS_DENIED", true) -> "Sign-in failed or access denied. Check the share account and permissions."
                text.contains("BAD_NETWORK_NAME", true) -> "Share not found. Check the share name."
                text.contains("OBJECT_NAME_NOT_FOUND", true) || text.contains("OBJECT_PATH_NOT_FOUND", true) -> "This folder or video is no longer available."
                else -> "Cannot reach this SMB share. Check the address, Wi-Fi and SMB2/3 sharing settings."
            }
        }
    }
}
