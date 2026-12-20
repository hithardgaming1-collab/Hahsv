package com.example.nova.shield

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest

enum class VtState { OFF, KNOWN, NEVER_SEEN, UPLOADED, ERROR }

/** Everything Dragon Shield learned about one file. */
class ScanResult(
    val file: File,
    val displayName: String,
    val sourceUrl: String?,
    val sizeBytes: Long,
    val sha256: String,
    val facts: ApkFacts?,
    val findings: List<Finding>,
    val vt: VtReport?,
    val vtState: VtState,
    val vtMessage: String,
    val urlReport: VtReport?,
    /** What the extra scanners (MetaDefender, abuse.ch, Google Safe Browsing) said, if any are switched on. */
    val opinions: List<ScannerOpinion> = emptyList()
) {
    val verdict: Verdict = Verdicts.decide(vt, findings, urlReport, opinions)

    /** Only real, readable apps that are not flagged as dangerous can be installed from Shield. */
    val installable: Boolean get() = facts != null && verdict.level != Level.DANGEROUS
}

/**
 * Download -> fingerprint -> offline checks -> VirusTotal -> extra scanners. The file is only ever stored in the app's
 * private cache and is never run. Call from a background thread.
 */
class ShieldEngine(private val ctx: Context) {

    @Volatile
    var cancelled = false

    private val prefs = ShieldPrefs(ctx)

    fun dir(): File = File(ctx.cacheDir, "shield").apply { mkdirs() }

    /** Removes staged files older than a day. */
    fun cleanOld() {
        val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        dir().listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    }

    class Downloaded(val file: File, val name: String, val sha256: String, val size: Long)

    private fun mb(bytes: Long) = String.format("%.1f MB", bytes / 1048576.0)

    private fun looksLikeZip(f: File): Boolean = try {
        f.inputStream().use { input ->
            val head = ByteArray(4)
            input.read(head) == 4 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte() &&
                head[2] == 0x03.toByte() && head[3] == 0x04.toByte()
        }
    } catch (e: Exception) {
        false
    }

    /** Follows up to 6 https redirects and saves the file. */
    fun download(url0: String, progress: (String, Int) -> Unit): Downloaded {
        var url = url0
        var hops = 0
        while (true) {
            if (!UrlTools.isHttps(url)) {
                throw IOException("Only secure (https) links can be scanned. This one is not secure.")
            }
            val c = URL(url).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 11; Mobile) DragonShield/1.0")
            c.setRequestProperty("Accept", "*/*")
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val location = c.getHeaderField("Location") ?: throw IOException("The link redirects nowhere.")
                    if (++hops > 6) throw IOException("The link redirects too many times.")
                    url = URL(URL(url), location).toString()
                    continue
                }
                if (code != 200) throw IOException("The website answered with error $code.")
                val total = c.contentLengthLong
                if (total > MAX_BYTES) throw IOException("That file is over 300 MB, which is too big to scan here.")

