package com.example.nova.launcher

import android.content.Context

/** Launcher settings, saved privately on the phone. */
class LauncherPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("dragon_launcher", Context.MODE_PRIVATE)

    /** Apps pinned to the dock, in order. Each entry is a component name like "com.app/com.app.Main". */
    var pinned: List<String>
        get() = (sp.getString("pinned", "") ?: "").split('\n').filter { it.isNotBlank() }
        set(v) { sp.edit().putString("pinned", v.joinToString("\n")).apply() }

    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("hidden", HashSet(v)).apply() }

    /** True once the dock has been filled with phone, messages, browser and camera. */
    var seeded: Boolean
        get() = sp.getBoolean("seeded", false)
        set(v) { sp.edit().putBoolean("seeded", v).apply() }

    var columns: Int
        get() = sp.getInt("columns", 4).coerceIn(3, 6)
        set(v) { sp.edit().putInt("columns", v.coerceIn(3, 6)).apply() }

    var labels: Boolean
        get() = sp.getBoolean("labels", true)
        set(v) { sp.edit().putBoolean("labels", v).apply() }

    /** Lite mode switches off every animation. */
    var lite: Boolean
        get() = sp.getBoolean("lite", false)
        set(v) { sp.edit().putBoolean("lite", v).apply() }
}
