package com.example.nova

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * The only code in Nova that talks to the internet for an answer. It only runs when you switch on
 * "Online lookups" in the app, and it only sends the place name or topic you asked about.
 */
object Net {
    fun online(a: AssistantContext): Boolean {
        val cm = a.app.getSystemService(ConnectivityManager::class.java)
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) } ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun get(url: String): String? = try {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "Nova/1.0 (private on-device assistant)")
        }
        try {
            if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            c.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}

object WeatherSkill : Skill {
    private val cityRe = Regex("(?:weather|temperature|forecast|rain|raining|hot|cold)(?: like)?(?: today| tomorrow| now| right now)? (?:in|at|for|of) (.+)$")

    private fun describe(code: Int) = when (code) {
        0 -> "clear sky"
        1 -> "mostly clear"
        2 -> "partly cloudy"
        3 -> "overcast"
        45, 48 -> "foggy"
        51, 53, 55, 56, 57 -> "drizzling"
        61, 63, 65, 66, 67 -> "raining"
        71, 73, 75, 77 -> "snowing"
        80, 81, 82 -> "rain showers"
        85, 86 -> "snow showers"
        95, 96, 99 -> "thunderstorms"
        else -> "unsettled"
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (!q.has(
                "weather", "temperature", "forecast", "will it rain", "is it raining", "is it going to rain",
                "how hot", "how cold", "how hot is it", "how cold is it"
            )
        ) return null
        if (!a.prefs.onlineEnabled) {
            return Reply("Weather needs the internet. You can switch on online lookups in the Nova app. Everything else stays offline.")
        }
        val tomorrow = q.has("tomorrow")
        val city = cityRe.find(q)?.groupValues?.get(1)
            ?.replace(Regex("\\b(today|tomorrow|now|right now)\\b"), "")?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: a.prefs.homeCity.ifBlank { null }
            ?: return Reply("Which city?") { ans -> fetch(a, ans, tomorrow) }
        return fetch(a, city, tomorrow)
    }

    private fun fetch(a: AssistantContext, city: String, tomorrow: Boolean): Reply {
        if (!Net.online(a)) return Reply("You're offline, so I can't check the weather.")
        val geo = Net.get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=en&name=" + Net.enc(city))
            ?: return Reply("I couldn't reach the weather service.")
        val hit = JSONObject(geo).optJSONArray("results")?.optJSONObject(0)
            ?: return Reply("I couldn't find a place called $city.")
        val name = hit.optString("name", city)
        val body = Net.get(
            "https://api.open-meteo.com/v1/forecast?latitude=${hit.getDouble("latitude")}&longitude=${hit.getDouble("longitude")}" +
                "&current=temperature_2m,apparent_temperature,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=2"
        ) ?: return Reply("I couldn't reach the weather service.")

        val j = JSONObject(body)
        val daily = j.getJSONObject("daily")
        val i = if (tomorrow) 1 else 0
        val hi = daily.getJSONArray("temperature_2m_max").getDouble(i).roundToInt()
        val lo = daily.getJSONArray("temperature_2m_min").getDouble(i).roundToInt()
        val rain = daily.optJSONArray("precipitation_probability_max")?.optInt(i, 0) ?: 0
        if (tomorrow) {
            return Reply("Tomorrow in $name: high of $hi degrees, low of $lo, with a $rain percent chance of rain.")
        }
        val cur = j.getJSONObject("current")
        val t = cur.getDouble("temperature_2m").roundToInt()
        val feels = cur.getDouble("apparent_temperature").roundToInt()
        val what = describe(cur.getInt("weather_code"))
        return Reply("In $name it's $t degrees and $what, feeling like $feels. Today's high is $hi, low $lo, with a $rain percent chance of rain.")
    }
}

object WikiSkill : Skill {
    private val re = Regex("^(?:who is|who was|who are|what is|what are|what was|whats|tell me about|define|meaning of|explain|what does) (.+?)(?: mean)?$")

    override fun handle(q: String, a: AssistantContext): Reply? {
        val topic = re.find(q)?.groupValues?.get(1)?.removePrefix("a ")?.removePrefix("an ")?.removePrefix("the ")?.trim()
            ?: return null
        if (topic.isEmpty()) return null
        if (!a.prefs.onlineEnabled) {
            return Replies.offerSearch(a, q, "I can't answer general knowledge questions offline.")
        }
        if (!Net.online(a)) return Reply("You're offline, so I can't look that up.")
        val body = Net.get(
            "https://en.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=1" +
                "&prop=extracts&exintro=1&explaintext=1&exsentences=2&redirects=1&gsrsearch=" + Net.enc(topic)
        ) ?: return Reply("I couldn't reach Wikipedia.")
        val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages")
        val page = pages?.keys()?.asSequence()?.firstOrNull()?.let { pages.optJSONObject(it) }
        val extract = page?.optString("extract")?.trim().orEmpty()
        if (extract.isEmpty()) return Replies.offerSearch(a, topic, "I couldn't find anything about $topic.")
        return Reply(extract.replace(Regex("\\s*\\([^)]*\\)"), ""))
    }
}
