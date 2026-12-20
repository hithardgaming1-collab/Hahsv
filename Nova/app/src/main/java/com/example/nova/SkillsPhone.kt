package com.example.nova

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.view.KeyEvent
import kotlin.math.roundToInt

// ===================================================================== helpers

object Contacts {
    class Match(val name: String, val number: String)

    fun find(a: AssistantContext, spoken: String): Match? {
        if (!a.granted(Manifest.permission.READ_CONTACTS)) return null
        val q = spoken.trim().lowercase()
        if (q.isEmpty()) return null
        val cursor = a.app.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null, null, null
        ) ?: return null
        var best: Match? = null
        var bestScore = 0
        cursor.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: continue
                val number = it.getString(1) ?: continue
                val s = score(name.lowercase(), q)
                if (s > bestScore) {
                    bestScore = s
                    best = Match(name, number)
                }
            }
        }
        return best
    }

    private fun score(name: String, q: String): Int {
        if (name == q) return 100
        if (name.startsWith(q)) return 80
        val parts = name.split(" ")
        if (parts.any { it == q }) return 70
        if (name.contains(q)) return 50
        val tolerance = maxOf(1, q.length / 4)
        if (parts.any { levenshtein(it, q) <= tolerance }) return 40
        return 0
    }
}

object Apps {
    class App(val label: String, val pkg: String)

    fun list(ctx: Context): List<App> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0).map {
            App(it.loadLabel(pm).toString(), it.activityInfo.packageName)
        }
    }

    fun find(ctx: Context, spoken: String): String? {
        val q = spoken.lowercase().filter { it.isLetterOrDigit() }
        if (q.isEmpty()) return null
        var best: String? = null
        var bestScore = 0
        for (app in list(ctx)) {
            val l = app.label.lowercase().filter { it.isLetterOrDigit() }
            val score = when {
                l == q -> 100
                l.startsWith(q) -> 80
                q.length >= 3 && l.contains(q) -> 60
                l.length >= 4 && q.contains(l) -> 50
                levenshtein(l, q) <= maxOf(1, q.length / 4) -> 40
                else -> 0
            }
            if (score > bestScore) {
                bestScore = score
                best = app.pkg
            }
        }
        return best
    }
}

// ===================================================================== calls & messages

object CallControlSkill : Skill {
    private val answerRe = Regex("^(?:answer|accept|pick up)(?: the| this| my)?(?: call| phone)?$")
    private val endRe = Regex(
        "^(?:hang up|hang up the call|end call|end the call|end this call|reject call|reject the call|decline call|decline the call|cut the call|disconnect the call)$"
    )

    @Suppress("DEPRECATION")
    override fun handle(q: String, a: AssistantContext): Reply? {
        val need = "I need permission to manage calls. You can allow it in the Nova app."
        return when {
            answerRe.matches(q) -> {
                if (!a.granted(Manifest.permission.ANSWER_PHONE_CALLS)) Reply(need)
                else {
                    a.app.getSystemService(TelecomManager::class.java).acceptRingingCall()
                    Reply("Answering.")
                }
            }
            endRe.matches(q) -> {
                if (!a.granted(Manifest.permission.ANSWER_PHONE_CALLS)) Reply(need)
                else if (Build.VERSION.SDK_INT >= 28) {
                    a.app.getSystemService(TelecomManager::class.java).endCall()
                    Reply("Call ended.")
                } else Reply("Ending calls isn't supported on this Android version.")
            }
            q.has("speakerphone", "speaker phone") || (q.has("speaker") && q.has("on", "off")) -> {
                val on = !q.has("off", "disable")
                a.app.getSystemService(AudioManager::class.java).isSpeakerphoneOn = on
                Reply(if (on) "Speaker on." else "Speaker off.")
            }
            else -> null
        }
    }
}

