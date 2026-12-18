package com.example.nova

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Lets you control the screen by voice. It ignores every accessibility event, only acts when a
 * command asks for it, and nothing it reads ever leaves the phone.
 */
class NovaAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile
        var instance: NovaAccessibilityService? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun global(action: Int): Boolean = performGlobalAction(action)

    fun swipe(direction: String): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val path = Path()
        // "scroll down" means: show content further down, so the finger moves up.
        when (direction) {
            "down" -> { path.moveTo(w / 2, h * 0.7f); path.lineTo(w / 2, h * 0.3f) }
            "up" -> { path.moveTo(w / 2, h * 0.3f); path.lineTo(w / 2, h * 0.7f) }
            "left" -> { path.moveTo(w * 0.2f, h / 2); path.lineTo(w * 0.8f, h / 2) }
            "right" -> { path.moveTo(w * 0.8f, h / 2); path.lineTo(w * 0.2f, h / 2) }
            else -> return false
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        return dispatchGesture(g, null, null)
    }

    private fun label(n: AccessibilityNodeInfo): String =
        (n.text?.toString()?.takeIf { it.isNotBlank() } ?: n.contentDescription?.toString() ?: "")

    /** Finds something on screen with this text and taps it (or the clickable thing around it). */
    fun tap(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val wanted = text.trim().lowercase()
        val candidates = root.findAccessibilityNodeInfosByText(text) ?: return false
        val ordered = candidates.filter { it.isVisibleToUser }
            .sortedBy { if (label(it).lowercase() == wanted) 0 else 1 }
        for (node in ordered) {
            var n: AccessibilityNodeInfo? = node
            var hops = 0
            while (n != null && hops < 7) {
                if (n.isClickable && n.isEnabled) {
                    return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                n = n.parent
                hops++
            }
            // not inside anything clickable: tap its centre
            val r = Rect()
            node.getBoundsInScreen(r)
            if (!r.isEmpty) {
                val p = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
                val g = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(p, 0, 50))
                    .build()
                return dispatchGesture(g, null, null)
            }
        }
        return false
    }

    /** Types into whichever text field is focused. */
    fun type(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val existing = if (field.isShowingHintText) "" else (field.text?.toString() ?: "")
        val joined = if (existing.isEmpty()) text else "$existing $text"
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, joined)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    /** Collects the visible text on screen, top to bottom, for reading aloud. */
    fun readScreen(): String {
        val root = rootInActiveWindow ?: return ""
        val seen = LinkedHashSet<String>()
        fun walk(n: AccessibilityNodeInfo?, depth: Int) {
            if (n == null || depth > 25 || seen.size > 40) return
            if (n.isVisibleToUser) {
                val t = label(n).trim()
                if (t.isNotEmpty() && t.length < 300) seen.add(t)
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), depth + 1)
        }
        walk(root, 0)
        return seen.joinToString(". ").take(700)
    }
}

/** Lets you hear and clear your notifications by voice. Nothing is stored or sent anywhere. */
class NovaNotificationListener : NotificationListenerService() {
    companion object {
        @Volatile
        var instance: NovaNotificationListener? = null
    }

    override fun onListenerConnected() {
        instance = this
    }

