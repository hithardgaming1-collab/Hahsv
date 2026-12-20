package com.example.nova

import android.content.Context

/** All settings live in a private SharedPreferences file on the phone. Nothing is synced anywhere. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("nova_prefs", Context.MODE_PRIVATE)

    var wakeEnabled: Boolean
        get() = sp.getBoolean("wake", false)
        set(v) { sp.edit().putBoolean("wake", v).apply() }

    var wakePhrase: String
        get() = sp.getString("phrase", "hey nova") ?: "hey nova"
        set(v) { sp.edit().putString("phrase", v.trim().lowercase().ifEmpty { "hey nova" }).apply() }

    var speechRate: Float
        get() = sp.getFloat("rate", 1.0f)
        set(v) { sp.edit().putFloat("rate", v.coerceIn(0.5f, 2.0f)).apply() }

    /** Weather and Wikipedia need the internet, so they are OFF until you switch them on. */
    var onlineEnabled: Boolean
        get() = sp.getBoolean("online", false)
        set(v) { sp.edit().putBoolean("online", v).apply() }

    var homeCity: String
        get() = sp.getString("city", "") ?: ""
        set(v) { sp.edit().putString("city", v.trim()).apply() }

    /** Used to build WhatsApp numbers for contacts saved without a country code. */
    var countryCode: String
        get() = sp.getString("cc", "91") ?: "91"
        set(v) { sp.edit().putString("cc", v.filter { it.isDigit() }.ifEmpty { "91" }).apply() }

    var startOnBoot: Boolean
        get() = sp.getBoolean("boot", true)
        set(v) { sp.edit().putBoolean("boot", v).apply() }

    var beep: Boolean
        get() = sp.getBoolean("beep", true)
        set(v) { sp.edit().putBoolean("beep", v).apply() }

    /** Automatic tidy-up of Nova's leftover files (see VoiceCleanup). On unless you switch it off. */
    var autoCleanup: Boolean
        get() = sp.getBoolean("autoclean", true)
        set(v) { sp.edit().putBoolean("autoclean", v).apply() }

    /** When the last tidy-up finished, so automatic runs are spaced out. */
    var lastCleanup: Long
        get() = sp.getLong("lastclean", 0L)
        set(v) { sp.edit().putLong("lastclean", v).apply() }

    /** Lets Nova's small on-device model work out commands the skills did not recognise (see Brain). On by default. */
    var smartUnderstanding: Boolean
        get() = sp.getBoolean("smart", true)
        set(v) { sp.edit().putBoolean("smart", v).apply() }
}
