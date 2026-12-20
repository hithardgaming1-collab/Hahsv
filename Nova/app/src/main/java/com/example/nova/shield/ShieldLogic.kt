package com.example.nova.shield

import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.util.Base64

/*
 * Pure logic for Dragon Shield. Nothing in this file touches Android, so it is covered by plain
 * unit tests (app/src/test). The Android-specific parts live in ApkInspector, ShieldEngine, etc.
 */

enum class Level { CLEAN, UNKNOWN, CAUTION, SUSPICIOUS, DANGEROUS }

/** One antivirus engine's opinion about a file. */
data class Detection(val engine: String, val result: String)

/** What VirusTotal says about a file or a web address. */
data class VtReport(
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val detections: List<Detection> = emptyList(),
    val link: String = ""
) {
    /** How many engines actually gave an answer. */
    val engines: Int get() = malicious + suspicious + harmless + undetected
}

/** What an extra scanner looked at: the downloaded file, or the web address it came from. */
enum class Subject { FILE, LINK }

/**
 * How an extra scanner answered. Services that only keep lists of known bad things (MalwareBazaar, URLhaus)
 * can say MALICIOUS or NOT_LISTED, but never CLEAN, because "not on the list" does not mean "safe".
 */
enum class Stance { CLEAN, NOT_LISTED, SUSPICIOUS, MALICIOUS, ERROR }

/** One extra scanner's answer, in plain words. [engines] is how many antivirus engines answered (0 for list services). */
data class ScannerOpinion(
    val scanner: String,
    val subject: Subject,
    val stance: Stance,
    val summary: String,
    val engines: Int = 0,
    val flagged: Int = 0,
    val link: String = ""
)

/** Something the offline check found. [points] feed the risk score; a [blocker] is a hard stop. */
data class Finding(val points: Int, val title: String, val detail: String, val blocker: Boolean = false)

data class Verdict(val level: Level, val headline: String, val reasons: List<String>)

/** Facts read from an APK file before it is installed. */
data class ApkFacts(
    val packageName: String,
    val label: String,
    val versionName: String,
    val permissions: List<String>,
    val accessibilityService: Boolean,
    val deviceAdmin: Boolean,
    val notificationListener: Boolean,
    val debuggable: Boolean,
    val targetSdk: Int,
    val signerSha256: String?,
    val signerSubject: String?,
    /** Signer fingerprints of the same app if it is already installed; null if it is not. */
    val installedSignerSha256: List<String>?,
    val embeddedPayloads: List<String>,
    val dexCount: Int
)

/** Popular apps that fake apps like to copy. Used to spot "GBWhatsApp"-style imitations. */
object KnownApps {
    private class Brand(val keyword: String, val name: String, val officialPrefixes: List<String>)

    private val brands = listOf(
        Brand("whatsapp", "WhatsApp", listOf("com.whatsapp")),
        Brand("instagram", "Instagram", listOf("com.instagram")),
        Brand("facebook", "Facebook", listOf("com.facebook")),
        Brand("messenger", "Messenger", listOf("com.facebook")),
        Brand("telegram", "Telegram", listOf("org.telegram", "org.thunderdog.challegram")),
        Brand("snapchat", "Snapchat", listOf("com.snapchat")),
        Brand("youtube", "YouTube", listOf("com.google.android.youtube", "com.google.android.apps.youtube")),
        Brand("gmail", "Gmail", listOf("com.google.android.gm")),
        Brand("chrome", "Chrome", listOf("com.android.chrome", "com.chrome")),
        Brand("spotify", "Spotify", listOf("com.spotify")),
        Brand("netflix", "Netflix", listOf("com.netflix")),
        Brand("tiktok", "TikTok", listOf("com.zhiliaoapp", "com.ss.android.ugc")),
        Brand("phonepe", "PhonePe", listOf("com.phonepe")),
        Brand("paytm", "Paytm", listOf("net.one97.paytm", "com.paytm")),
        Brand("truecaller", "Truecaller", listOf("com.truecaller")),
        Brand("flipkart", "Flipkart", listOf("com.flipkart"))
    )

