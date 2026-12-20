package com.example.nova.shield

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException

/*
 * The extra scanners that sit next to VirusTotal. Each one is a small client for a free service.
 * Only fingerprints (a hash) and web addresses are ever sent; the file itself is never uploaded here.
 * The rules that turn their answers into a verdict are in ShieldLogic.kt (ScannerRules, Verdicts).
 */

/** The service refused the key. The message is already written for the user. */
class KeyRejected(message: String) : IOException(message)

/** A tiny HTTPS helper shared by the extra scanners. */
internal object Http {
    class Reply(val code: Int, val body: String)

    private fun open(url: String, method: String, headers: Map<String, String>): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "DragonShield/1.0 (Nova)")
        c.setRequestProperty("Accept", "application/json")
        for ((name, value) in headers) c.setRequestProperty(name, value)
        return c
    }

    private fun finish(c: HttpURLConnection): Reply {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return Reply(code, body)
    }

    fun get(url: String, headers: Map<String, String> = emptyMap()): Reply {
        val c = open(url, "GET", headers)
        try {
            return finish(c)
        } finally {
            c.disconnect()
        }
    }

    fun post(url: String, headers: Map<String, String>, contentType: String, body: String): Reply {
        val c = open(url, "POST", headers)
        val bytes = body.toByteArray(Charsets.UTF_8)
        c.doOutput = true
        c.setRequestProperty("Content-Type", contentType)
        c.setFixedLengthStreamingMode(bytes.size)
        try {
            c.outputStream.use { it.write(bytes) }
            return finish(c)
        } finally {
            c.disconnect()
        }
    }

    /** Form fields, encoded the way web forms are. */
    fun form(vararg fields: Pair<String, String>): String =
        fields.joinToString("&") { URLEncoder.encode(it.first, "UTF-8") + "=" + URLEncoder.encode(it.second, "UTF-8") }
}

/**
 * One extra scanning service. [check] never throws: trouble comes back as an ERROR opinion,
 * so one broken service can't stop the others, or the scan.
 */
abstract class ExtraScanner(val title: String) {

    /** [sourceUrl] is the download link, or null when the file was shared or picked from the phone. */
    abstract fun check(sha256: String, sourceUrl: String?): List<ScannerOpinion>

    protected fun failed(label: String, subject: Subject, e: Exception): ScannerOpinion =
        ScannerRules.failed(label, subject, friendly(label, e))

    private fun friendly(label: String, e: Exception): String = when (e) {
        is UnknownHostException, is SocketTimeoutException, is ConnectException ->
            "Couldn't reach $label. Check your internet connection."
        is IOException -> e.message ?: "Network problem while talking to $label."
        else -> "$label sent an answer Dragon Shield couldn't read."
    }

    /** Turns the usual HTTP trouble into messages a person can act on. */
    protected fun checkStatus(label: String, code: Int, keyHelp: String) {
        when {
            code == 401 || code == 403 -> throw KeyRejected("$label rejected the key. $keyHelp")
            code == 429 -> throw IOException("$label says too many requests. Try again later.")
            code !in 200..299 -> throw IOException("$label returned error $code.")
        }
    }
}

/** MetaDefender Cloud (OPSWAT): a hash lookup that reports what about 30 antivirus engines said about the file. */
class MetaDefender(
    private val key: String,
    private val base: String = "https://api.metadefender.com/v4"
) : ExtraScanner("MetaDefender") {

    override fun check(sha256: String, sourceUrl: String?): List<ScannerOpinion> =
        listOf(try { lookup(sha256) } catch (e: Exception) { failed(title, Subject.FILE, e) })

    private fun lookup(sha256: String): ScannerOpinion {
        val r = Http.get("$base/hash/" + sha256.uppercase(), mapOf("apikey" to key))
        if (r.code == 404) return ScannerRules.notListed(title, Subject.FILE, "MetaDefender has never seen this exact file.")
        checkStatus(title, r.code, "Check that it was pasted correctly.")
        val results = JSONObject(r.body).optJSONObject("scan_results")
        val flagged = results?.optInt("total_detected_avs") ?: 0
        val total = results?.optInt("total_avs") ?: 0
        return ScannerRules.engines(title, flagged, total)
    }
}

