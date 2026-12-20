package com.example.nova

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** The setup and settings screen. It is built in code so the project stays small. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var statusLine: TextView
    private lateinit var heardLine: TextView
    private lateinit var replyLine: TextView
    private lateinit var modelStatus: TextView
    private lateinit var modelButton: Button
    private lateinit var progress: ProgressBar
    private lateinit var tidyStatus: TextView
    private val permRows = LinkedHashMap<String, TextView>()
    private var downloading = false

    private val hubListener: (AssistantState) -> Unit = { s -> runOnUiThread { showState(s) } }

    private val runtimePermissions: Array<String>
        get() {
            val list = arrayListOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.ANSWER_PHONE_CALLS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_CALENDAR
            )
            if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
            return list.toTypedArray()
        }

    // ------------------------------------------------------------------ small UI helpers

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float = 14f, color: Int = Color.parseColor("#33414D"), bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(label(title.uppercase(), 12f, Color.parseColor("#0B7A6A"), true).apply {
            letterSpacing = 0.08f
            setPadding(0, dp(22), 0, dp(4))
        })
    }

    private fun button(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun toggle(text: String, initial: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        this.text = text
        textSize = 15f
        isChecked = initial
        setPadding(0, dp(8), 0, dp(8))
        setOnCheckedChangeListener { _, on -> onChange(on) }
    }

    private fun field(hint: String, value: String, buttonText: String = "Save", onSave: (String) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val edit = EditText(this).apply {
            this.hint = hint
            setText(value)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val save = Button(this).apply {
            text = buttonText
            isAllCaps = false
            setOnClickListener {
                onSave(edit.text.toString())
                if (buttonText == "Save") toast("Saved") else edit.setText("")
            }
        }
        row.addView(edit)
        row.addView(save)
        return row
    }

    private fun permissionRow(parent: LinearLayout, key: String, title: String, onClick: () -> Unit) {
        val status = label("", 13f)
        permRows[key] = status
        parent.addView(button(title, onClick))
        parent.addView(status)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast("This phone has no screen for that setting.")
        }
    }

    // ------------------------------------------------------------------ build screen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        VoiceCleanup.tidyIfDue(this) // background, and at most every few hours

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(40))
        }
        setContentView(ScrollView(this).apply { addView(col) })

        col.addView(label("Nova", 32f, Color.parseColor("#101820"), true))
        col.addView(label("Private voice assistant. Listening and thinking happen on this phone.", 14f))

        // live status
        statusLine = label("READY", 12f, Color.parseColor("#0B7A6A"), true).apply { setPadding(0, dp(18), 0, 0) }
        heardLine = label("", 20f, Color.parseColor("#101820"))
        replyLine = label("", 15f)
        col.addView(statusLine)
        col.addView(heardLine)
        col.addView(replyLine)

        col.addView(button("Talk to Nova") { talk() })
        col.addView(field("Or type a command, e.g. set a timer for 5 minutes", "", "Send") { text ->
            if (text.isNotBlank()) AssistantService.start(this, AssistantService.ACTION_TEXT, text)
        })

        // Dragon launcher and Shield
        section(col, "Dragon launcher and Shield")
        permissionRow(col, "home", "Make Dragon my home screen") {
            open(Intent(Settings.ACTION_HOME_SETTINGS))
        }
        col.addView(button("Open Dragon Shield (scan an app before installing)") {
            open(Intent(this, com.example.nova.shield.ShieldActivity::class.java))
        })

        // 1. voice model
        section(col, "1. Voice model")
        modelStatus = label("")
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        modelButton = button("Download voice model (about 40 MB, one time)") { downloadModel() }
        col.addView(modelStatus)
        col.addView(progress)
        col.addView(modelButton)

        // 2. permissions
        section(col, "2. Permissions")
        col.addView(label("Each one is optional. Nova only asks for what the commands you want need.", 13f))
        permissionRow(col, "runtime", "Allow microphone, phone, contacts, SMS, calendar") {
            requestPermissions(runtimePermissions, 1)
        }
        permissionRow(col, "overlay", "Allow display over other apps (needed to open apps by voice)") {
            open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        permissionRow(col, "battery", "Stop battery optimisation for Nova (keeps wake phrase alive)") {
            open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        permissionRow(col, "write", "Allow changing brightness") {
            open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
        }
        permissionRow(col, "dnd", "Allow Do Not Disturb and ringer control") {
            open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        permissionRow(col, "access", "Screen control by voice (Accessibility)") {
            open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        permissionRow(col, "listener", "Read my notifications aloud") {
            open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        permissionRow(col, "assistant", "Make Nova my default assistant (power-button hold)") {
            open(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
        }

        // 3. wake phrase
        section(col, "3. Hands-free")
        col.addView(toggle("Listen for the wake phrase", prefs.wakeEnabled) { on -> setWake(on) }.also { wakeSwitch = it })
        col.addView(label("Wake phrase", 13f))
        col.addView(field("hey nova", prefs.wakePhrase) { prefs.wakePhrase = it })
        col.addView(toggle("Start again after the phone restarts", prefs.startOnBoot) { prefs.startOnBoot = it })
        col.addView(toggle("Beep when I should speak", prefs.beep) { prefs.beep = it })

        // 4. online
        section(col, "4. Online lookups (optional)")
        col.addView(label("Off by default. When on, weather and \"who is\" questions send only the place or topic you asked about to Open-Meteo or Wikipedia. Nothing else ever leaves the phone.", 13f))
        col.addView(toggle("Allow online lookups", prefs.onlineEnabled) { prefs.onlineEnabled = it })
        col.addView(label("Home city for weather", 13f))
        col.addView(field("e.g. Mumbai", prefs.homeCity) { prefs.homeCity = it })
        col.addView(label("Country code for WhatsApp numbers (India is 91)", 13f))
        col.addView(field("91", prefs.countryCode) { prefs.countryCode = it })

        // 5. tidy up
        section(col, "5. Tidy up")
        col.addView(label("Nova never saves your voice or what it heard. It listens in memory and forgets. What can pile up is leftovers: a half-finished voice-model download, reminders that never rang, and old downloads from Dragon Shield. Tidy-up clears those by itself every few hours. It never touches the voice model, your notes, your lists or reminders still to come.", 13f))
        col.addView(toggle("Tidy up automatically", prefs.autoCleanup) { prefs.autoCleanup = it })
        col.addView(button("Tidy up now") { tidyNow() })
        tidyStatus = label("", 13f)
        col.addView(tidyStatus)

        // 6. smart understanding
        section(col, "6. Smart understanding")
        col.addView(label("A small model (about 3 MB) that lives inside the app helps Nova work out what you mean when you say things in your own words, like \"give mom a ring\" or \"it's too dark\". It only picks something Nova can already do, and it asks \"Did you mean ...?\" when it is not sure. It never calls, texts or saves anything without a yes. It works offline and does not store or send what you say.", 13f))
        col.addView(toggle("Understand my own words", prefs.smartUnderstanding) { prefs.smartUnderstanding = it })

        // examples
        section(col, "Things you can say")
        col.addView(label(EXAMPLES, 14f))
    }

    private var wakeSwitch: Switch? = null

    private fun setWake(on: Boolean) {
        if (!on) {
            prefs.wakeEnabled = false // the service notices and stops by itself
            return
        }
        when {
            !granted(Manifest.permission.RECORD_AUDIO) -> {
                wakeSwitch?.isChecked = false
                toast("Allow the microphone first.")
                requestPermissions(runtimePermissions, 1)
            }
            !ModelManager.installed(this) -> {
                wakeSwitch?.isChecked = false
                toast("Download the voice model first.")
            }
            else -> AssistantService.start(this, AssistantService.ACTION_WAKE_ON)
        }
    }

    private fun talk() {
        when {
            !granted(Manifest.permission.RECORD_AUDIO) -> requestPermissions(runtimePermissions, 1)
            !ModelManager.installed(this) -> toast("Download the voice model first.")
            else -> AssistantService.start(this, AssistantService.ACTION_LISTEN)
        }
    }

    private fun downloading(on: Boolean) {
        downloading = on
        progress.visibility = if (on) View.VISIBLE else View.GONE
        modelButton.isEnabled = !on
        refresh()
    }

    private fun downloadModel() {
        if (downloading) return
        downloading(true)
        Thread {
            try {
                ModelManager.download(this) { p -> runOnUiThread { progress.progress = p } }
                runOnUiThread { toast("Voice model ready.") }
            } catch (e: Exception) {
                runOnUiThread { toast("Download failed: ${e.message ?: "check your internet"}") }
            } finally {
                runOnUiThread { downloading(false) }
            }
        }.start()
    }

    private fun tidyNow() {
        tidyStatus.text = "Tidying up…"
        Thread {
            val result = try {
                VoiceCleanup.tidyNow(this).summary()
            } catch (e: Exception) {
                "Couldn't tidy up: ${e.message ?: "unknown error"}"
            }
            runOnUiThread { tidyStatus.text = result }
        }.start()
    }

    // ------------------------------------------------------------------ state

    private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun showState(s: AssistantState) {
        statusLine.text = when (s.phase) {
            Phase.WAKE -> "WAITING FOR \"${prefs.wakePhrase.uppercase()}\""
            Phase.LISTENING -> "LISTENING…"
            Phase.THINKING -> "THINKING…"
            Phase.SPEAKING -> "NOVA"
            Phase.IDLE -> "READY"
        }
        heardLine.text = s.heard
        replyLine.text = s.reply
    }

    private fun mark(key: String, ok: Boolean, okText: String, todo: String) {
        permRows[key]?.apply {
            text = if (ok) "✓ $okText" else todo
            setTextColor(Color.parseColor(if (ok) "#0B7A6A" else "#8A5A00"))
        }
    }

    private fun refresh() {
        modelStatus.text = when {
            downloading -> "Downloading…"
            ModelManager.installed(this) -> "✓ Installed. Nova can listen without internet."
            else -> "Not installed yet. Needs internet once."
        }
        modelButton.visibility = if (ModelManager.installed(this) && !downloading) View.GONE else View.VISIBLE

        val allRuntime = runtimePermissions.all { granted(it) }
        mark(
            "runtime", allRuntime, "All allowed",
            if (granted(Manifest.permission.RECORD_AUDIO)) "Microphone allowed. Some phone permissions still missing." else "Needed for any voice command."
        )
        val overlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)
        mark("overlay", overlay, "Allowed", "Not allowed. Opening apps from the background may be blocked.")
        val battery = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        mark("battery", battery, "Unrestricted", "Restricted. The wake phrase may stop after a while.")
        mark("write", Settings.System.canWrite(this), "Allowed", "Needed for brightness commands.")
        mark(
            "dnd", getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
            "Allowed", "Needed for silent mode and Do Not Disturb."
        )
        mark("access", NovaAccessibilityService.instance != null, "On", "Off. Needed for back, home, scroll, tap and type commands.")
        mark("listener", NovaNotificationListener.instance != null, "On", "Off. Needed to read or clear notifications.")
        val assist = try {
            Settings.Secure.getString(contentResolver, "assistant")?.contains(packageName) == true
        } catch (e: Exception) {
            false
        }
        mark("assistant", assist, "Nova is your default assistant", "Not set. Choose Nova under \"Digital assistant app\".")
        val dragonIsHome = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName == packageName
        mark("home", dragonIsHome, "Dragon is your home screen", "Not set. Tap to choose Dragon as your Home app.")
        wakeSwitch?.let { if (it.isChecked != prefs.wakeEnabled) it.isChecked = prefs.wakeEnabled }
    }

    override fun onStart() {
        super.onStart()
        StateHub.add(hubListener)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onStop() {
        StateHub.remove(hubListener)
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    companion object {
        private val EXAMPLES = """
Calls and messages
• Call Mom
• Text Rahul saying I'll be late
• WhatsApp Priya saying happy birthday
• Answer the call / Hang up

Time
• Set an alarm for 6:30 am
• Set a timer for 10 minutes
• Remind me to take medicine at 9 pm
• What are my reminders
• Add meeting with Sam tomorrow at 4 pm
• What's on my calendar today

Notes and lists
• Take a note buy gift for dad
• Read my notes
• Add milk and eggs to my shopping list
• What's on my to-do list

Phone controls
• Turn on the flashlight
• Volume up / set volume to 60 percent
• Brightness to 40 percent
• Silent mode / Do not disturb on
• Open WhatsApp
• Battery level / storage left / am I online
• Open Wi-Fi settings, Bluetooth settings

Screen control
• Go back / go home / recent apps
• Scroll down / swipe left
• Tap Settings / type hello
• Read the screen
• Take a screenshot / lock the phone
• Read my notifications / clear notifications

Media and places
• Pause / next song / play Arijit Singh
• Take a selfie / open the camera
• Navigate to Connaught Place
• Find a petrol pump near me

Safety
• Open Dragon Shield
• Scan the link I copied

Everyday
• What time is it / what's the date
• 15 percent of 2400 / 12 times 7
• Convert 5 kilometres to miles
• Tell me a joke / flip a coin
• Search the web for cricket scores
• Weather in Delhi (needs online lookups)
""".trimIndent()
    }
}
