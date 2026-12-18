package com.example.nova

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

/** What the assistant says back. If [followUp] is set, Nova listens for an answer and passes it in. */
class Reply(
    val text: String,
    val followUp: ((String) -> Reply)? = null
)

interface Skill {
    /**
     * [q] is lower-case, punctuation-free, with numbers already converted to digits.
     * Return null if this skill does not handle the request.
     */
    fun handle(q: String, a: AssistantContext): Reply?
}

class AssistantContext(val app: Context) {
    val prefs = Prefs(app)
    val lists = ListStore(app)
    val reminders = ReminderStore(app)

    @Volatile
    var lastReply: String = ""

    /** Starts an activity from the service. Returns false if Android blocked it. */
    fun launch(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            app.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(app, permission) == PackageManager.PERMISSION_GRANTED
}

object Replies {
    fun search(a: AssistantContext, query: String): Reply {
        val ok = a.launch(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query)))
        )
        return Reply(if (ok) "Searching the web for $query." else "I couldn't open the browser.")
    }

    fun offerSearch(a: AssistantContext, query: String, lead: String): Reply =
        Reply("$lead Want me to search the web for it?") { ans ->
            if (isYes(ans)) search(a, query) else Reply("Okay.")
        }
}

class Router(private val a: AssistantContext) {
    // Order matters: more specific commands first, broad catch-alls last.
    private val skills: List<Skill> = listOf(
        ShieldSkill,   // very specific phrases ("scan the link I copied"), so it can safely go first
        ControlSkill,
        CallControlSkill,
        ReminderSkill,
        TimerSkill,
        AlarmSkill,
        CalendarSkill,
        NotesSkill,
        ListsSkill,
        WhatsAppSkill,
        SmsSkill,
        CallSkill,
        CameraSkill,   // before ScreenSkill so "click a photo" isn't treated as "tap a photo"
        MediaSkill,    // before ScreenSkill so "press play" works
        MapsSkill,
        ScreenSkill,
        NotificationSkill,
        DeviceSkill,
        VolumeSkill,
        BrightnessSkill,
        SystemSkill,
        TimeSkill,
        CalcSkill,
        UnitSkill,
        WeatherSkill,
        WebSkill,
        OpenAppSkill,
        SmallTalkSkill,
        UtilitySkill,
        HelpSkill,
        WikiSkill
    )

    fun route(raw: String): Reply {
        val q = clean(raw.lowercase().trim().removePrefix(a.prefs.wakePhrase.lowercase()))
        for (skill in skills) {
            val r = try {
                skill.handle(q, a)
            } catch (e: Exception) {
                Reply("Sorry, that didn't work: ${e.message ?: "unknown error"}.")
            }
            if (r != null) {
                a.lastReply = r.text
                return r
            }
        }
        val r = if (q.isBlank()) Reply("I didn't catch that.")
        else Replies.offerSearch(a, q, "I don't know how to do that yet.")
        a.lastReply = r.text
        return r
    }

    companion object {
        fun clean(raw: String): String = Cleaner.clean(raw)
    }
}
