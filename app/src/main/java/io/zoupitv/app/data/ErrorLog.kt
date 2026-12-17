package io.zoupitv.app.data

import android.content.Context
import android.os.Build
import io.zoupitv.app.BuildConfig
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

/**
 * Persistent record of playback failures, for diagnosing "this video doesn't
 * work" after the fact. Logcat is too small and is cleared on reboot, and a
 * failed video in a playlist is skipped without anyone seeing it.
 *
 * One JSON object per line in the app's external files dir, so a release
 * build's log can be read without `run-as`:
 * `adb shell cat /sdcard/Android/data/io.zoupitv.app/files/playback-errors.jsonl`.
 * Device-local and never synced. Size-capped so it can't grow on the Hisense.
 */
object ErrorLog {
    const val FILE_NAME = "playback-errors.jsonl"
    private const val MAX_BYTES = 256 * 1024L
    private const val MAX_STACK_CHARS = 4000

    // A single thread: calls come from the main thread (onPlayerError), and
    // one writer keeps appends and trims from interleaving.
    private val writer = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ErrorLog").apply { isDaemon = true }
    }

    fun file(context: Context): File =
        File(context.applicationContext.getExternalFilesDir(null) ?: context.filesDir, FILE_NAME)

    /** Records a failure without blocking. [stage] names the step that failed (resolve, player, …). */
    fun record(
        context: Context,
        stage: String,
        url: String?,
        title: String? = null,
        error: Throwable? = null,
        detail: String? = null,
        client: String? = null,
    ) {
        android.util.Log.w("ZoupiTV", "playback failed [$stage] $url ${detail.orEmpty()}", error)
        val target = file(context)
        val line = entry(stage, url, title, error, detail, System.currentTimeMillis(), client = client).toString()
        writer.execute {
            runCatching { append(target, line, MAX_BYTES) }
                .onFailure { android.util.Log.w("ZoupiTV", "error log write failed", it) }
        }
    }

    internal fun entry(
        stage: String,
        url: String?,
        title: String?,
        error: Throwable?,
        detail: String?,
        nowMs: Long,
        client: String? = null,
        version: String = runCatching { BuildConfig.VERSION_NAME }.getOrDefault("?"),
        device: String = runCatching { "${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})" }.getOrDefault("?"),
    ): JSONObject = JSONObject().apply {
        put("time", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
            .apply { timeZone = TimeZone.getDefault() }.format(Date(nowMs)))
        put("stage", stage)
        put("url", url ?: "")
        title?.let { put("title", it) }
        detail?.let { put("detail", it) }
        // Which YouTube client produced the streams (or failed): tells a
        // NewPipe breakage apart from the IOS_PRODUCER fallback being blocked.
        client?.let { put("client", it) }
        error?.let {
            // The chain on its own line: a long outer trace would push the
            // "Caused by" (usually the real reason) past the stack cap.
            // Suppressed errors carry the first client's failure when a
            // fallback failed too.
            put("error", generateSequence(it) { t -> t.cause }.take(8)
                .joinToString(" <- ") { t ->
                    "${t.javaClass.name}: ${t.message}" + t.suppressed.joinToString("") { s ->
                        " [after ${s.javaClass.name}: ${s.message}]"
                    }
                })
            put("stack", it.stackTraceToString().take(MAX_STACK_CHARS))
        }
        put("version", version)
        put("device", device)
    }

    /** Appends [line]; past [maxBytes], keeps only the newest half so trims stay rare. */
    internal fun append(file: File, line: String, maxBytes: Long) {
        file.parentFile?.mkdirs()
        file.appendText(line + "\n")
        if (file.length() <= maxBytes) return
        val kept = ArrayDeque<String>()
        var size = 0L
        for (l in file.readLines().asReversed()) {
            size += l.toByteArray().size + 1
            if (size > maxBytes / 2) break
            kept.addFirst(l)
        }
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(kept.joinToString("") { it + "\n" })
        tmp.renameTo(file)
    }
}
