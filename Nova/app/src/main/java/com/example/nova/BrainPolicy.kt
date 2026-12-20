package com.example.nova

/**
 * What Nova does with the model's guess. Pure logic (no Android), so it is unit-tested on the JVM.
 *
 *  - not a command, or the model is not at least [low] sure      -> null (Nova's old "I don't know how to do that" path)
 *  - a safe command and the model is at least [high] sure          -> just do it
 *  - anything else that looks like a command                       -> "Did you mean ...?" and wait for yes
 *  - the command needs a name / message / ... that was not heard  -> ask for it (only when the model is sure)
 *
 * It never sends, calls or deletes anything by itself: calls, texts, alarms, reminders, notes, list changes
 * and events always go through a yes first (or through the skill's own "Should I send it?").
 */
object BrainPolicy {
    private val slotRe = Regex("\\{([a-z]+)\\}")

    /** Fills the canonical command. Null if a needed slot is missing. */
    fun build(cmd: String, slots: Map<String, String>): String? {
        val sb = StringBuilder()
        var i = 0
        while (i < cmd.length) {
            val ch = cmd[i]
            if (ch == '[') {
                val j = cmd.indexOf(']', i)
                if (j < 0) return null
                val seg = cmd.substring(i + 1, j)
                if (slotRe.findAll(seg).all { !slots[it.groupValues[1]].isNullOrBlank() }) sb.append(fill(seg, slots))
                i = j + 1
            } else {
                sb.append(ch)
                i++
            }
        }
        val out = fill(sb.toString(), slots)
        if (slotRe.containsMatchIn(out)) return null
        return out.trim().replace(Regex("\\s+"), " ")
    }

    private fun fill(text: String, slots: Map<String, String>): String =
        slotRe.replace(text) { slots[it.groupValues[1]]?.trim() ?: it.value }

    private fun question(intent: String, slot: String): String = when {
        intent == "call" -> "Who should I call?"
        intent == "sms" && slot == "name" -> "Who should I text?"
        intent == "whatsapp" -> "Who should I message on WhatsApp?"
        intent == "media_play_query" -> "What should I play?"
        intent == "navigate" -> "Where do you want to go?"
        intent == "nearby" -> "What are you looking for?"
        else -> when (slot) {
            "name" -> "Who is it for?"
            "msg" -> "What should the message say?"
            "item" -> "Which item?"
            "task" -> "What should I remind you about?"
            "app" -> "Which app should I open?"
            "query" -> "What should I search for?"
            "topic" -> "What should I look up?"
            "note" -> "What should the note say?"
            "event" -> "What is the event?"
            else -> "Can you say that again?"
        }
    }

    /** The slots as they should go into the command ("half past 6" becomes "6:30" for the time parsers). */
    fun tidySlots(slots: Map<String, String>): Map<String, String> =
        slots.mapValues { (k, v) -> if (k == "time" || k == "event") TimeTidy.tidy(v) else v }

    /**
     * @param run    runs a command text through Nova's skills (null if none of them handles it)
     * @param search what Nova says when the guess was wrong: the usual "want me to search the web?" offer
     */
    fun decide(
        u: Understanding,
        q: String,
        low: Float,
        high: Float,
        run: (String) -> Reply?,
        search: (String) -> Reply
    ): Reply? {
        val it = u.intent
        if (it.name == "none" || u.prob < low) return null
        val slots = tidySlots(u.slots)
        val words = q.split(' ').count { w -> w.isNotEmpty() }
        val sure = u.prob >= high && words >= 2

        if (it.need.any { n -> slots[n].isNullOrBlank() }) {
            // A half-heard command is only worth a question when the model is sure what was meant.
            return if (sure) askMissing(it, slots, run) else null
        }
        val cmd = build(it.cmd, slots) ?: return null
        if (it.risk == "safe" && sure) return run(cmd)
        return Reply("Did you mean $cmd?") { ans ->
            if (isYes(ans)) run(cmd) ?: Reply("Sorry, I couldn't do that.") else search(q)
        }
    }

    private fun askMissing(it: BrainIntent, slots: Map<String, String>, run: (String) -> Reply?): Reply {
        val missing = it.need.firstOrNull { n -> slots[n].isNullOrBlank() }
        if (missing == null) {
            val cmd = build(it.cmd, slots) ?: return Reply("Sorry, I couldn't do that.")
            return run(cmd) ?: Reply("Sorry, I couldn't do that.")
        }
        return Reply(question(it.name, missing)) { ans ->
            val a = ans.trim()
            if (a.isEmpty() || isNo(a)) Reply("Okay.")
            else askMissing(it, tidySlots(slots + (missing to a)), run)
        }
    }
}

/** Turns "half past 6", "quarter to 7", "10 past 5" into "6:30", "6:45", "5:10", which Nova's time parsers read. */
object TimeTidy {
    private val halfPast = Regex("\\bhalf past (\\d{1,2})\\b")
    private val quarterPast = Regex("\\bquarter past (\\d{1,2})\\b")
    private val quarterTo = Regex("\\bquarter to (\\d{1,2})\\b")
    private val minPast = Regex("\\b(\\d{1,2}) past (\\d{1,2})\\b")
    private val minTo = Regex("\\b(\\d{1,2}) to (\\d{1,2})\\b")

    private fun hhmm(h: Int, m: Int) = "$h:" + (if (m < 10) "0$m" else "$m")
    private fun before(h: Int) = if (h <= 1) 12 else h - 1

    fun tidy(s: String): String {
        var t = s
        t = halfPast.replace(t) { hhmm(it.groupValues[1].toInt(), 30) }
        t = quarterPast.replace(t) { hhmm(it.groupValues[1].toInt(), 15) }
        t = quarterTo.replace(t) { hhmm(before(it.groupValues[1].toInt()), 45) }
        t = minPast.replace(t) {
            val m = it.groupValues[1].toInt()
            val h = it.groupValues[2].toInt()
            if (m in 1..59 && h in 1..12) hhmm(h, m) else it.value
        }
        t = minTo.replace(t) {
            val m = it.groupValues[1].toInt()
            val h = it.groupValues[2].toInt()
            if (m in 1..59 && h in 1..12) hhmm(before(h), 60 - m) else it.value
        }
        return t
    }
}
