package com.example.nova.shield

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal VirusTotal API v3 client (HttpURLConnection + org.json, no extra libraries).
 * A free key allows 4 requests a minute and 500 a day, so calls are spaced out and 429s are retried.
 */
class VirusTotal(
    private val key: String,
    private val base: String = "https://www.virustotal.com/api/v3",
    private val pollSeconds: Int = 20,
    private val retryWaitMs: Long = 20_000
) {

    class VtException(message: String) : IOException(message)

    private fun open(method: String, url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        c.setRequestProperty("x-apikey", key)
        c.setRequestProperty("accept", "application/json")
        c.setRequestProperty("User-Agent", "DragonShield/1.0 (Nova)")
        return c
    }

    private fun read(c: HttpURLConnection): Pair<Int, String> {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return code to body
    }

    private fun check(code: Int) {
        when {
            code == 401 || code == 403 -> throw VtException("VirusTotal rejected the API key. Check that it was pasted correctly.")
            code == 429 -> throw VtException("VirusTotal says too many requests. Free keys allow 4 a minute and 500 a day. Try again soon.")
            code !in 200..299 -> throw VtException("VirusTotal returned error $code.")
        }
    }

    private fun get(url: String): Pair<Int, String> {
        var tries = 0
        while (true) {
            val c = open("GET", url)
            try {
                val r = read(c)
                if (r.first == 429 && tries++ < 2) {
                    Thread.sleep(retryWaitMs)
                    continue
                }
                return r
            } finally {
                c.disconnect()
            }
        }
    }

    private fun parseReport(stats: JSONObject?, results: JSONObject?, link: String): VtReport {
        val s = stats ?: JSONObject()
        val detections = ArrayList<Detection>()
        if (results != null) {
            val names = results.keys()
            while (names.hasNext()) {
                val engine = names.next()
                val r = results.optJSONObject(engine) ?: continue
                val category = r.optString("category")
                if (category == "malicious" || category == "suspicious") {
                    val named = r.optString("result")
                    detections += Detection(engine, if (named.isBlank() || named == "null") category else named)
                }
            }
        }
        detections.sortBy { it.engine.lowercase() }
        return VtReport(
            s.optInt("malicious"), s.optInt("suspicious"), s.optInt("harmless"), s.optInt("undetected"),
            detections.take(12), link
        )
    }

    /** Null means VirusTotal has never seen this exact file. */
    fun lookupFile(sha256: String): VtReport? {
        val (code, body) = get("$base/files/$sha256")
        if (code == 404) return null
        check(code)
        val attrs = JSONObject(body).getJSONObject("data").getJSONObject("attributes")
        val report = parseReport(
            attrs.optJSONObject("last_analysis_stats"), attrs.optJSONObject("last_analysis_results"),
            "https://www.virustotal.com/gui/file/$sha256"
        )
        return if (report.engines == 0) null else report
    }

    /** What VirusTotal already knows about a web address. Null if it has no record. */
    fun lookupUrl(url: String): VtReport? {
        val id = UrlTools.vtUrlId(url)
        val (code, body) = get("$base/urls/$id")
        if (code == 404) return null
        check(code)
        val attrs = JSONObject(body).getJSONObject("data").getJSONObject("attributes")
        val report = parseReport(
            attrs.optJSONObject("last_analysis_stats"), attrs.optJSONObject("last_analysis_results"),
            "https://www.virustotal.com/gui/url/$id"
        )
        return if (report.engines == 0) null else report
    }

    /** Sends the file to VirusTotal for a fresh scan. Returns the analysis id to poll. */
    fun upload(file: File, cancelled: () -> Boolean): String {
        val target = if (file.length() > SMALL_LIMIT) {
            val (code, body) = get("$base/files/upload_url")
            check(code)
            JSONObject(body).getString("data")
        } else {
            "$base/files"
        }
        val boundary = "----DragonShield" + System.nanoTime()
        val head = ("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"app.apk\"\r\n" +
            "Content-Type: application/octet-stream\r\n\r\n").toByteArray()
        val tail = "\r\n--$boundary--\r\n".toByteArray()

        val c = open("POST", target)
        c.doOutput = true
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        c.setFixedLengthStreamingMode(head.size + file.length() + tail.size)
        try {
            c.outputStream.use { out ->
                out.write(head)
                file.inputStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled()) throw IOException("Cancelled")
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                }
                out.write(tail)
            }
            val (code, body) = read(c)
            check(code)
            return JSONObject(body).getJSONObject("data").getString("id")
        } finally {
            c.disconnect()
        }
    }

    /** Waits (up to 5 minutes) for the scan to finish. Null if it did not finish in time. */
    fun waitForAnalysis(id: String, sha256: String, cancelled: () -> Boolean, onTick: (Int) -> Unit): VtReport? {
        val deadline = System.currentTimeMillis() + 5 * 60_000L
        var polls = 0
        while (System.currentTimeMillis() < deadline) {
            repeat(pollSeconds) {
                if (cancelled()) throw IOException("Cancelled")
                Thread.sleep(1000)
            }
            val (code, body) = get("$base/analyses/" + id.replace("+", "%2B").replace("/", "%2F"))
            check(code)
            onTick(++polls)
            val attrs = JSONObject(body).getJSONObject("data").getJSONObject("attributes")
            if (attrs.optString("status") == "completed") {
                val report = parseReport(
                    attrs.optJSONObject("stats"), attrs.optJSONObject("results"),
                    "https://www.virustotal.com/gui/file/$sha256"
                )
                return if (report.engines == 0) null else report
            }
        }
        return null
    }

    companion object {
        private const val SMALL_LIMIT = 32L * 1024 * 1024
    }
}