    override fun onListenerDisconnected() {
        instance = null
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    private fun relevant(): List<StatusBarNotification> =
        (activeNotifications ?: emptyArray()).filter {
            it.packageName != packageName &&
                (it.notification.flags and Notification.FLAG_ONGOING_EVENT) == 0 &&
                (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
        }

    /** One short sentence per notification, newest first. */
    fun summaries(max: Int): List<String> {
        val pm = packageManager
        return relevant().sortedByDescending { it.postTime }.take(max).mapNotNull { sbn ->
            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (title.isEmpty() && body.isEmpty()) return@mapNotNull null
            val app = try {
                pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
            } catch (e: Exception) {
                sbn.packageName
            }
            val message = listOf(title, body).filter { it.isNotEmpty() }.joinToString(": ")
            "$app. $message"
        }
    }

    fun count(): Int = relevant().size

    fun clearAll() = cancelAllNotifications()
}

// ===================================================================== voice commands for the two services

object ScreenSkill : Skill {
    private val backRe = Regex("^(?:go back|back|press back|navigate back|go to previous screen)$")
    private val homeRe = Regex("^(?:go home|home|press home|home screen|go to (?:the )?home(?: screen)?|show (?:the )?home screen)$")
    private val recentsRe = Regex("^(?:recent apps|recents|show recents|open recents|show recent apps|open recent apps|app switcher|switch apps)$")
    private val panelRe = Regex("^(?:open |show |pull down |pull down the |drop down )?(?:notifications|notification panel|notification shade|notification bar)$")
    private val quickRe = Regex("^(?:open |show |pull down )?(?:the )?quick settings$")
    private val lockRe = Regex("^(?:lock(?: the| my)?(?: phone| screen| device)?|turn off (?:the )?screen|screen off|switch off (?:the )?screen)$")
    private val shotRe = Regex("^(?:take (?:a )?screenshot|screenshot|capture (?:the )?screen)$")
    private val powerRe = Regex("^(?:show |open )?(?:the )?power menu$")
    private val swipeRe = Regex("^(?:scroll|swipe)(?: (up|down|left|right))?(?: a little| a bit| more)?$")
    private val tapRe = Regex("^(?:tap|click|press|select|touch)(?: on)?(?: the)? (.+?)(?: button| icon| option)?$")
    private val typeRe = Regex("^(?:type|enter text|input text|dictate) (.+)$")
    private val readRe = Regex("^(?:read|read out|read aloud)(?: the| this| my)? ?(?:screen|page|this page)?$|^(?:whats|what is) on (?:the|my) screen$|^what do you see$")

    private fun glob(s: NovaAccessibilityService, action: Int, say: String): Reply =
        if (s.global(action)) Reply(say) else Reply("Android didn't allow that on this phone.")

    override fun handle(q: String, a: AssistantContext): Reply? {
        val wanted: (NovaAccessibilityService) -> Reply
        when {
            backRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_BACK, "Going back.") }
            homeRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_HOME, "Going home.") }
            recentsRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_RECENTS, "Here are your recent apps.") }
            panelRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Opening notifications.") }
            quickRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Opening quick settings.") }
            lockRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Locking the screen.") }
            shotRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, "Taking a screenshot.") }
            powerRe.matches(q) -> wanted = { s -> glob(s, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "Opening the power menu.") }
            swipeRe.matches(q) -> {
                val dir = swipeRe.find(q)!!.groupValues[1].ifEmpty { "down" }
                wanted = { s -> if (s.swipe(dir)) Reply("Scrolling $dir.") else Reply("I couldn't scroll.") }
            }
            typeRe.matches(q) -> {
                val text = typeRe.find(q)!!.groupValues[1]
                wanted = { s -> if (s.type(text)) Reply("Typed.") else Reply("Tap a text box first, then ask me to type.") }
            }
            readRe.matches(q) -> wanted = { s ->
                val t = s.readScreen()
                if (t.isEmpty()) Reply("I can't see any text on the screen.") else Reply(t)
            }
            tapRe.matches(q) -> {
                val target = tapRe.find(q)!!.groupValues[1]
                wanted = { s -> if (s.tap(target)) Reply("Tapped $target.") else Reply("I couldn't find $target on the screen.") }
            }
            else -> return null
        }

        val svc = NovaAccessibilityService.instance
        if (svc == null) {
            a.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return Reply("I need screen control for that. Please switch on Nova in the accessibility screen I opened.")
        }
        return wanted(svc)
    }
}

object NotificationSkill : Skill {
    override fun handle(q: String, a: AssistantContext): Reply? {
        if (!q.has("notification", "notifications")) return null
        val clear = q.has("clear", "dismiss", "delete", "remove", "empty")
        val read = q.has("read", "any", "check", "what", "whats", "new", "do i have", "tell me", "my")
        if (!clear && !read) return null

        val l = NovaNotificationListener.instance
        if (l == null) {
            a.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            return Reply("I need notification access for that. Please switch on Nova on the screen I opened.")
        }
        if (clear) {
            l.clearAll()
            return Reply("Notifications cleared.")
        }
        val n = l.count()
        if (n == 0) return Reply("You have no new notifications.")
        val items = l.summaries(5)
        return Reply("You have $n notification" + (if (n > 1) "s" else "") + ". " + items.joinToString(". "))
    }
}
