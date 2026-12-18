package com.example.nova

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/** True if any of [words] (a word or a phrase) appears as whole words in this text. */
fun String.has(vararg words: String): Boolean {
    val padded = " $this "
    return words.any { padded.contains(" $it ") }
}

fun isYes(q: String) = q.has(
    "yes", "yeah", "yep", "yup", "sure", "ok", "okay", "go ahead", "send it",
    "do it", "confirm", "please do", "correct", "definitely"
)

fun isNo(q: String) = q.has("no", "nope", "nah", "dont", "cancel", "stop", "never mind", "nevermind", "negative")

fun levenshtein(a: String, b: String): Int {
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return dp[b.length]
}

object Fmt {
    /** 8.0 -> "8", 2.50 -> "2.5", 3.14159 -> "3.1416" */
    fun num(d: Double): String =
        if (d == Math.floor(d) && abs(d) < 1e12) d.toLong().toString()
        else String.format(Locale.US, "%.4f", d).trimEnd('0').trimEnd('.')

    fun whenText(millis: Long): String {
        val now = Calendar.getInstance()
        val t = Calendar.getInstance().apply { timeInMillis = millis }
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(t.time)
        return when (dayNumber(t) - dayNumber(now)) {
            0 -> "today at $time"
            1 -> "tomorrow at $time"
            else -> SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(t.time) + " at $time"
        }
    }

    private fun dayNumber(c: Calendar) = c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR)
}

/** Turns what the recogniser heard into the simple lower-case form the skills expect. */
object Cleaner {
    private val lead = Regex("^(?:(?:hey|ok|okay) )?nova\\b ?")
    private val polite = Regex(
        "^(?:(?:please|can you|could you|would you|will you|i want you to|i want to|i would like to|id like to|i need you to) )+"
    )

    /** Lower-case, strip punctuation and filler, turn number words into digits. */
    fun clean(raw: String): String {
        var s = raw.lowercase().replace("'", "").replace("\u2019", "")
        s = s.replace(Regex("[^a-z0-9.: ]"), " ")
        s = s.replace(Regex("\\s+"), " ").trim()
        s = s.replace(lead, "").replace(polite, "")
        s = s.replace(Regex(" please$"), "")
        s = NumberWords.normalize(s)
        return s.replace(Regex("\\s+"), " ").trim().trimEnd('.')
    }
}