/** abuse.ch: MalwareBazaar (known malware files) and URLhaus (known malware links and the files they served). One key covers both. */
class AbuseCh(
    private val key: String,
    private val bazaarUrl: String = "https://mb-api.abuse.ch/api/v1/",
    private val urlhausBase: String = "https://urlhaus-api.abuse.ch/v1"
) : ExtraScanner("abuse.ch") {
    private val headers = mapOf("Auth-Key" to key)

    override fun check(sha256: String, sourceUrl: String?): List<ScannerOpinion> {
        val out = ArrayList<ScannerOpinion>()
        try {
            out += bazaar(sha256)
        } catch (e: KeyRejected) {
            // The same key is used for everything below, so one message is enough.
            return listOf(failed(title, Subject.FILE, e))
        } catch (e: Exception) {
            out += failed(BAZAAR, Subject.FILE, e)
        }
        try {
            out += urlhausFile(sha256)
        } catch (e: Exception) {
            out += failed(URLHAUS, Subject.FILE, e)
        }
        if (sourceUrl != null) {
            try {
                out += urlhausLink(sourceUrl)
            } catch (e: Exception) {
                out += failed(URLHAUS, Subject.LINK, e)
            }
        }
        return out
    }

    /** abuse.ch reports its own errors inside the answer, so a bad key shows up here and not as an HTTP error. */
    private fun statusOf(json: JSONObject, label: String): String {
        val s = json.optString("query_status")
        if (s.contains("api_key") || s.contains("auth_key")) {
            throw KeyRejected("$label rejected the key. Check that it was pasted correctly.")
        }
        return s
    }

    private fun bazaar(sha256: String): ScannerOpinion {
        val r = Http.post(
            bazaarUrl, headers, FORM,
            Http.form("query" to "get_info", "hash" to sha256)
        )
        checkStatus(BAZAAR, r.code, "Check that it was pasted correctly.")
        val json = JSONObject(r.body)
        return when (val status = statusOf(json, BAZAAR)) {
            "ok" -> {
                val first = json.optJSONArray("data")?.optJSONObject(0)
                ScannerRules.knownMalwareFile(BAZAAR, first?.optString("signature"), "https://bazaar.abuse.ch/sample/$sha256/")
            }
            "hash_not_found" -> ScannerRules.notListed(
                BAZAAR, Subject.FILE, "Not in MalwareBazaar's collection of malware. That alone doesn't make it safe."
            )
            else -> throw IOException("$BAZAAR answered: $status.")
        }
    }

    private fun urlhausFile(sha256: String): ScannerOpinion {
        val r = Http.post("$urlhausBase/payload/", headers, FORM, Http.form("sha256_hash" to sha256))
        checkStatus(URLHAUS, r.code, "Check that it was pasted correctly.")
        val json = JSONObject(r.body)
        return when (val status = statusOf(json, URLHAUS)) {
            "ok" -> ScannerRules.knownMalwareFile(URLHAUS, json.optString("signature"))
            "no_results" -> ScannerRules.notListed(URLHAUS, Subject.FILE, "URLhaus has never seen this exact file on a malware website.")
            else -> throw IOException("$URLHAUS answered: $status.")
        }
    }

    private fun urlhausLink(url: String): ScannerOpinion {
        val r = Http.post("$urlhausBase/url/", headers, FORM, Http.form("url" to url))
        checkStatus(URLHAUS, r.code, "Check that it was pasted correctly.")
        val json = JSONObject(r.body)
        return when (val status = statusOf(json, URLHAUS)) {
            "ok" -> {
                val page = json.optString("urlhaus_reference")
                ScannerRules.knownMalwareLink(
                    URLHAUS, json.optString("url_status"), if (page.startsWith("https://")) page else ""
                )
            }
            "no_results" -> ScannerRules.notListed(URLHAUS, Subject.LINK, "This link is not in URLhaus's list of malware downloads.")
            else -> throw IOException("$URLHAUS answered: $status.")
        }
    }

    private companion object {
        const val FORM = "application/x-www-form-urlencoded"
        const val BAZAAR = "MalwareBazaar"
        const val URLHAUS = "URLhaus"
    }
}

