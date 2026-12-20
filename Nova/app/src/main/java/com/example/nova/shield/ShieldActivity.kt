package com.example.nova.shield

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.example.nova.Palette
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * Dragon Shield: scan an app from any website before you install it.
 * Paste or share a download link (or share/choose an APK file) and it checks the file with offline rules
 * and, if you add keys, with VirusTotal (about 70 antivirus engines) and optional extra scanners. Nothing is installed without your tap.
 */
class ShieldActivity : Activity() {

    companion object {
        const val EXTRA_CLIPBOARD = "com.example.nova.shield.CLIPBOARD"
        private const val REQ_PICK = 41
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    private lateinit var prefs: ShieldPrefs
    private lateinit var engine: ShieldEngine
    private lateinit var linkField: EditText
    private lateinit var statusBox: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var bar: ProgressBar
    private lateinit var resultBox: LinearLayout
    private lateinit var keyField: EditText
    private lateinit var keyStatus: TextView

    private var busy = false
    private var wantClipboard = false

    // ------------------------------------------------------------------ small UI helpers

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(color: Int, radiusDp: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun text(s: String, size: Float = 14f, color: Int = Palette.TEXT, bold: Boolean = false) =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun button(label: String, primary: Boolean = true, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(if (primary) Color.WHITE else Palette.TEXT)
        background = roundBg(if (primary) Palette.EMBER else Palette.CARD_LINE, 12)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) }
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundBg(Palette.CARD, 16, Palette.CARD_LINE)
        setPadding(dp(16), dp(14), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(14) }
    }

