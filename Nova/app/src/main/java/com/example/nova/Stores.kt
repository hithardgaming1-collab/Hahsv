package com.example.nova

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/** Notes, shopping list, to-do list. Stored privately on the phone. */
class ListStore(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("nova_lists", Context.MODE_PRIVATE)

    fun get(name: String): List<String> {
        val arr = JSONArray(sp.getString(name, "[]"))
        return (0 until arr.length()).map { arr.getString(it) }
    }

    private fun save(name: String, items: List<String>) {
        sp.edit().putString(name, JSONArray(items).toString()).apply()
    }

    fun add(name: String, item: String) = save(name, get(name) + item)

    /** Removes the first item that contains [item]. */
    fun remove(name: String, item: String): Boolean {
        val items = get(name).toMutableList()
        val idx = items.indexOfFirst { it.lowercase().contains(item.lowercase()) }
        if (idx < 0) return false
        items.removeAt(idx)
        save(name, items)
        return true
    }

    fun clear(name: String) = save(name, emptyList())
    fun clearAll() = sp.edit().clear().apply()
}

data class Reminder(val id: Int, val at: Long, val text: String)

/** Reminders are saved locally and fired by AlarmManager, so they work offline and survive reboots. */
class ReminderStore(private val ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("nova_reminders", Context.MODE_PRIVATE)

    fun all(): List<Reminder> {
        val arr = JSONArray(sp.getString("items", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Reminder(o.getInt("id"), o.getLong("at"), o.getString("text"))
        }.sortedBy { it.at }
    }

    private fun save(items: List<Reminder>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("at", it.at).put("text", it.text))
        }
        sp.edit().putString("items", arr.toString()).apply()
    }

    fun add(at: Long, text: String): Reminder {
        val id = sp.getInt("next", 1)
        sp.edit().putInt("next", id + 1).apply()
        val r = Reminder(id, at, text)
        save(all() + r)
        schedule(r)
        return r
    }

    fun remove(id: Int) {
        save(all().filter { it.id != id })
        cancel(id)
    }

    fun clear() {
        all().forEach { cancel(it.id) }
        save(emptyList())
    }

    fun rescheduleAll() {
        val now = System.currentTimeMillis()
        all().forEach { if (it.at > now) schedule(it) }
    }

    private fun pending(id: Int, text: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).putExtra("id", id).putExtra("text", text)
        return PendingIntent.getBroadcast(
            ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun schedule(r: Reminder) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(r.id, r.text)
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
        }
    }

    private fun cancel(id: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pending(id, ""))
    }
}