/** Google Safe Browsing: is the website the link came from on Google's list of dangerous sites? Only the link is sent. */
class SafeBrowsing(
    private val key: String,
    private val base: String = "https://safebrowsing.googleapis.com/v4"
) : ExtraScanner("Google Safe Browsing") {

    override fun check(sha256: String, sourceUrl: String?): List<ScannerOpinion> {
        if (sourceUrl == null) return emptyList()
        return listOf(try { lookup(sourceUrl) } catch (e: Exception) { failed(title, Subject.LINK, e) })
    }

    private fun lookup(url: String): ScannerOpinion {
        val request = JSONObject()
            .put("client", JSONObject().put("clientId", "dragonshield").put("clientVersion", "1.0"))
            .put(
                "threatInfo",
                JSONObject()
                    .put(
                        "threatTypes",
                        JSONArray(listOf("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"))
                    )
                    .put("platformTypes", JSONArray(listOf("ANY_PLATFORM")))
                    .put("threatEntryTypes", JSONArray(listOf("URL")))
                    .put("threatEntries", JSONArray().put(JSONObject().put("url", url)))
            )
        val r = Http.post(
            "$base/threatMatches:find?key=" + URLEncoder.encode(key, "UTF-8"),
            emptyMap(), "application/json", request.toString()
        )
        // Google answers 400 for a malformed key and 403 when the Safe Browsing API isn't switched on for it.
        if (r.code == 400) throw KeyRejected("$title rejected the key. Check that it was pasted correctly.")
        checkStatus(title, r.code, "Check that the Safe Browsing API is switched on for it.")
        val matches = JSONObject(r.body).optJSONArray("matches")
        if (matches == null || matches.length() == 0) {
            return ScannerRules.clean(title, Subject.LINK, "The website is not on Google's list of dangerous sites.")
        }
        val types = ArrayList<String>()
        for (i in 0 until matches.length()) {
            matches.optJSONObject(i)?.optString("threatType")?.let { types += it }
        }
        return ScannerRules.webWarning(title, types)
    }
}

/** What the Shield screen needs to show one extra scanner: its words, where to get a key, and how to build it. */
class ScannerInfo(
    val id: String,
    val title: String,
    val blurb: String,
    val keyHint: String,
    val keyButton: String,
    val keyUrl: String,
    private val factory: (String) -> ExtraScanner
) {
    fun create(key: String): ExtraScanner = factory(key)
}

object Scanners {
    val all: List<ScannerInfo> = listOf(
        ScannerInfo(
            id = "metadefender",
            title = "METADEFENDER",
            blurb = "A second opinion from about 30 more antivirus engines (OPSWAT MetaDefender Cloud). " +
                "Sends only the file's fingerprint. Sign up for a free account, log in, and your key is under Account Information.",
            keyHint = "Paste your MetaDefender key",
            keyButton = "Get a free key",
            keyUrl = "https://metadefender.opswat.com/",
            factory = { MetaDefender(it) }
        ),
        ScannerInfo(
            id = "abusech",
            title = "ABUSE.CH (MALWAREBAZAAR + URLHAUS)",
            blurb = "Two lists of known malware: MalwareBazaar (files) and URLhaus (download links and the files they served). " +
                "One free key covers both. Sends only the file's fingerprint and the link. Sign up, then copy the key from your profile.",
            keyHint = "Paste your abuse.ch key",
            keyButton = "Get a free key",
            keyUrl = "https://auth.abuse.ch/",
            factory = { AbuseCh(it) }
        ),
        ScannerInfo(
            id = "safebrowsing",
            title = "GOOGLE SAFE BROWSING",
            blurb = "Checks whether the website the link came from is on Google's danger list. Sends only the link. " +
                "It needs a free Google Cloud key with the Safe Browsing API switched on, so it takes a few more steps.",
            keyHint = "Paste your Google API key",
            keyButton = "Open Google Cloud",
            keyUrl = "https://console.cloud.google.com/apis/library/safebrowsing.googleapis.com",
            factory = { SafeBrowsing(it) }
        )
    )

    /** The scanners that are switched on and have a key. */
    fun active(prefs: ShieldPrefs): List<ExtraScanner> =
        all.filter { prefs.enabled(it.id) && prefs.key(it.id).isNotBlank() }.map { it.create(prefs.key(it.id)) }
}
