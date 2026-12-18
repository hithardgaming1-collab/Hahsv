package com.example.nova

import java.util.Calendar

/** "1 hour 30 minutes", "half an hour", "45 seconds" -> milliseconds. */
object DurationParser {
    private val unit = Regex(
        """\b(\d+(?:\.\d+)?|an?|half(?: an?)?)\s*(hours?|hrs?|minutes?|mins?|seconds?|secs?|days?)\b"""
    )
    private val andAHalf = Regex("""\b(?:hours?|hrs?) and a half\b""")

    /** Returns total duration in ms and the range of text it covered, or null. */
    fun find(text: String): Pair<Long, IntRange>? {
        var total = 0L
        var start = -1
        var end = -1
        for (m in unit.findAll(text)) {
            val q = m.groupValues[1]
            val qty = when {
                q.startsWith("half") -> 0.5
                q == "a" || q == "an" -> 1.0
                else -> q.toDouble()
            }
            val u = m.groupValues[2]
            val ms = when {
                u.startsWith("h") -> 3_600_000.0
                u.startsWith("m") -> 60_000.0
                u.startsWith("s") -> 1_000.0
                else -> 86_400_000.0
            }
            total += (qty * ms).toLong()
            if (start < 0) start = m.range.first
            end = m.range.last
        }
        if (start < 0) return null
        if (andAHalf.containsMatchIn(text)) total += 1_800_000L
        return Pair(total, start..end)
    }
}

/**
 * Understands the time phrases people use for alarms, reminders and events:
 * "in 10 minutes", "at 7 30 pm", "tomorrow at 6", "on friday at 9 am", "tonight at 8".
 */
object WhenParser {
    class Result(val millis: Long, val rest: String)

    private val relativeRe = Regex(
        """\bin\s+((?:(?:\d+(?:\.\d+)?|an?|half(?: an?)?)\s*(?:hours?|hrs?|minutes?|mins?|seconds?|secs?|days?)\s*(?:and\s+)?(?:a half\s*)?)+)"""
    )
    private val dayRe = Regex(
        """\b(day after tomorrow|tomorrow|today|tonight|(?:on |next |this )?(monday|tuesday|wednesday|thursday|friday|saturday|sunday))\b"""
    )
    private val partRe = Regex("""\b(?:in the )?(morning|afternoon|evening|night)\b""")
    private val clockRe = Regex("""\b(?:(?:at|for|by|around)\s+)?(\d{1,2})(?:[: ](\d{2}))?\s*(a m|p m|am|pm|oclock)?\b""")
    private val prefixRe = Regex("""^(?:at|for|by|around)\b""")
    private val days = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")

    fun parse(input: String, now: Calendar = Calendar.getInstance()): Result? {
        var text = " " + input.trim() + " "

        // 1) relative: "in 10 minutes"
        relativeRe.find(text)?.let { m ->
            val d = DurationParser.find(m.groupValues[1])
            if (d != null && d.first > 0) {
                return Result(now.timeInMillis + d.first, tidy(text.removeRange(m.range)))
            }
        }

        // 2) day words
        var dayOffset: Int? = null
        var part: String? = if (Regex("""\btonight\b""").containsMatchIn(text)) "night" else null
        dayRe.find(text)?.let { m ->
            val g = m.groupValues[1]
            dayOffset = when {
                g == "tomorrow" -> 1
                g == "day after tomorrow" -> 2
                g == "today" || g == "tonight" -> 0
                else -> {
                    val idx = days.indexOf(m.groupValues[2])
                    var diff = (idx - (now.get(Calendar.DAY_OF_WEEK) - 1) + 7) % 7
                    if (diff == 0) diff = 7
                    diff
                }
            }
            text = text.removeRange(m.range)
        }
        partRe.find(text)?.let { m ->
            part = m.groupValues[1]
            text = text.removeRange(m.range)
        }

        // 3) clock time
        var hour = -1
        var minute = 0
        var meridiem: String? = null
        if (text.contains(" noon ")) {
            hour = 12; meridiem = "pm"; text = text.replace(" noon ", " ")
        } else if (text.contains(" midnight ")) {
            hour = 12; meridiem = "am"; text = text.replace(" midnight ", " ")
        } else {
            for (m in clockRe.findAll(text)) {
                val mer = m.groupValues[3]
                if (!prefixRe.containsMatchIn(m.value) && mer.isEmpty()) continue
                val h = m.groupValues[1].toInt()
                val mi = m.groupValues[2].ifEmpty { "0" }.toInt()
                if (h > 23 || mi > 59) continue
                hour = h
                minute = mi
                meridiem = if (mer.isEmpty() || mer == "oclock") null else mer.replace(" ", "")
                text = text.removeRange(m.range)
                break
            }
        }

        if (dayOffset == null && hour < 0) return null

        val cal = now.clone() as Calendar
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, dayOffset ?: 0)

        if (hour < 0) {                       // "tomorrow" with no time -> 9 AM
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
            return Result(cal.timeInMillis, tidy(text))
        }

        var h = hour
        var ambiguous = false
        val p = part
        when {
            meridiem == "pm" -> if (h < 12) h += 12
            meridiem == "am" -> if (h == 12) h = 0
            h > 12 || h == 0 -> { /* already 24-hour */ }
            p == "morning" -> if (h == 12) h = 0
            p == "night" && h == 12 -> h = 0
            p == "afternoon" || p == "evening" || p == "night" -> if (h < 12) h += 12
            else -> ambiguous = true
        }
        cal.set(Calendar.HOUR_OF_DAY, h % 24)
        cal.set(Calendar.MINUTE, minute)

        if (ambiguous && dayOffset == null) {
            // "at 7": pick whichever of 7 AM / 7 PM comes next
            val base = h % 12
            val am = (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, base) }
            val pm = (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, base + 12) }
            val next = listOf(am, pm).firstOrNull { it.timeInMillis > now.timeInMillis }
            if (next != null) {
                cal.timeInMillis = next.timeInMillis
            } else {
                cal.timeInMillis = am.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        } else if (dayOffset == null && cal.timeInMillis <= now.timeInMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return Result(cal.timeInMillis, tidy(text))
    }

    private fun tidy(s: String): String =
        s.trim().replace(Regex("\\s+"), " ")
            .replace(Regex("^(?:at|on|by|for|in)\\s+|\\s+(?:at|on|by|for|in)$"), "")
            .trim()
}
