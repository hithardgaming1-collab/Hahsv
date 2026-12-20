package com.example.nova.shield

import android.content.Context
import com.example.nova.BuildConfig

/** Dragon Shield settings. Kept in the app's private storage; nothing is synced anywhere. */
class ShieldPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("dragon_shield", Context.MODE_PRIVATE)

    /** The key typed into the app. Empty if none was typed. */
    var userKey: String
        get() = sp.getString("vt_key", "") ?: ""
        set(v) { sp.edit().putString("vt_key", v.trim()).apply() }

    /** The key to use: the one typed in the app, else one baked in at build time (GitHub secret VT_API_KEY). */
    val apiKey: String
        get() = userKey.ifBlank { BuildConfig.VT_API_KEY.trim() }

    /** Sending a file to VirusTotal shares it with the security community, so this is opt-in. */
    var alwaysUpload: Boolean
        get() = sp.getBoolean("upload", false)
        set(v) { sp.edit().putBoolean("upload", v).apply() }

    /** The key typed in for one of the extra scanners (see [Scanners]). Empty if none. */
    fun key(scannerId: String): String = sp.getString("key_$scannerId", "") ?: ""

    fun setKey(scannerId: String, value: String) {
        sp.edit().putString("key_$scannerId", value.trim()).apply()
    }

    /** Whether an extra scanner is switched on. On by default, but it still needs a key to run. */
    fun enabled(scannerId: String): Boolean = sp.getBoolean("on_$scannerId", true)

    fun setEnabled(scannerId: String, on: Boolean) {
        sp.edit().putBoolean("on_$scannerId", on).apply()
    }
}