object CallSkill : Skill {
    private val re = Regex("^(?:call|phone|dial|ring) (.+)$")

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = re.find(q) ?: return null
        val target = m.groupValues[1].removePrefix("to ").trim()
        val digits = target.filter { it.isDigit() }
        val number: String
        val label: String
        if (digits.length >= 3 && target.all { it.isDigit() || it == ' ' }) {
            number = digits
            label = "that number"
        } else {
            if (!a.granted(Manifest.permission.READ_CONTACTS)) {
                return Reply("I need contacts permission to find $target. You can allow it in the Nova app.")
            }
            val c = Contacts.find(a, target) ?: return Reply("I couldn't find $target in your contacts.")
            number = c.number
            label = c.name
        }
        val canCall = a.granted(Manifest.permission.CALL_PHONE)
        val ok = a.launch(
            Intent(if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
        )
        return Reply(if (ok) "Calling $label." else "I couldn't start the call.")
    }
}

object SmsSkill : Skill {
    private val re = Regex(
        "^(?:send (?:a |an )?(?:text|message|sms)(?: message)? to|text|sms|message) (.+?) (?:saying|that says|and say|say|that|telling them|with message) (.+)$"
    )

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = re.find(q) ?: return null
        val name = m.groupValues[1]
        val body = m.groupValues[2]
        val c = Contacts.find(a, name)
            ?: return Reply(
                if (a.granted(Manifest.permission.READ_CONTACTS)) "I couldn't find $name in your contacts."
                else "I need contacts permission first. You can allow it in the Nova app."
            )
        if (!a.granted(Manifest.permission.SEND_SMS)) {
            return Reply("I need permission to send texts. You can allow it in the Nova app.")
        }
        return Reply("Send to ${c.name}: $body. Should I send it?") { ans ->
            if (isYes(ans)) {
                if (send(a, c.number, body)) Reply("Message sent to ${c.name}.")
                else Reply("Sorry, the message failed to send.")
            } else {
                Reply("Okay, I won't send it.")
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun send(a: AssistantContext, number: String, body: String): Boolean = try {
        val sms = if (Build.VERSION.SDK_INT >= 31) a.app.getSystemService(SmsManager::class.java)
        else SmsManager.getDefault()
        sms.sendMultipartTextMessage(number, null, sms.divideMessage(body), null, null)
        true
    } catch (e: Exception) {
        false
    }
}

object WhatsAppSkill : Skill {
    private val re = Regex(
        "^(?:send (?:a )?)?(?:whatsapp|whats app)(?: message| text)?(?: to)? (.+?)(?: (?:saying|say|that says|that) (.+))?$"
    )

    private fun waNumber(raw: String, countryCode: String): String {
        var d = raw.filter { it.isDigit() }
        if (raw.trim().startsWith("+")) return d
        d = d.trimStart('0')
        return if (d.length <= 10) countryCode + d else d
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = re.find(q) ?: return null
        val name = m.groupValues[1]
        val body = m.groupValues[2]
        val c = Contacts.find(a, name)
            ?: return Reply(
                if (a.granted(Manifest.permission.READ_CONTACTS)) "I couldn't find $name in your contacts."
                else "I need contacts permission first. You can allow it in the Nova app."
            )
        val num = waNumber(c.number, a.prefs.countryCode)
        val url = "https://wa.me/$num" + if (body.isNotEmpty()) "?text=" + Uri.encode(body) else ""
        val inApp = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage("com.whatsapp")
        val ok = a.launch(inApp) || a.launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        return Reply(
            if (!ok) "I couldn't open WhatsApp."
            else if (body.isNotEmpty()) "Opened your chat with ${c.name}. Tap send to deliver the message."
            else "Opened your chat with ${c.name}."
        )
    }
}

// ===================================================================== apps

object OpenAppSkill : Skill {
    private val re = Regex("^(?:open|launch|start|run|go to|visit) (?:the )?(.+?)(?: app| application)?$")
    private val siteRe = Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)*\\.(com|org|net|in|io|co|edu|gov|app|dev|ai)$")

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = re.find(q) ?: return null
        val name = m.groupValues[1]

        val site = name.replace(" dot ", ".").replace(" ", "")
        if (siteRe.matches(site)) {
            val ok = a.launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://$site")))
            return Reply(if (ok) "Opening $site." else "I couldn't open the browser.")
        }

        val pkg = Apps.find(a.app, name) ?: return Reply("I couldn't find an app called $name.")
        val intent = a.app.packageManager.getLaunchIntentForPackage(pkg)
        return if (intent != null && a.launch(intent)) Reply("Opening $name.")
        else Reply("I couldn't open $name.")
    }
}