    private fun field(hintText: String, value: String = "", secret: Boolean = false) = EditText(this).apply {
        hint = hintText
        setHintTextColor(Palette.MUTED)
        setTextColor(Palette.TEXT)
        setText(value)
        setSingleLine()
        inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        background = roundBg(Palette.BG, 10, Palette.CARD_LINE)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun hideKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(linkField.windowToken, 0)
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            toast("No browser found.")
        }
    }

    // ------------------------------------------------------------------ screen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ShieldPrefs(this)
        engine = ShieldEngine(this)
        engine.cleanOld()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(40))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Palette.BG)
            addView(col)
        })

        col.addView(text("Dragon Shield", 30f, Palette.TEXT, true))
        col.addView(text("Scan an app from any website before you install it.", 14f, Palette.MUTED))

        val scan = card()
        linkField = field("Paste a download link (https://…)").apply {
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    startLinkScan()
                    true
                } else {
                    false
                }
            }
        }
        scan.addView(linkField)
        scan.addView(button("Scan this link") { startLinkScan() })
        scan.addView(button("Paste link from clipboard", false) { pasteClipboard(true) })
        scan.addView(button("Choose an APK file", false) { pickFile() })
        col.addView(scan)

        statusBox = card().apply { visibility = View.GONE }
        statusText = text("", 15f)
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = true
            progressTintList = ColorStateList.valueOf(Palette.EMBER)
            indeterminateTintList = ColorStateList.valueOf(Palette.EMBER)
        }
        statusBox.addView(statusText)
        statusBox.addView(bar)
        statusBox.addView(button("Cancel", false) {
            engine.cancelled = true
            statusText.text = "Cancelling…"
        })
        col.addView(statusBox)

        resultBox = card().apply { visibility = View.GONE }
        col.addView(resultBox)

        col.addView(buildSettingsCard())
        col.addView(text(
            "MORE SCANNERS (OPTIONAL)", 12f, Palette.EMBER, true
        ).apply { letterSpacing = 0.08f; setPadding(0, dp(22), 0, 0) })
        col.addView(text(
            "Each one needs its own free key. Dragon Shield asks every scanner that is switched on and has a key, " +
                "and the worst answer decides the verdict.",
            13f, Palette.MUTED
        ))
        Scanners.all.forEach { col.addView(buildScannerCard(it)) }
        col.addView(text(
            "Dragon Shield can't catch everything. A clean result means the engines found nothing, " +
                "not that an app is guaranteed safe. Prefer official stores when you can.",
            12f, Palette.MUTED
        ).apply { setPadding(0, dp(18), 0, 0) })

        if (savedInstanceState == null) handleIntent(intent)
    }

    private fun buildSettingsCard(): LinearLayout {
        val set = card()
        set.addView(text("VIRUSTOTAL", 12f, Palette.EMBER, true).apply { letterSpacing = 0.08f })
        set.addView(text(
            "Dragon Shield checks files against about 70 antivirus engines through VirusTotal. " +
                "A free key allows 4 checks a minute and 500 a day.",
            13f, Palette.MUTED
        ))
        keyField = field("Paste your API key", prefs.userKey, secret = true)
        keyStatus = text("", 13f, Palette.MUTED)
        set.addView(keyField)
        set.addView(button("Save key") {
            prefs.userKey = keyField.text.toString()
            refreshKeyStatus()
            toast("Saved")
        })
        set.addView(keyStatus)
        set.addView(button("Get a free key", false) { openUrl("https://www.virustotal.com/gui/my-apikey") })
        set.addView(Switch(this).apply {
            text = "Upload unknown files automatically"
            setTextColor(Palette.TEXT)
            isChecked = prefs.alwaysUpload
            setPadding(0, dp(12), 0, dp(4))
            setOnCheckedChangeListener { _, on -> prefs.alwaysUpload = on }
        })
        set.addView(text(
            "Off by default. Normally Shield sends only the file's fingerprint (a hash), and asks before " +
                "uploading a file VirusTotal hasn't seen. Uploaded files are shared with VirusTotal and its security partners.",
            12f, Palette.MUTED
        ))
        refreshKeyStatus()
        return set
    }

    private fun buildScannerCard(info: ScannerInfo): LinearLayout {
        val set = card()
        set.addView(text(info.title, 12f, Palette.EMBER, true).apply { letterSpacing = 0.08f })
        set.addView(text(info.blurb, 13f, Palette.MUTED))
        val keyBox = field(info.keyHint, prefs.key(info.id), secret = true)
        val status = text("", 13f, Palette.MUTED)
        fun refresh() {
            status.text = if (prefs.key(info.id).isNotBlank()) "✓ Key saved on this phone."
            else "No key yet, so this scanner is skipped."
        }
        set.addView(keyBox)
        set.addView(button("Save key") {
            prefs.setKey(info.id, keyBox.text.toString())
            refresh()
            toast("Saved")
        })
        set.addView(status)
        set.addView(button(info.keyButton, false) { openUrl(info.keyUrl) })
        set.addView(Switch(this).apply {
            text = "Use this scanner"
            setTextColor(Palette.TEXT)
            isChecked = prefs.enabled(info.id)
            setPadding(0, dp(12), 0, dp(4))
            setOnCheckedChangeListener { _, on -> prefs.setEnabled(info.id, on) }
        })
        refresh()
        return set
    }

    private fun refreshKeyStatus() {
        keyStatus.text = when {
            prefs.userKey.isNotBlank() -> "✓ Key saved on this phone."
            prefs.apiKey.isNotBlank() -> "✓ Using the key built into this app."
            else -> "No key yet. Without one, Shield only does the offline checks."
        }
    }

    // ------------------------------------------------------------------ getting a file in

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Android only lets an app read the clipboard while it is in front.
        if (hasFocus && wantClipboard) {
            wantClipboard = false
            pasteClipboard(true)
        }
    }

    @Suppress("DEPRECATION")
    private fun streamOf(i: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else i.getParcelableExtra(Intent.EXTRA_STREAM)

    private fun handleIntent(i: Intent?) {
        if (i == null) return
        if (i.getBooleanExtra(EXTRA_CLIPBOARD, false)) {
            i.removeExtra(EXTRA_CLIPBOARD)
            wantClipboard = true
            if (hasWindowFocus()) {
                wantClipboard = false
                pasteClipboard(true)
            }
            return
        }
        when (i.action) {
            Intent.ACTION_VIEW -> {
                val data = i.data ?: return
                if (data.scheme == "http" || data.scheme == "https") {
                    linkField.setText(data.toString())
                    startLinkScan()
                } else {
                    scanUri(data)
                }
            }
            Intent.ACTION_SEND -> {
                val stream = streamOf(i)
                if (stream != null) {
                    scanUri(stream)
                } else {
                    val url = i.getStringExtra(Intent.EXTRA_TEXT)?.let { UrlTools.extractUrl(it) }
                    if (url != null) {
                        linkField.setText(url)
                        startLinkScan()
                    } else {
                        toast("There was no link or file in what was shared.")
                    }
                }
            }
        }
    }

    private fun pasteClipboard(scanNow: Boolean) {
        val cm = getSystemService(ClipboardManager::class.java)
        val clip = cm?.primaryClip
        val raw = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(this)?.toString() else null
        val url = raw?.let { UrlTools.extractUrl(it) }
        if (url == null) {
            toast("There is no web link on the clipboard.")
            return
        }
        linkField.setText(url)
        if (scanNow) startLinkScan()
    }

    private fun pickFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf("application/vnd.android.package-archive", "application/octet-stream", "application/zip")
            )
        try {
            startActivityForResult(i, REQ_PICK)
        } catch (e: Exception) {
            toast("No file picker found on this phone.")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK && resultCode == RESULT_OK) data?.data?.let { scanUri(it) }
    }

    private fun displayName(uri: Uri): String {
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: "app.apk"
            }
        } catch (e: Exception) {
            // fall through
        }
        return uri.lastPathSegment ?: "app.apk"
    }

    private fun copyToCache(uri: Uri, dest: File, cancelled: () -> Boolean) {
        val input = contentResolver.openInputStream(uri) ?: throw IOException("Couldn't open that file.")
        try {
            input.use { src ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        if (cancelled()) throw IOException("Cancelled")
                        val n = src.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > ShieldEngine.MAX_BYTES) throw IOException("That file is over 300 MB, which is too big to scan here.")
                        out.write(buf, 0, n)
                    }
                }
            }
        } catch (e: Exception) {
            dest.delete()
            throw e
        }
    }

    // ------------------------------------------------------------------ running a scan

    private fun startLinkScan() {
        if (busy) return
        val typed = linkField.text.toString().trim()
        val url = UrlTools.extractUrl(typed) ?: typed
        when {
            !url.startsWith("http", ignoreCase = true) -> toast("Paste a full link that starts with https://")
            !UrlTools.isHttps(url) -> toast("Only secure (https) links can be scanned.")
            else -> {
                linkField.setText(url)
                runScan { e, progress -> e.scanLink(url, progress) }
            }
        }
    }

    private fun scanUri(uri: Uri) {
        runScan { e, progress ->
            progress("Copying the file…", -1)
            val dest = File(e.dir(), "in_" + System.nanoTime() + ".apk")
            copyToCache(uri, dest) { e.cancelled }
            e.scanFile(dest, displayName(uri), null, null, progress)
        }
    }

    private fun runScan(work: (ShieldEngine, (String, Int) -> Unit) -> ScanResult) {
        if (busy) return
        busy = true
        engine.cancelled = false
        hideKeyboard()
        resultBox.visibility = View.GONE
        statusBox.visibility = View.VISIBLE
        showProgress("Starting…", -1)
        Thread {
            try {
                val result = work(engine) { msg, pct -> runOnUiThread { showProgress(msg, pct) } }
                runOnUiThread { showResult(result) }
            } catch (e: Exception) {
                val msg = if (engine.cancelled) "Cancelled." else (e.message ?: "Something went wrong.")
                runOnUiThread { showError(msg) }
            } finally {
                runOnUiThread {
                    busy = false
                    statusBox.visibility = View.GONE
                }
            }
        }.start()
    }

    private fun showProgress(msg: String, pct: Int) {
        statusText.text = msg
        if (pct < 0) {
            bar.isIndeterminate = true
        } else {
            bar.isIndeterminate = false
            bar.progress = pct
        }
    }

    private fun showError(msg: String) {
        resultBox.removeAllViews()
        resultBox.addView(text("Couldn't finish the scan", 18f, Palette.TEXT, true))
        resultBox.addView(text(msg, 14f, Palette.WARN))
        resultBox.visibility = View.VISIBLE
    }

    // ------------------------------------------------------------------ result

    private fun levelColor(l: Level) = when (l) {
        Level.CLEAN -> Palette.OK
        Level.UNKNOWN -> Palette.INFO
        Level.CAUTION -> Palette.WARN
        Level.SUSPICIOUS -> Palette.EMBER
        Level.DANGEROUS -> Palette.BAD
    }

    private fun levelLabel(l: Level) = when (l) {
        Level.CLEAN -> "NO THREATS FOUND"
        Level.UNKNOWN -> "NOT FULLY CHECKED"
        Level.CAUTION -> "CAUTION"
        Level.SUSPICIOUS -> "SUSPICIOUS"
        Level.DANGEROUS -> "DANGEROUS"
    }

    private fun opinionColor(o: ScannerOpinion) = when (o.stance) {
        Stance.CLEAN -> Palette.OK
        Stance.NOT_LISTED -> Palette.MUTED
        Stance.SUSPICIOUS -> Palette.WARN
        Stance.MALICIOUS -> Palette.BAD
        Stance.ERROR -> Palette.WARN
    }

    private fun opinionLine(o: ScannerOpinion): String {
        val mark = when (o.stance) {
            Stance.CLEAN -> "✓"
            Stance.NOT_LISTED -> "–"
            Stance.SUSPICIOUS -> "⚠"
            Stance.MALICIOUS -> "✕"
            Stance.ERROR -> "!"
        }
        val about = if (o.subject == Subject.LINK) " (website)" else ""
        return "$mark  ${o.scanner}$about: ${o.summary}"
    }

    private fun size(bytes: Long): String =
        if (bytes >= 1048576) String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
        else String.format(Locale.US, "%d KB", bytes / 1024)

    private fun showResult(r: ScanResult) {
        resultBox.removeAllViews()
        val v = r.verdict
        val vt = r.vt

        resultBox.addView(TextView(this).apply {
            text = levelLabel(v.level)
            textSize = 12f
            setTextColor(Color.BLACK)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = roundBg(levelColor(v.level), 8)
            layoutParams = LinearLayout.LayoutParams(WRAP, WRAP)
        })
        resultBox.addView(text(v.headline, 20f, Palette.TEXT, true).apply { setPadding(0, dp(8), 0, dp(2)) })

        val f = r.facts
        val who = if (f != null) {
            f.label + "  ·  " + f.packageName + if (f.versionName.isNotBlank()) "  ·  v${f.versionName}" else ""
        } else {
            r.displayName
        }
        resultBox.addView(text(who, 13f, Palette.MUTED))
        v.reasons.forEach { resultBox.addView(text("•  $it", 14f, Palette.TEXT)) }

        if (vt != null && vt.detections.isNotEmpty()) {
            val flagged = vt.detections.take(6).joinToString("; ") { "${it.engine}: ${it.result}" }
            resultBox.addView(text("Flagged by $flagged", 12f, Palette.MUTED))
        }

        if (r.opinions.isNotEmpty()) {
            resultBox.addView(text("OTHER SCANNERS", 11f, Palette.EMBER, true).apply {
                letterSpacing = 0.08f
                setPadding(0, dp(12), 0, 0)
            })
            r.opinions.forEach { o -> resultBox.addView(text(opinionLine(o), 13f, opinionColor(o))) }
        }

        val source = r.sourceUrl?.let { UrlTools.host(it) }?.takeIf { it.isNotBlank() }
        var details = "Size ${size(r.sizeBytes)}  ·  SHA-256 ${Hashing.short(r.sha256)}"
        if (source != null) details += "  ·  from $source"
        if (f?.signerSha256 != null) details += "\nSigned with key ${Hashing.short(f.signerSha256)}"
        resultBox.addView(text(details, 12f, Palette.MUTED).apply { setPadding(0, dp(10), 0, 0) })

        if (r.vtState == VtState.OFF || r.vtState == VtState.ERROR) {
            resultBox.addView(text(r.vtMessage, 13f, Palette.WARN).apply { setPadding(0, dp(8), 0, 0) })
        }
        if (r.vtState == VtState.NEVER_SEEN) resultBox.addView(uploadOffer(r))

        if (vt != null && vt.link.isNotBlank()) {
            resultBox.addView(button("Open full VirusTotal report", false) { openUrl(vt.link) })
        }
        r.opinions
            .filter { it.link.isNotBlank() && (it.stance == Stance.MALICIOUS || it.stance == Stance.SUSPICIOUS) }
            .forEach { o -> resultBox.addView(button("Open the ${o.scanner} page", false) { openUrl(o.link) }) }
        if (r.installable) {
            resultBox.addView(button(if (v.level >= Level.SUSPICIOUS) "Install anyway…" else "Install") { confirmInstall(r) })
        } else if (v.level == Level.DANGEROUS) {
            resultBox.addView(text("Dragon Shield won't install this one.", 14f, Palette.BAD, true).apply { setPadding(0, dp(10), 0, 0) })
        }
        resultBox.addView(button("Delete the file", false) {
            r.file.delete()
            resultBox.visibility = View.GONE
            toast("Deleted.")
        })
        resultBox.visibility = View.VISIBLE
    }

    private fun uploadOffer(r: ScanResult): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundBg(Palette.BG, 12, Palette.WARN)
            setPadding(dp(12), dp(10), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) }
        }
        box.addView(text("VirusTotal has never seen this file", 15f, Palette.WARN, true))
        box.addView(text(
            "Upload it for a full scan by about 70 antivirus engines? Uploaded files are shared with " +
                "VirusTotal and its security partners, so don't upload anything private.",
            13f, Palette.TEXT
        ))
        box.addView(button("Upload and scan") { runScan { e, progress -> e.uploadAndScan(r, progress) } })
        box.addView(button("Not now", false) { box.visibility = View.GONE })
        return box
    }

    private fun confirmInstall(r: ScanResult) {
        val f = r.facts ?: return
        val level = r.verdict.level
        val note = when {
            level >= Level.SUSPICIOUS -> "Dragon Shield found real warning signs:\n\n" + r.verdict.reasons.joinToString("\n") { "• $it" } +
                "\n\nOnly continue if you are sure about where this file came from."
            level == Level.CAUTION -> "There are some warning signs:\n\n" + r.verdict.reasons.joinToString("\n") { "• $it" }
            level == Level.UNKNOWN -> "Antivirus engines have not checked this file, so only the offline checks were done."
            else -> "Android will ask you to confirm on the next screen."
        }
        AlertDialog.Builder(this)
            .setTitle("Install ${f.label}?")
            .setMessage(note)
            .setPositiveButton(if (level >= Level.SUSPICIOUS) "Install anyway" else "Install") { _, _ ->
                val problem = ApkInstaller.install(this, r.file)
                if (problem != null) toast(problem)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroy() {
        engine.cancelled = true
        super.onDestroy()
    }
}