    /** Returns the brand being copied, or null if the name and package look consistent. */
    fun impersonates(label: String, packageName: String): String? {
        val l = label.lowercase()
        for (b in brands) {
            if (!l.contains(b.keyword)) continue
            val official = b.officialPrefixes.any { packageName == it || packageName.startsWith("$it.") }
            if (!official) return b.name
        }
        return null
    }
}

/** Offline rules: what is suspicious about the app itself, without asking anyone. */
object LocalRules {
    private fun has(f: ApkFacts, vararg names: String) =
        names.any { n -> f.permissions.any { it == "android.permission.$n" || it == n } }

    fun evaluate(f: ApkFacts): List<Finding> {
        val out = ArrayList<Finding>()

        val installed = f.installedSignerSha256
        if (installed != null && f.signerSha256 != null && f.signerSha256 !in installed) {
            out += Finding(
                100, "Fake update",
                "You already have ${f.label} installed, but this file is signed by a different developer. Real updates come from the same one.",
                blocker = true
            )
        }

        KnownApps.impersonates(f.label, f.packageName)?.let {
            out += Finding(45, "Copy of $it", "Its name says $it, but it is not the real $it app (${f.packageName}).")
        }

        val sms = has(f, "READ_SMS", "RECEIVE_SMS", "RECEIVE_MMS", "RECEIVE_WAP_PUSH")
        val sendSms = has(f, "SEND_SMS")
        val overlay = has(f, "SYSTEM_ALERT_WINDOW")
        if (sms) out += Finding(15, "Reads your text messages", "Can read texts, including bank and login codes.")
        if (sendSms) out += Finding(15, "Sends text messages", "Can send texts, which can cost money.")
        if (f.accessibilityService) out += Finding(20, "Can control your screen", "Declares an accessibility service, which can read and tap anything on screen.")
        if (f.accessibilityService && sms) out += Finding(25, "Texts plus screen control", "This combination is how banking trojans work.")
        if (f.accessibilityService && overlay) out += Finding(15, "Screen control plus overlays", "Can draw fake screens over real apps.")
        if (overlay) out += Finding(10, "Draws over other apps", "Can put windows on top of other apps.")
        if (f.deviceAdmin) out += Finding(25, "Device administrator", "Asks to be a device admin, which makes it hard to remove.")
        if (f.notificationListener) out += Finding(15, "Reads your notifications", "Can read every notification, including one-time codes.")
        if (has(f, "REQUEST_INSTALL_PACKAGES")) out += Finding(15, "Can install other apps", "Can try to install more apps on your phone.")
        if (has(f, "REQUEST_DELETE_PACKAGES")) out += Finding(10, "Can remove apps", "Can ask to uninstall other apps.")
        if (has(f, "READ_CALL_LOG", "WRITE_CALL_LOG", "PROCESS_OUTGOING_CALLS")) out += Finding(10, "Reads call history", "Can see who you call.")
        if (has(f, "MANAGE_EXTERNAL_STORAGE")) out += Finding(10, "Access to all files", "Can read and change files from every app's folders.")
        if (f.permissions.size > 40) out += Finding(10, "Asks for a lot", "Requests ${f.permissions.size} permissions.")

        if (f.embeddedPayloads.isNotEmpty()) {
            out += Finding(
                30, "Hides code inside itself",
                "Contains files like ${f.embeddedPayloads.first()}. Malware uses this to load code after install."
            )
        }
        if (f.debuggable) out += Finding(10, "Debug build", "Not a normal release build.")
        if (f.targetSdk in 1..25) out += Finding(10, "Built for an old Android", "Targets Android API ${f.targetSdk}, which skips newer privacy protections.")
        if (f.signerSubject?.contains("Android Debug", ignoreCase = true) == true) {
            out += Finding(10, "Signed with a test key", "Signed with Android's public debug key, not by a real developer.")
        }
        if (f.signerSha256 == null) out += Finding(20, "No readable signature", "Android may refuse to install it.")
        return out
    }
}

