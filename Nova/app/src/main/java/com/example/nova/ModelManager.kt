package com.example.nova

import android.content.Context
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Downloads the offline speech model once (about 40 MB, Indian-English small model) and keeps it in
 * the app's private storage. After this download the assistant never needs the internet to listen.
 */
object ModelManager {
    private const val MODEL_NAME = "vosk-model-small-en-in-0.4"
    private const val MODEL_URL = "https://alphacephei.com/vosk/models/$MODEL_NAME.zip"

    /** True while [download] is running, so the tidy-up never touches the zip it is writing. */
    @Volatile
    var downloading = false
        private set

    fun dir(ctx: Context) = File(ctx.filesDir, "vosk-model")

    /** The zip the model is downloaded into before it is unpacked. [download] always deletes it afterwards. */
    fun tempZip(ctx: Context) = File(ctx.cacheDir, "model.zip")

    fun installed(ctx: Context) = File(dir(ctx), "am/final.mdl").exists()

    /** Blocking. Call from a background thread. [onProgress] gets 0..100. */
    fun download(ctx: Context, onProgress: (Int) -> Unit) {
        val target = dir(ctx)
        val zip = tempZip(ctx)
        downloading = true
        try {
            val conn = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            try {
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    zip.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        var done = 0L
                        var n: Int
                        while (input.read(buf).also { n = it } > 0) {
                            out.write(buf, 0, n)
                            done += n
                            if (total > 0) onProgress((done * 90 / total).toInt())
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
            target.deleteRecursively()
            target.mkdirs()
            unzip(zip, target)
            onProgress(100)
        } finally {
            // Never leave about 40 MB behind, even if the download or the unpacking failed half-way.
            zip.delete()
            downloading = false
        }
    }

    private fun unzip(zip: File, dest: File) {
        val root = dest.canonicalPath + File.separator
        ZipInputStream(zip.inputStream().buffered()).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                // drop the top-level folder name inside the zip
                val name = entry.name.substringAfter('/', "")
                if (name.isNotEmpty()) {
                    val out = File(dest, name)
                    if (!out.canonicalPath.startsWith(root)) throw IOException("Unsafe zip entry")
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zin.copyTo(it) }
                    }
                }
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
    }
}

/** Holds the loaded speech model for the whole process (it is big, so load it once). */
object AssistantCore {
    @Volatile
    private var cached: Model? = null

    @Synchronized
    fun model(ctx: Context): Model? {
        cached?.let { return it }
        if (!ModelManager.installed(ctx)) return null
        return try {
            LibVosk.setLogLevel(LogLevel.WARNINGS)
            Model(ModelManager.dir(ctx).absolutePath).also { cached = it }
        } catch (e: Exception) {
            null
        }
    }
}
