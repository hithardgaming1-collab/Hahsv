package com.example.nova.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: Bitmap
) {
    /** Stable id used for the dock and hidden lists. */
    val key: String get() = component.flattenToString()
    val pkg: String get() = component.packageName
}

/**
 * The list of launchable apps. It is loaded once on a background thread, icons are turned into small
 * bitmaps once, and only changed packages are reloaded when apps are installed or removed.
 */
object AppRepo {
    @Volatile
    var apps: List<AppEntry> = emptyList()
        private set

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private val icons = HashMap<String, Bitmap>() // only touched on the io thread
    private var registered = false

    fun listen(l: () -> Unit) { listeners.add(l) }
    fun unlisten(l: () -> Unit) { listeners.remove(l) }

    /** Call from the main thread. Safe to call again; it just refreshes the list. */
    fun start(ctx: Context) {
        val app = ctx.applicationContext
        if (!registered) {
            registered = true
            app.getSystemService(LauncherApps::class.java).registerCallback(object : LauncherApps.Callback() {
                override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(app, listOf(packageName))
                override fun onPackageAdded(packageName: String, user: UserHandle) = changed(app, listOf(packageName))
                override fun onPackageChanged(packageName: String, user: UserHandle) = changed(app, listOf(packageName))
                override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
                    changed(app, packageNames.toList())
                override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
                    changed(app, packageNames.toList())
            })
        }
        refresh(app)
    }

    fun refresh(app: Context) {
        io.execute { publish(app) }
    }

    private fun changed(app: Context, packages: List<String>) {
        io.execute {
            icons.keys.removeAll { key -> packages.any { key.startsWith("$it/") } }
            publish(app)
        }
    }

    private fun publish(app: Context) {
        val list = build(app)
        apps = list
        main.post { listeners.forEach { it() } }
    }

    private fun toBitmap(d: Drawable, px: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        d.setBounds(0, 0, px, px)
        d.draw(canvas)
        return bmp
    }

    private fun build(app: Context): List<AppEntry> {
        val la = app.getSystemService(LauncherApps::class.java)
        val metrics = app.resources.displayMetrics
        val px = (48 * metrics.density).roundToInt()
        val me = Process.myUserHandle()
        val out = ArrayList<AppEntry>()
        for (user in la.profiles) {
            val work = user != me
            val infos = try {
                la.getActivityList(null, user)
            } catch (e: Exception) {
                continue
            }
            for (info in infos) {
                val comp = info.componentName
                val key = comp.flattenToString() + if (work) "#work" else ""
                val bmp = icons.getOrPut(key) { toBitmap(info.getBadgedIcon(metrics.densityDpi), px) }
                val label = info.label?.toString()?.ifBlank { null } ?: comp.packageName
                out += AppEntry(label, comp, user, bmp)
            }
        }
        out.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        return out
    }
}