/** Turns the raw answers of the extra scanners into opinions. No network and no Android in here, so it is unit tested. */
object ScannerRules {
    /** A multi-engine service (like MetaDefender) answering about a file: [flagged] of [total] engines said it is bad. */
    fun engines(scanner: String, flagged: Int, total: Int, link: String = ""): ScannerOpinion = when {
        total <= 0 -> notListed(scanner, Subject.FILE, "$scanner has no antivirus results for this file.")
        flagged >= 5 -> ScannerOpinion(
            scanner, Subject.FILE, Stance.MALICIOUS,
            "$flagged of $total antivirus engines say it is malware.", total, flagged, link
        )
        flagged >= 1 -> ScannerOpinion(
            scanner, Subject.FILE, Stance.SUSPICIOUS,
            "$flagged of $total antivirus engines flagged it. A few flags can be false alarms, but don't ignore them.", total, flagged, link
        )
        else -> ScannerOpinion(scanner, Subject.FILE, Stance.CLEAN, "0 of $total antivirus engines found a threat.", total, 0, link)
    }

    /** A list of known malware (MalwareBazaar, URLhaus) that contains this exact file. */
    fun knownMalwareFile(scanner: String, family: String?, link: String = ""): ScannerOpinion {
        val named = family?.trim().orEmpty()
        val what = if (named.isEmpty() || named == "null") "" else " ($named)"
        return ScannerOpinion(
            scanner, Subject.FILE, Stance.MALICIOUS,
            "This exact file is a known malware sample$what.", link = link
        )
    }

    /** URLhaus knows this download link. [status] is the word URLhaus uses: online, offline or unknown. */
    fun knownMalwareLink(scanner: String, status: String, link: String = ""): ScannerOpinion =
        if (status.equals("online", ignoreCase = true)) {
            ScannerOpinion(scanner, Subject.LINK, Stance.MALICIOUS, "This link is listed as an active malware download.", link = link)
        } else {
            ScannerOpinion(
                scanner, Subject.LINK, Stance.SUSPICIOUS,
                "This link is listed as a malware download. It may be offline now.", link = link
            )
        }

    /** Google Safe Browsing flagged the website. [threatTypes] are the list names it matched. */
    fun webWarning(scanner: String, threatTypes: Collection<String>): ScannerOpinion {
        val words = threatTypes.map { safeBrowsingWords(it) }.distinct().joinToString(" and ")
        val what = if (words.isEmpty()) "dangerous content" else words
        return ScannerOpinion(scanner, Subject.LINK, Stance.MALICIOUS, "The website is flagged for $what.")
    }

    fun safeBrowsingWords(type: String): String = when (type) {
        "MALWARE" -> "malware"
        "SOCIAL_ENGINEERING" -> "phishing or scams"
        "UNWANTED_SOFTWARE" -> "unwanted software"
        "POTENTIALLY_HARMFUL_APPLICATION" -> "harmful apps"
        else -> "dangerous content"
    }

    fun clean(scanner: String, subject: Subject, summary: String) =
        ScannerOpinion(scanner, subject, Stance.CLEAN, summary)

    fun notListed(scanner: String, subject: Subject, summary: String) =
        ScannerOpinion(scanner, subject, Stance.NOT_LISTED, summary)

    fun failed(scanner: String, subject: Subject, summary: String) =
        ScannerOpinion(scanner, subject, Stance.ERROR, summary)
}

object Verdicts {
    private const val MAX_REASONS = 6

