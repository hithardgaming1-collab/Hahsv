package com.example.nova

import android.Manifest
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** "my phone" -> "your phone", so replies read naturally. */
private fun youify(s: String): String =
    s.replace(Regex("\\bmy\\b"), "your").replace(Regex("\\bme\\b"), "you").replace(Regex("\\bmyself\\b"), "yourself")

// ===================================================================== alarms

object AlarmSkill : Skill {
    private fun timeText(ms: Long) = SimpleDateFormat("h:mm a", Locale.getDefault()).format(ms)

    private fun setAlarm(a: AssistantContext, whenText: String): Reply {
        val padded = if (whenText.firstOrNull()?.isDigit() == true) "at $whenText" else whenText
        val res = WhenParser.parse(padded) ?: return Reply("What time should I set it for?") { ans ->
            val p = if (ans.firstOrNull()?.isDigit() == true) "at $ans" else ans
            val r2 = WhenParser.parse(p)
            if (r2 == null) Reply("Sorry, I didn't understand the time.") else create(a, r2)
        }
        return create(a, res)
    }

    private fun create(a: AssistantContext, res: WhenParser.Result): Reply {
        val cal = Calendar.getInstance().apply { timeInMillis = res.millis }
        val label = res.rest.replace(Regex("^(?:called|named|labelled|labeled|for|with label|saying)\\s+"), "")
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, cal.get(Calendar.HOUR_OF_DAY))
            .putExtra(AlarmClock.EXTRA_MINUTES, cal.get(Calendar.MINUTE))
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (label.isNotEmpty()) i.putExtra(AlarmClock.EXTRA_MESSAGE, label)
        return if (a.launch(i)) Reply("Alarm set for ${timeText(res.millis)}.")
        else Reply("I couldn't set the alarm. Is a clock app installed?")
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (q.startsWith("wake me")) {
            val body = q.removePrefix("wake me up").removePrefix("wake me").trim()
            return setAlarm(a, body)
        }
        if (!q.has("alarm", "alarms")) return null

        if (q.has("cancel", "delete", "remove", "turn off", "switch off", "disable", "show", "list", "open", "my alarms", "what alarms")) {
            val ok = a.launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            return Reply(
                if (ok) "Here are your alarms. You can switch any of them off from this screen."
                else "I couldn't open your alarms."
            )
        }
        val body = q.substringAfter("alarm", "").trim()
            .removePrefix("for").trim().removePrefix("at").trim().removePrefix("on").trim()
        return setAlarm(a, body)
    }
}

// ===================================================================== timers

object TimerSkill : Skill {
    private fun start(a: AssistantContext, ms: Long): Reply {
        val secs = ms / 1000
        if (secs < 1) return Reply("That's too short for a timer.")
        if (secs > 86_400) return Reply("Timers can be at most 24 hours.")
        val i = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, secs.toInt())
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        return if (a.launch(i)) Reply("Timer started for ${spoken(secs)}.")
        else Reply("I couldn't start the timer.")
    }

    private fun spoken(secs: Long): String {
        val h = secs / 3600
        val m = (secs % 3600) / 60
        val s = secs % 60
        val parts = ArrayList<String>()
        if (h > 0) parts.add("$h hour" + if (h > 1) "s" else "")
        if (m > 0) parts.add("$m minute" + if (m > 1) "s" else "")
        if (s > 0) parts.add("$s second" + if (s > 1) "s" else "")
        return parts.joinToString(" and ")
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (q.has("stopwatch")) {
            val ok = a.launch(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            return Reply(if (ok) "Opening your clock app. The stopwatch is in there." else "I couldn't open the clock.")
        }
        if (!q.has("timer", "timers", "countdown")) return null

        if (q.has("cancel", "stop", "delete", "remove", "clear", "show", "list", "open", "my timers")) {
            val ok = a.launch(Intent(AlarmClock.ACTION_SHOW_TIMERS))
            return Reply(if (ok) "Here are your timers." else "I couldn't open your timers.")
        }
        val d = DurationParser.find(q)
        if (d == null) {
            return Reply("For how long?") { ans ->
                val r = DurationParser.find(ans)
                if (r == null) Reply("Sorry, I didn't catch a duration.") else start(a, r.first)
            }
        }
        return start(a, d.first)
    }
}