// ===================================================================== device controls

object DeviceSkill : Skill {
    private var torchOn = false

    private fun open(a: AssistantContext, action: String, say: String): Reply =
        if (a.launch(Intent(action))) Reply(say) else Reply("I couldn't open that setting.")

    private fun setTorch(a: AssistantContext, on: Boolean): Boolean {
        return try {
            val cm = a.app.getSystemService(CameraManager::class.java)
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(id, on)
            torchOn = on
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        val on = q.has("on", "enable", "start", "activate")
        val off = q.has("off", "disable", "stop", "deactivate")
        val switching = on || off || q.has("turn", "switch", "toggle", "settings", "open")

        return when {
            q.has("flashlight", "torch", "flash light") -> {
                val want = when {
                    off -> false
                    on -> true
                    else -> !torchOn
                }
                if (setTorch(a, want)) Reply(if (want) "Flashlight on." else "Flashlight off.")
                else Reply("I couldn't reach the flashlight.")
            }
            q.has("wifi", "wi fi") && switching -> {
                val action = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
                open(a, action, "Opening the Wi-Fi controls. Android only lets you flip that switch yourself.")
            }
            q.has("bluetooth") && switching ->
                open(a, Settings.ACTION_BLUETOOTH_SETTINGS, "Opening Bluetooth settings.")
            q.has("mobile data", "cellular data", "data connection") -> {
                val action = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                else Settings.ACTION_DATA_ROAMING_SETTINGS
                open(a, action, "Opening the internet controls.")
            }
            q.has("airplane mode", "flight mode", "aeroplane mode") ->
                open(a, Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Opening airplane mode settings.")
            q.has("hotspot", "hot spot", "tethering") ->
                open(a, Settings.ACTION_WIRELESS_SETTINGS, "Opening network settings. Hotspot is in there.")
            q.has("location", "gps") && switching ->
                open(a, Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Opening location settings.")
            q.has("battery saver", "power saving", "power saver") ->
                open(a, Settings.ACTION_BATTERY_SAVER_SETTINGS, "Opening battery saver settings.")
            q.has("do not disturb", "dnd", "dont disturb") -> {
                val nm = a.app.getSystemService(NotificationManager::class.java)
                if (!nm.isNotificationPolicyAccessGranted) {
                    a.launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    Reply("I need Do Not Disturb access first. Please allow Nova on the screen I opened.")
                } else {
                    val enable = !off
                    nm.setInterruptionFilter(
                        if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        else NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                    Reply(if (enable) "Do Not Disturb is on." else "Do Not Disturb is off.")
                }
            }
            else -> null
        }
    }
}

object VolumeSkill : Skill {
    private val setRe = Regex("""volume(?: level)?(?: to| at)? (\d+)(?: percent)?""")

    override fun handle(q: String, a: AssistantContext): Reply? {
        val am = a.app.getSystemService(AudioManager::class.java)

        // ringer modes
        val mode = when {
            q.has("silent mode") -> AudioManager.RINGER_MODE_SILENT
            q.has("vibrate mode") -> AudioManager.RINGER_MODE_VIBRATE
            q.has("normal mode", "general mode", "ring mode", "ringer mode") -> AudioManager.RINGER_MODE_NORMAL
            else -> -1
        }
        if (mode >= 0) {
            return try {
                am.ringerMode = mode
                Reply(
                    when (mode) {
                        AudioManager.RINGER_MODE_SILENT -> "Silent mode on."
                        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate mode on."
                        else -> "Ringer back to normal."
                    }
                )
            } catch (e: SecurityException) {
                a.launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                Reply("I need Do Not Disturb access to change that. Please allow Nova on the screen I opened.")
            }
        }

        if (!q.has("volume", "mute", "unmute", "louder", "quieter", "softer")) return null

        val stream = AudioManager.STREAM_MUSIC
        val max = am.getStreamMaxVolume(stream)

        setRe.find(q)?.let {
            val n = it.groupValues[1].toInt()
            val pct = if (!q.has("percent") && n <= 10) n * 10 else n.coerceIn(0, 100)
            am.setStreamVolume(stream, (pct * max / 100.0).roundToInt(), AudioManager.FLAG_SHOW_UI)
            return Reply("Volume set to $pct percent.")
        }
        return when {
            q.has("unmute") -> {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
                Reply("Unmuted.")
            }
            q.has("mute") -> {
                am.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                Reply("Muted.")
            }
            q.has("max", "maximum", "full") -> {
                am.setStreamVolume(stream, max, AudioManager.FLAG_SHOW_UI)
                Reply("Volume at maximum.")
            }
            q.has("min", "minimum", "lowest") -> {
                am.setStreamVolume(stream, 1, AudioManager.FLAG_SHOW_UI)
                Reply("Volume at minimum.")
            }
            q.has("up", "increase", "raise", "louder", "higher") -> {
                repeat(2) { am.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI) }
                Reply("Volume up.")
            }
            q.has("down", "decrease", "lower", "reduce", "quieter", "softer") -> {
                repeat(2) { am.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI) }
                Reply("Volume down.")
            }
            else -> {
                val cur = am.getStreamVolume(stream)
                Reply("Volume is at ${(cur * 100.0 / max).roundToInt()} percent.")
            }
        }
    }
}

object BrightnessSkill : Skill {
    private val pctRe = Regex("""(\d+)(?: percent)?""")

    override fun handle(q: String, a: AssistantContext): Reply? {
        if (!q.has("brightness", "brighter", "dimmer")) return null
        if (!Settings.System.canWrite(a.app)) {
            a.launch(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${a.app.packageName}"))
            )
            return Reply("I need permission to change system settings. Please allow Nova on the screen I opened.")
        }
        val cr = a.app.contentResolver
        if (q.has("auto", "automatic", "adaptive")) {
            Settings.System.putInt(
                cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            )
            return Reply("Automatic brightness on.")
        }
        val cur = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
        val pct = pctRe.find(q)?.groupValues?.get(1)?.toInt()?.coerceIn(1, 100)
        val target = when {
            pct != null -> pct * 255 / 100
            q.has("max", "maximum", "full", "brightest") -> 255
            q.has("min", "minimum", "lowest", "dimmest") -> 8
            q.has("up", "increase", "raise", "brighter", "higher") -> cur + 50
            q.has("down", "decrease", "lower", "reduce", "dimmer") -> cur - 50
            else -> return Reply("Brightness is at ${cur * 100 / 255} percent.")
        }.coerceIn(1, 255)
        Settings.System.putInt(
            cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, target)
        return Reply("Brightness set to ${target * 100 / 255} percent.")
    }
}

object SystemSkill : Skill {
    private fun gb(bytes: Long) = Fmt.num(Math.round(bytes / 1_073_741_824.0 * 10) / 10.0)

    override fun handle(q: String, a: AssistantContext): Reply? {
        return when {
            q.has("battery") && q.has(
                "level", "percentage", "percent", "charge", "charging", "how much", "whats", "what is",
                "check", "status", "left", "remaining"
            ) -> battery(a)
            q.has("ram") || (q.has("memory") && !q.has("storage")) -> {
                val mi = ActivityManager.MemoryInfo()
                a.app.getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
                Reply("${gb(mi.availMem)} gigabytes of memory are free out of ${gb(mi.totalMem)}.")
            }
            q.has("storage", "disk space", "free space", "space left") -> {
                val fs = StatFs(Environment.getDataDirectory().path)
                Reply("${gb(fs.availableBytes)} gigabytes free out of ${gb(fs.totalBytes)}.")
            }
            q.has("internet", "online", "connected", "connection") &&
                q.has("am i", "do i have", "is my", "is there", "check") -> {
                Reply(connection(a))
            }
            q.has("phone model", "what phone", "which phone", "android version", "what android") ->
                Reply("This is a ${Build.MANUFACTURER} ${Build.MODEL} running Android ${Build.VERSION.RELEASE}.")
            else -> null
        }
    }

    private fun battery(a: AssistantContext): Reply {
        val i = a.app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (level < 0) return Reply("I couldn't read the battery.")
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return Reply("Battery is at ${level * 100 / scale} percent" + if (charging) " and charging." else ".")
    }

    private fun connection(a: AssistantContext): String {
        val cm = a.app.getSystemService(ConnectivityManager::class.java)
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            ?: return "You're offline right now."
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "You're online over Wi-Fi."
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "You're online over mobile data."
            else -> "You're online."
        }
    }
}

// ===================================================================== media, camera, maps, web

object MediaSkill : Skill {
    private val controlRe = Regex(
        "^(pause|resume|play|stop|next|previous|skip|replay)(?: the| this)?(?: music| song| track| video| audio| playback)?$"
    )
    private val playRe = Regex("^play (.+?)(?: on (?:youtube|you tube))?$")
    private val filler = setOf("music", "some music", "a song", "songs", "a track", "something", "audio")