    /**
     * [others] are the extra scanners' opinions (none if the user only uses VirusTotal). The worst signal wins.
     * A signal about the file itself can make the verdict Dangerous; a signal about the website only goes as far as Suspicious.
     */
    fun decide(
        vt: VtReport?,
        local: List<Finding>,
        urlReport: VtReport?,
        others: List<ScannerOpinion> = emptyList()
    ): Verdict {
        val reasons = ArrayList<String>()
        var level = Level.CLEAN
        fun raise(l: Level) { if (l.ordinal > level.ordinal) level = l }

        // Another scanner that really looked at the file means "not checked at all" no longer applies.
        val checkedElsewhere = others.any {
            it.subject == Subject.FILE && it.stance != Stance.ERROR &&
                (it.engines > 0 || it.stance == Stance.MALICIOUS || it.stance == Stance.SUSPICIOUS)
        }

        if (vt == null || vt.engines == 0) {
            if (!checkedElsewhere) {
                raise(Level.UNKNOWN)
                reasons += "No antivirus engines have checked this file."
            }
        } else when {
            vt.malicious >= 5 -> {
                raise(Level.DANGEROUS)
                reasons += "${vt.malicious} of ${vt.engines} antivirus engines say it is malware."
            }
            vt.malicious >= 1 -> {
                raise(Level.SUSPICIOUS)
                reasons += "${vt.malicious} of ${vt.engines} antivirus engines flagged it. A few flags can be false alarms, but don't ignore them."
            }
            vt.suspicious >= 3 -> {
                raise(Level.CAUTION)
                reasons += "${vt.suspicious} of ${vt.engines} antivirus engines call it suspicious."
            }
            else -> reasons += "0 of ${vt.engines} antivirus engines found a threat."
        }

        if (urlReport != null) {
            when {
                urlReport.malicious >= 3 -> {
                    raise(Level.SUSPICIOUS)
                    reasons += "The website it came from is flagged by ${urlReport.malicious} engines."
                }
                urlReport.malicious >= 1 || urlReport.suspicious >= 2 -> {
                    raise(Level.CAUTION)
                    reasons += "The website it came from has some warnings on VirusTotal."
                }
            }
        }

        for (o in others) {
            val line = "${o.scanner}: ${o.summary}"
            when {
                o.stance == Stance.MALICIOUS && o.subject == Subject.FILE -> { raise(Level.DANGEROUS); reasons += line }
                o.stance == Stance.MALICIOUS -> { raise(Level.SUSPICIOUS); reasons += line }
                o.stance == Stance.SUSPICIOUS && o.subject == Subject.FILE -> { raise(Level.SUSPICIOUS); reasons += line }
                o.stance == Stance.SUSPICIOUS -> { raise(Level.CAUTION); reasons += line }
            }
        }

        val score = local.sumOf { it.points }
        when {
            local.any { it.blocker } -> raise(Level.DANGEROUS)
            score >= 70 -> raise(Level.SUSPICIOUS)
            score >= 35 -> raise(Level.CAUTION)
        }
        local.filter { it.points >= 10 || it.blocker }
            .sortedByDescending { it.points }
            .forEach { reasons += "${it.title}: ${it.detail}" }

        val headline = when (level) {
            Level.DANGEROUS -> "Dangerous. Don't install this."
            Level.SUSPICIOUS -> "Suspicious. Better not to install."
            Level.CAUTION -> "Some warning signs. Be careful."
            Level.UNKNOWN -> "Not fully checked."
            Level.CLEAN -> "No threats found."
        }
        return Verdict(level, headline, reasons.take(MAX_REASONS))
    }
}

object Hashing {
    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    fun sha256(bytes: ByteArray): String = hex(MessageDigest.getInstance("SHA-256").digest(bytes))

    fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return hex(md.digest())
    }

    /** "ab12cd34…89ef01" for showing a long fingerprint on a small screen. */
    fun short(hash: String): String = if (hash.length <= 16) hash else hash.take(8) + "…" + hash.takeLast(8)
}

object UrlTools {
    private val urlRe = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    /** Pulls the first web address out of shared or pasted text. */
    fun extractUrl(text: String): String? =
        urlRe.find(text)?.value?.trimEnd('.', ',', ';', ')', ']', '!', '?')

    fun isHttps(url: String) = url.startsWith("https://", ignoreCase = true)

    fun host(url: String): String = try {
        URL(url).host ?: ""
    } catch (e: Exception) {
        ""
    }

    /** VirusTotal identifies a web address by its URL-safe base64, without padding. */
    fun vtUrlId(url: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(url.toByteArray(Charsets.UTF_8))

    /** A safe file name for a download, from the server's header or the address. */
    fun fileName(url: String, contentDisposition: String?): String {
        var name: String? = null
        if (contentDisposition != null) {
            val m = Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(contentDisposition)
            name = m?.groupValues?.get(1)
        }
        if (name.isNullOrBlank()) {
            name = try {
                URL(url).path.substringAfterLast('/')
            } catch (e: Exception) {
                ""
            }
        }
        val cleaned = (name ?: "").replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).trim('.', '_')
        return if (cleaned.isBlank()) "download.apk" else cleaned
    }
}