// ===================================================================== reminders

object ReminderSkill : Skill {
    private val remindRe = Regex("^remind me(?: to| about| that| of)? (.+)$")
    private val setRe = Regex("^(?:set|create|add|make|new)(?: an?| the)? reminder(?: for| to| about| that| of)? (.+)$")
    private val listRe = Regex("(?:what are my|list my|show my|read my|list|show|read|any|do i have any|check my|check) ?reminders?")

    private fun save(a: AssistantContext, at: Long, text: String): Reply {
        val r = a.reminders.add(at, text)
        return Reply("Okay, I'll remind you to ${youify(r.text)} ${Fmt.whenText(r.at)}.")
    }

    private fun withTime(a: AssistantContext, body: String): Reply {
        val res = WhenParser.parse(body)
        if (res == null) {
            val task = body.trim()
            return Reply("When should I remind you?") { ans ->
                val r2 = WhenParser.parse(if (ans.firstOrNull()?.isDigit() == true) "at $ans" else ans)
                if (r2 == null) Reply("Sorry, I didn't understand the time. Say, remind me again with a time.")
                else save(a, r2.millis, task)
            }
        }
        val task = res.rest.removePrefix("to ").trim()
        if (task.isEmpty()) {
            return Reply("What should I remind you about?") { ans -> save(a, res.millis, ans) }
        }
        return save(a, res.millis, task)
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (q.has("reminder", "reminders") && q.has("delete", "clear", "remove", "cancel") && q.has("all", "every")) {
            a.reminders.clear()
            return Reply("All reminders deleted.")
        }
        if (q.has("reminder", "reminders") && q.has("delete", "clear", "remove", "cancel")) {
            val next = a.reminders.all().firstOrNull() ?: return Reply("You have no reminders.")
            a.reminders.remove(next.id)
            return Reply("Deleted your next reminder: ${youify(next.text)}.")
        }
        if (listRe.containsMatchIn(q) && !q.startsWith("remind me")) {
            val all = a.reminders.all()
            if (all.isEmpty()) return Reply("You have no reminders.")
            val items = all.take(5).joinToString(". ") { "${youify(it.text)}, ${Fmt.whenText(it.at)}" }
            return Reply("You have ${all.size} reminder" + (if (all.size > 1) "s" else "") + ". $items.")
        }
        val m = remindRe.find(q) ?: setRe.find(q) ?: return null
        return withTime(a, m.groupValues[1])
    }
}

// ===================================================================== calendar

object CalendarSkill : Skill {
    private val addRe = Regex(
        "^(?:add|create|schedule|put|set up|make|book|new)(?: an?| the)?(?: calendar)? (?:event|meeting|appointment)(?: called| named| titled| for| about| with)? ?(.*)$"
    )

    override fun handle(q: String, a: AssistantContext): Reply? {
        addRe.find(q)?.let { m ->
            val body = m.groupValues[1]
            val res = WhenParser.parse(body)
            val title = (res?.rest ?: body).trim().ifEmpty { "Event" }
            val i = Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, title)
            if (res != null) {
                i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, res.millis)
                i.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, res.millis + 3_600_000L)
            }
            val ok = a.launch(i)
            return Reply(
                if (!ok) "I couldn't open the calendar."
                else "I've opened a new event called $title" +
                    (if (res != null) " for ${Fmt.whenText(res.millis)}" else "") + ". Tap save to confirm."
            )
        }

        val asking = q.has("calendar", "schedule", "agenda", "meetings", "events", "appointments", "meeting") &&
            q.has("what", "whats", "do i have", "show", "read", "any", "my", "tell me")
        if (!asking) return null
        if (!a.granted(Manifest.permission.READ_CALENDAR)) {
            return Reply("I need calendar permission to read your events. You can allow it in the Nova app.")
        }

        val dayOffset = if (q.has("tomorrow")) 1 else 0
        val start = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.timeInMillis.toString())
            .appendPath(end.timeInMillis.toString())
            .build()
        val events = ArrayList<String>()
        a.app.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
            null, null, CalendarContract.Instances.BEGIN + " ASC"
        )?.use {
            val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            while (it.moveToNext() && events.size < 8) {
                val title = it.getString(0)?.ifBlank { null } ?: "Untitled"
                events.add(if (it.getInt(2) == 1) "$title, all day" else "$title at ${fmt.format(it.getLong(1))}")
            }
        }
        val day = if (dayOffset == 1) "tomorrow" else "today"
        if (events.isEmpty()) return Reply("You have nothing on your calendar $day.")
        return Reply("You have ${events.size} event" + (if (events.size > 1) "s" else "") + " $day. " + events.joinToString(". ") + ".")
    }
}