    private fun key(a: AssistantContext, code: Int) {
        val am = a.app.getSystemService(AudioManager::class.java)
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = controlRe.find(q)
        val code: Int? = when {
            m != null -> when (m.groupValues[1]) {
                "pause", "stop" -> KeyEvent.KEYCODE_MEDIA_PAUSE
                "resume", "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
                "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
                else -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            }
            q.has("next song", "next track", "play next song", "skip song") -> KeyEvent.KEYCODE_MEDIA_NEXT
            q.has("previous song", "previous track", "last song", "play previous song") ->
                KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> null
        }
        if (code != null) {
            key(a, code)
            return Reply("Okay.")
        }

        val p = playRe.find(q) ?: return null
        val query = p.groupValues[1]
        if (query in filler) {
            key(a, KeyEvent.KEYCODE_MEDIA_PLAY)
            return Reply("Playing.")
        }
        val ok = a.launch(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query)))
        )
        return Reply(if (ok) "Searching YouTube for $query. Tap a result to play it." else "I couldn't open YouTube.")
    }
}

object CameraSkill : Skill {
    override fun handle(q: String, a: AssistantContext): Reply? {
        val action = q.has("take", "click", "capture", "open", "start", "launch")
        return when {
            q.has("selfie") && action -> {
                val i = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).putExtra("android.intent.extras.CAMERA_FACING", 1)
                if (a.launch(i)) Reply("Opening the camera. Tap the shutter when you're ready.")
                else Reply("I couldn't open the camera.")
            }
            q.has("video") && q.has("record", "shoot", "take", "start") -> {
                if (a.launch(Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA))) Reply("Opening video mode.")
                else Reply("I couldn't open the camera.")
            }
            (q.has("photo", "picture", "pic", "camera")) && action && !q.has("gallery") -> {
                if (a.launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) Reply("Opening the camera.")
                else Reply("I couldn't open the camera.")
            }
            else -> null
        }
    }
}