                val name = UrlTools.fileName(url, c.getHeaderField("Content-Disposition"))
                val out = File(dir(), "dl_" + System.nanoTime() + ".apk")
                val md = MessageDigest.getInstance("SHA-256")
                var done = 0L
                var lastUi = 0L
                try {
                    c.inputStream.use { input ->
                        out.outputStream().use { o ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                if (cancelled) throw IOException("Cancelled")
                                val n = input.read(buf)
                                if (n < 0) break
                                o.write(buf, 0, n)
                                md.update(buf, 0, n)
                                done += n
                                if (done > MAX_BYTES) throw IOException("That file is over 300 MB, which is too big to scan here.")
                                val now = SystemClock.uptimeMillis()
                                if (now - lastUi > 150) {
                                    lastUi = now
                                    progress(
                                        "Downloading… ${mb(done)}" + if (total > 0) " of ${mb(total)}" else "",
                                        if (total > 0) (done * 100 / total).toInt() else -1
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    out.delete()
                    throw e
                }
                if (!looksLikeZip(out)) {
                    out.delete()
                    throw IOException(
                        "That link gave a web page or another kind of file, not an app. " +
                            "Open the page, find the real download button, and copy that link instead."
                    )
                }
                return Downloaded(out, name, Hashing.hex(md.digest()), done)
            } finally {
                c.disconnect()
            }
        }
    }

    fun scanLink(url: String, progress: (String, Int) -> Unit): ScanResult {
        val d = download(url, progress)
        return scanFile(d.file, d.name, url, d.sha256, progress)
    }

    private fun friendly(e: Exception): String = when (e) {
        is VirusTotal.VtException -> e.message ?: "VirusTotal returned an error."
        is UnknownHostException, is SocketTimeoutException, is ConnectException ->
            "Couldn't reach VirusTotal. Check your internet connection."
        is IOException -> e.message ?: "Network problem while talking to VirusTotal."
        else -> "VirusTotal sent an answer Dragon Shield couldn't read."
    }

    /** The offline checks plus a VirusTotal lookup by fingerprint. Uploads only if the user allowed it. */
    fun scanFile(
        file: File,
        name: String,
        sourceUrl: String?,
        knownHash: String?,
        progress: (String, Int) -> Unit
    ): ScanResult {
        progress("Reading the app…", -1)
        val sha = knownHash ?: Hashing.sha256(file)
        val facts = ApkInspector.inspect(ctx, file)
        val findings = if (facts != null) LocalRules.evaluate(facts)
        else listOf(Finding(0, "Not an installable app", "Android could not read this file as an APK."))

        var vt: VtReport? = null
        var urlReport: VtReport? = null
        var state = VtState.OFF
        var message = "Add a free VirusTotal key below to check this against about 70 antivirus engines."

        val key = prefs.apiKey
        if (key.isNotBlank()) {
            val api = VirusTotal(key)
            try {
                progress("Asking VirusTotal about this file…", -1)
                vt = api.lookupFile(sha)
                if (sourceUrl != null) {
                    progress("Checking the website…", -1)
                    urlReport = try {
                        api.lookupUrl(sourceUrl)
                    } catch (e: Exception) {
                        null
                    }
                }
                if (vt != null) {
                    state = VtState.KNOWN
                    message = ""
                } else {
                    state = VtState.NEVER_SEEN
                    message = "VirusTotal has never seen this exact file."
                }
            } catch (e: Exception) {
                state = VtState.ERROR
                message = friendly(e)
            }
        }

        val opinions = runExtraScanners(sha, sourceUrl, progress)

        val result = ScanResult(file, name, sourceUrl, file.length(), sha, facts, findings, vt, state, message, urlReport, opinions)
        return if (state == VtState.NEVER_SEEN && prefs.alwaysUpload) uploadAndScan(result, progress) else result
    }

    /** Asks every extra scanner that is switched on and has a key. Only fingerprints and the link are sent. */
    private fun runExtraScanners(sha256: String, sourceUrl: String?, progress: (String, Int) -> Unit): List<ScannerOpinion> {
        val out = ArrayList<ScannerOpinion>()
        for (scanner in Scanners.active(prefs)) {
            if (cancelled) throw IOException("Cancelled")
            progress("Asking ${scanner.title}…", -1)
            out += scanner.check(sha256, sourceUrl)
        }
        return out
    }

    /** Sends the file to VirusTotal and waits for the engines. Only call after the user agreed. */
    fun uploadAndScan(prev: ScanResult, progress: (String, Int) -> Unit): ScanResult {
        val key = prefs.apiKey
        if (key.isBlank()) return prev
        val api = VirusTotal(key)

        fun rebuild(vt: VtReport?, state: VtState, message: String) = ScanResult(
            prev.file, prev.displayName, prev.sourceUrl, prev.sizeBytes, prev.sha256,
            prev.facts, prev.findings, vt, state, message, prev.urlReport, prev.opinions
        )

        return try {
            progress("Uploading to VirusTotal…", -1)
            val id = api.upload(prev.file) { cancelled }
            val report = api.waitForAnalysis(id, prev.sha256, { cancelled }) { n ->
                progress("Antivirus engines are scanning… ${n * 20} s", -1)
            }
            if (report != null) rebuild(report, VtState.UPLOADED, "")
            else rebuild(null, VtState.ERROR, "The scan is taking over 5 minutes. Open the VirusTotal page later to see the result.")
        } catch (e: Exception) {
            if (cancelled) throw e
            rebuild(null, VtState.ERROR, friendly(e))
        }
    }

    companion object {
        const val MAX_BYTES = 300L * 1024 * 1024
    }
}