// ===================================================================== notes & lists

object NotesSkill : Skill {
    private val addRes = listOf(
        Regex("^(?:take|make|write|create|add|save|jot)(?: down)?(?: an?| the)? note(?: that| saying| to self| for me)?:? (.+)$"),
        Regex("^note(?: down)?(?: that)? (.+)$"),
        Regex("^remember(?: that)? (.+)$")
    )

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (q.has("notes", "note") && q.has("delete", "clear", "remove", "erase") && q.has("all", "every", "my")) {
            a.lists.clear("notes")
            return Reply("All notes deleted.")
        }
        if (q.has("delete last note", "remove last note", "delete the last note")) {
            val last = a.lists.get("notes").lastOrNull() ?: return Reply("You have no notes.")
            a.lists.remove("notes", last)
            return Reply("Deleted your last note.")
        }
        if (q.has("my notes", "read notes", "read my notes", "show my notes", "show notes", "what did i ask you to remember", "what notes do i have")) {
            val notes = a.lists.get("notes")
            if (notes.isEmpty()) return Reply("You have no notes.")
            val shown = notes.takeLast(5).reversed()
            val list = shown.mapIndexed { i, n -> "Note ${i + 1}: $n" }.joinToString(". ")
            return Reply("You have ${notes.size} note" + (if (notes.size > 1) "s" else "") + ". Latest first. $list.")
        }
        for (re in addRes) {
            val m = re.find(q) ?: continue
            val text = m.groupValues[1].trim()
            if (text.isEmpty()) continue
            a.lists.add("notes", text)
            return Reply("Noted: $text.")
        }
        return null
    }
}

object ListsSkill : Skill {
    private const val NAMES = "(shopping|grocery|groceries|to do|todo|task|tasks)"
    private val addRe = Regex("^(?:add|put) (.+?) (?:to|on|in) (?:my |the |our )?$NAMES(?: list)?$")
    private val removeRe = Regex("^(?:remove|delete|take off|cross off|strike off|check off|mark off) (.+?) (?:from|off|on) (?:my |the |our )?$NAMES(?: list)?$")
    private val readRe = Regex("(?:what(?:s| is) on|read|show|tell me|whats in|what is in|check)(?: out)?(?: me)? (?:my |the |our )?$NAMES list")
    private val clearRe = Regex("^(?:clear|empty|delete|reset) (?:all )?(?:my |the |our )?$NAMES(?: list)?$")

    private fun key(n: String) = if (n in listOf("to do", "todo", "task", "tasks")) "todo" else "shopping"
    private fun title(k: String) = if (k == "todo") "to-do list" else "shopping list"

    override fun handle(q: String, a: AssistantContext): Reply? {
        clearRe.find(q)?.let {
            val k = key(it.groupValues[1])
            a.lists.clear(k)
            return Reply("Your ${title(k)} is now empty.")
        }
        removeRe.find(q)?.let {
            val k = key(it.groupValues[2])
            val item = it.groupValues[1]
            return Reply(
                if (a.lists.remove(k, item)) "Removed $item from your ${title(k)}."
                else "I couldn't find $item on your ${title(k)}."
            )
        }
        addRe.find(q)?.let {
            val k = key(it.groupValues[2])
            val items = it.groupValues[1].split(" and ").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }
            items.forEach { item -> a.lists.add(k, item) }
            return Reply("Added ${items.joinToString(" and ")} to your ${title(k)}.")
        }
        readRe.find(q)?.let {
            val k = key(it.groupValues[1])
            val items = a.lists.get(k)
            if (items.isEmpty()) return Reply("Your ${title(k)} is empty.")
            return Reply("Your ${title(k)} has ${items.size} item" + (if (items.size > 1) "s" else "") + ": " + items.joinToString(", ") + ".")
        }
        return null
    }
}