object MapsSkill : Skill {
    private val navRe = Regex(
        "^(?:navigate to|navigation to|directions to|take me to|route to|drive to|how do i get to|how to reach|how to get to) (.+)$"
    )
    private val nearRe = Regex("(?:near me|nearby|nearest|closest|around me|near here)")
    private val verbRe = Regex("^(?:find|search|show|locate|where is|where are|look for)(?: me)?(?: the| a| an)? ")

    override fun handle(q: String, a: AssistantContext): Reply? {
        navRe.find(q)?.let {
            val dest = it.groupValues[1]
            val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(dest)))
            val ok = a.launch(nav) || a.launch(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(dest))))
            return Reply(if (ok) "Starting directions to $dest." else "I couldn't open a maps app.")
        }
        if (nearRe.containsMatchIn(q)) {
            val place = q.replace(nearRe, "").replace(verbRe, "").trim()
            if (place.isEmpty()) return null
            val ok = a.launch(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))))
            return Reply(if (ok) "Showing $place on the map." else "I couldn't open a maps app.")
        }
        return null
    }
}

object WebSkill : Skill {
    private val re = Regex(
        "^(?:search(?: the web| the internet| online)?(?: for)?|google|look up|lookup|duckduckgo|bing|search for) (.+)$"
    )

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m = re.find(q) ?: return null
        return Replies.search(a, m.groupValues[1])
    }
}
