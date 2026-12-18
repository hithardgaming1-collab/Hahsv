package com.example.nova.launcher

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.ActivityOptions
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import com.example.nova.AssistantService
import com.example.nova.AssistantState
import com.example.nova.MainActivity
import com.example.nova.ModelManager
import com.example.nova.NovaAccessibilityService
import com.example.nova.Palette
import com.example.nova.Phase
import com.example.nova.StateHub
import com.example.nova.shield.ShieldActivity
import kotlin.math.abs

/**
 * Dragon: the home screen. Clock, a dock with four pinned apps and the dragon eye (Nova) in the middle,
 * and an app drawer you open by swiping up. Built from a handful of plain views and canvas drawing, with
 * no widgets, no wallpaper compositing and no background work, so it stays light on a 4 GB phone.
 */
class DragonHome : Activity() {

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val DOCK_SLOTS = 4
    }

    private lateinit var prefs: LauncherPrefs
    private lateinit var launcherApps: LauncherApps
    private lateinit var root: FrameLayout
    private lateinit var glow: EmberGlowView
    private lateinit var home: LinearLayout
    private lateinit var replyLine: TextView
    private lateinit var eye: DragonEyeView
    private val dockCells = ArrayList<AppCellView>()
    private lateinit var drawer: LinearLayout
    private lateinit var search: EditText
    private lateinit var chips: LinearLayout
    private lateinit var grid: GridView
    private lateinit var adapter: AppAdapter
    private lateinit var homeSwipe: SwipeDetector
    private lateinit var drawerSwipe: SwipeDetector
    private lateinit var emptyGestures: GestureDetector

    private val ui = Handler(Looper.getMainLooper())
    private var drawerOpen = false
    private var glowAnim: ObjectAnimator? = null
    private val hideReply = Runnable { replyLine.visibility = View.GONE }

    private val repoListener: () -> Unit = {
        seedPins()
        refreshDock()
        applyFilter(search.text.toString())
    }

    private val hubListener: (AssistantState) -> Unit = { s -> runOnUiThread { onNova(s) } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun roundBg(color: Int, radiusDp: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    // ------------------------------------------------------------------ build

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = LauncherPrefs(this)
        launcherApps = getSystemService(LauncherApps::class.java)

        root = FrameLayout(this)
        setContentView(root)
        root.addView(DragonBackgroundView(this), FrameLayout.LayoutParams(MATCH, MATCH))
        glow = EmberGlowView(this)
        root.addView(glow, FrameLayout.LayoutParams(MATCH, MATCH))

        buildHome()
        buildDrawer()
        buildGestures()

        eye.lite = prefs.lite
        AppRepo.listen(repoListener)
        AppRepo.start(this)
        repoListener() // the list may already be loaded
    }

    private fun buildHome() {
        home = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(36), dp(24), dp(14))
        }
        root.addView(home, FrameLayout.LayoutParams(MATCH, MATCH))

        home.addView(TextClock(this).apply {
            format12Hour = "h:mm"
            format24Hour = "HH:mm"
            textSize = 64f
            setTextColor(Palette.TEXT)
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            includeFontPadding = false
        })
        home.addView(TextClock(this).apply {
            format12Hour = "EEEE, d MMMM"
            format24Hour = "EEEE, d MMMM"
            textSize = 16f
            setTextColor(Palette.EMBER)
        })

        home.addView(View(this), LinearLayout.LayoutParams(MATCH, 0, 1f))

        replyLine = TextView(this).apply {
            textSize = 15f
            setTextColor(Palette.TEXT)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = roundBg(0xCC171A20.toInt(), 14, Palette.CARD_LINE)
            visibility = View.GONE
        }
        home.addView(replyLine, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) })

        val pill = TextView(this).apply {
            text = "Search apps or ask Nova"
            textSize = 15f
            setTextColor(Palette.MUTED)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), 0, dp(18), 0)
            background = roundBg(0xCC171A20.toInt(), 26, Palette.CARD_LINE)
            setOnClickListener { openDrawer(true) }
        }
        home.addView(pill, LinearLayout.LayoutParams(MATCH, dp(52)).apply { bottomMargin = dp(12) })

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundBg(0xCC171A20.toInt(), 28, Palette.CARD_LINE)
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        eye = DragonEyeView(this).apply {
            setOnClickListener { talk() }
            setOnLongClickListener {
                startActivity(Intent(this@DragonHome, MainActivity::class.java))
                true
            }
        }
        for (slot in 0 until DOCK_SLOTS) {
            if (slot == DOCK_SLOTS / 2) dock.addView(eye, LinearLayout.LayoutParams(0, dp(76), 1.4f))
            val cell = AppCellView(this)
            dockCells += cell
            dock.addView(cell, LinearLayout.LayoutParams(0, dp(76), 1f))
        }
        home.addView(dock, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    private fun buildDrawer() {
        adapter = AppAdapter(this).apply { labels = prefs.labels }

        drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Palette.DRAWER)
            setPadding(dp(10), 0, dp(10), 0)
            visibility = View.GONE
        }
        root.addView(drawer, FrameLayout.LayoutParams(MATCH, MATCH))

        val handleBox = FrameLayout(this).apply {
            setOnTouchListener { _, ev ->
                drawerSwipe.feed(ev)
                false
            }
            setOnClickListener { closeDrawer() }
        }
        handleBox.addView(View(this).apply { background = roundBg(Palette.CARD_LINE, 3) }, FrameLayout.LayoutParams(dp(40), dp(5), Gravity.CENTER))
        drawer.addView(handleBox, LinearLayout.LayoutParams(MATCH, dp(30)))

        search = EditText(this).apply {
            hint = "Search apps or ask Nova"
            setHintTextColor(Palette.MUTED)
            setTextColor(Palette.TEXT)
            textSize = 16f
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_GO
            background = roundBg(Palette.CARD, 24, Palette.CARD_LINE)
            setPadding(dp(18), 0, dp(18), 0)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    applyFilter(s?.toString() ?: "")
                }
            })
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    onGo()
                    true
                } else {
                    false
                }
            }
        }
        drawer.addView(search, LinearLayout.LayoutParams(MATCH, dp(48)))

        chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
        }
        chips.addView(chip("Ask Nova") { askNova(search.text.toString().trim()) })
        chips.addView(chip("Search the web") { webSearch(search.text.toString().trim()) })
        drawer.addView(chips, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(8) })

        grid = GridView(this).apply {
            numColumns = prefs.columns
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = 0
            verticalSpacing = 0
            selector = ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            this.adapter = this@DragonHome.adapter
            setOnItemClickListener { _, v, position, _ ->
                this@DragonHome.adapter.items.getOrNull(position)?.let { launch(it, v) }
            }
            setOnItemLongClickListener { _, _, position, _ ->
                this@DragonHome.adapter.items.getOrNull(position)?.let { showAppMenu(it) }
                true
            }
            setOnTouchListener { _, ev ->
                drawerSwipe.feed(ev)
                false
            }
        }
        drawer.addView(grid, LinearLayout.LayoutParams(MATCH, 0, 1f).apply { topMargin = dp(6) })
    }

    private fun chip(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        setTextColor(Palette.TEXT)
        gravity = Gravity.CENTER
        setPadding(dp(16), dp(8), dp(16), dp(8))
        background = roundBg(Palette.CARD_LINE, 18)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) }
    }

    private fun buildGestures() {
        // Swipe up anywhere on the home screen opens the drawer; swipe down pulls down the notifications.
        homeSwipe = SwipeDetector { dy, vx, vy ->
            if (abs(vy) >= 600f && abs(vy) >= abs(vx)) {
                if (dy < -dp(64).toFloat()) {
                    openDrawer(false)
                } else if (dy > dp(64).toFloat()) {
                    NovaAccessibilityService.instance?.global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                }
            }
        }
        // Swipe down inside the drawer (when the list is at the top) closes it.
        drawerSwipe = SwipeDetector { _, vx, vy ->
            if (vy > 1500f && vy > abs(vx) && gridAtTop()) closeDrawer()
        }
        // Empty space on the home screen: double-tap locks, long-press opens the menu.
        emptyGestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                lockScreen()
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                showHomeMenu()
            }
        })
        home.setOnTouchListener { _, ev ->
            emptyGestures.onTouchEvent(ev)
            true
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!drawerOpen) homeSwipe.feed(ev)
        return super.dispatchTouchEvent(ev)
    }

    private fun gridAtTop() = grid.firstVisiblePosition == 0 && (grid.getChildAt(0)?.top ?: 0) >= 0

    // ------------------------------------------------------------------ lifecycle

    override fun onStart() {
        super.onStart()
        StateHub.add(hubListener)
    }

    override fun onResume() {
        super.onResume()
        refreshDock()
        startGlow()
    }

    override fun onPause() {
        stopGlow()
        super.onPause()
    }

    override fun onStop() {
        StateHub.remove(hubListener)
        super.onStop()
    }

    override fun onDestroy() {
        AppRepo.unlisten(repoListener)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Pressing Home while already here: tidy up and go back to the clean home screen.
        closeDrawer(false)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // A launcher never quits. Back only closes the drawer.
        if (drawerOpen) closeDrawer()
    }

    private fun startGlow() {
        if (prefs.lite || glowAnim != null) return
        glowAnim = ObjectAnimator.ofFloat(glow, View.ALPHA, 0.55f, 1f).apply {
            duration = 4200
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun stopGlow() {
        glowAnim?.cancel()
        glowAnim = null
        glow.alpha = 1f
    }

    // ------------------------------------------------------------------ drawer

    private fun openDrawer(focusSearch: Boolean) {
        if (drawerOpen) return
        drawerOpen = true
        drawer.animate().cancel()
        drawer.visibility = View.VISIBLE
        if (prefs.lite) {
            drawer.translationY = 0f
            home.visibility = View.INVISIBLE
            if (focusSearch) focusAndShowKeyboard()
        } else {
            drawer.translationY = root.height.toFloat()
            drawer.animate()
                .translationY(0f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    home.visibility = View.INVISIBLE // nothing underneath needs drawing
                    if (focusSearch) focusAndShowKeyboard()
                }
                .start()
        }
    }

    private fun closeDrawer(animated: Boolean = true) {
        if (!drawerOpen) return
        drawerOpen = false
        hideKeyboard()
        search.setText("")
        home.visibility = View.VISIBLE
        drawer.animate().cancel()
        if (!animated || prefs.lite) {
            drawer.visibility = View.GONE
            drawer.translationY = 0f
        } else {
            drawer.animate()
                .translationY(root.height.toFloat())
                .setDuration(180L)
                .setInterpolator(AccelerateInterpolator())
                .withEndAction { if (!drawerOpen) drawer.visibility = View.GONE }
                .start()
        }
    }

    private fun focusAndShowKeyboard() {
        search.requestFocus()
        getSystemService(InputMethodManager::class.java)?.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
    }

    private fun visibleApps(): List<AppEntry> {
        val hidden = prefs.hidden
        return AppRepo.apps.filter { it.key !in hidden }
    }

    private fun applyFilter(query: String) {
        adapter.items = if (query.isBlank()) visibleApps() else AppSearch.filter(visibleApps(), query) { it.label }
        adapter.notifyDataSetChanged()
        chips.visibility = if (query.isBlank()) View.GONE else View.VISIBLE
        grid.setSelection(0)
    }

    private fun onGo() {
        val query = search.text.toString().trim()
        val first = adapter.items.firstOrNull()
        when {
            first != null -> launch(first, null)
            query.isNotEmpty() -> askNova(query)
        }
    }

    // ------------------------------------------------------------------ launching and menus

    private fun launch(entry: AppEntry, source: View?) {
        try {
            var bounds: Rect? = null
            var options: Bundle? = null
            if (source != null) {
                bounds = Rect().also { source.getGlobalVisibleRect(it) }
                if (!prefs.lite) {
                    options = ActivityOptions.makeScaleUpAnimation(source, 0, 0, source.width, source.height).toBundle()
                }
            }
            launcherApps.startMainActivity(entry.component, entry.user, bounds, options)
            closeDrawer(false)
        } catch (e: Exception) {
            // Some phones refuse LauncherApps unless Dragon is already the default home app. Try the plain way.
            try {
                startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(entry.component)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                )
                closeDrawer(false)
            } catch (e2: Exception) {
                toast("Couldn't open ${entry.label}")
            }
        }
    }

    private fun showAppMenu(e: AppEntry) {
        val pinned = e.key in prefs.pinned
        val items = arrayOf(if (pinned) "Remove from dock" else "Pin to dock", "Hide app", "App info", "Uninstall")
        AlertDialog.Builder(this)
            .setTitle(e.label)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> togglePin(e)
                    1 -> {
                        prefs.hidden = prefs.hidden + e.key
                        applyFilter(search.text.toString())
                        toast("Hidden. Bring it back in Launcher settings.")
                    }
                    2 -> try {
                        launcherApps.startAppDetailsActivity(e.component, e.user, null, null)
                    } catch (ex: Exception) {
                        toast("Couldn't open app info.")
                    }
                    3 -> try {
                        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${e.pkg}")))
                    } catch (ex: Exception) {
                        toast("Couldn't start the uninstall.")
                    }
                }
            }
            .show()
    }

    private fun togglePin(e: AppEntry) {
        val list = prefs.pinned.toMutableList()
        if (e.key in list) {
            list.remove(e.key)
        } else {
            if (list.size >= DOCK_SLOTS) {
                toast("The dock is full. Remove one first.")
                return
            }
            list.add(e.key)
        }
        prefs.pinned = list
        refreshDock()
    }

    private fun refreshDock() {
        val byKey = AppRepo.apps.associateBy { it.key }
        val pins = prefs.pinned.mapNotNull { byKey[it] }.take(DOCK_SLOTS)
        for (i in 0 until DOCK_SLOTS) {
            val cell = dockCells[i]
            val e = pins.getOrNull(i)
            if (e == null) {
                cell.clear()
                cell.setOnClickListener(null)
                cell.setOnLongClickListener(null)
                cell.isClickable = false
                cell.isLongClickable = false
            } else {
                cell.bind(e, false)
                cell.setOnClickListener { launch(e, cell) }
                cell.setOnLongClickListener {
                    showAppMenu(e)
                    true
                }
            }
        }
    }

    /** First run: fill the dock with whatever the phone uses for calls, texts, the web and photos. */
    private fun seedPins() {
        if (prefs.seeded) return
        val apps = AppRepo.apps
        if (apps.isEmpty()) return
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        )
        val picked = ArrayList<String>()
        for (intent in intents) {
            val pkg = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
                ?: continue
            val entry = apps.firstOrNull { it.pkg == pkg && it.key !in picked } ?: continue
            picked += entry.key
        }
        prefs.pinned = picked
        prefs.seeded = true
    }

    // ------------------------------------------------------------------ Nova

    private fun talk() {
        val mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!mic || !ModelManager.installed(this)) {
            toast("Finish Nova's voice setup first.")
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            AssistantService.start(this, AssistantService.ACTION_LISTEN)
        }
    }

    private fun askNova(query: String) {
        if (query.isEmpty()) return
        AssistantService.start(this, AssistantService.ACTION_TEXT, query)
        closeDrawer()
    }

    private fun webSearch(query: String) {
        if (query.isEmpty()) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query))))
            closeDrawer(false)
        } catch (e: Exception) {
            toast("No browser found.")
        }
    }

    private fun onNova(s: AssistantState) {
        eye.setPhase(s.phase)
        val line = s.reply.ifBlank { s.heard }
        ui.removeCallbacks(hideReply)
        if (line.isBlank()) {
            replyLine.visibility = View.GONE
            return
        }
        replyLine.text = line
        replyLine.visibility = View.VISIBLE
        if (s.phase == Phase.IDLE || s.phase == Phase.WAKE) ui.postDelayed(hideReply, 7000)
    }

    private fun lockScreen() {
        if (Build.VERSION.SDK_INT >= 28) {
            NovaAccessibilityService.instance?.global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        }
    }

    // ------------------------------------------------------------------ home menu and settings

    private fun showHomeMenu() {
        val items = arrayOf("Dragon Shield: scan an app", "Nova settings", "Launcher settings")
        AlertDialog.Builder(this)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(this, ShieldActivity::class.java))
                    1 -> startActivity(Intent(this, MainActivity::class.java))
                    2 -> showSettings()
                }
            }
            .show()
    }

    private fun showSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(10), dp(22), dp(6))
        }
        box.addView(Switch(this).apply {
            text = "Show app names"
            isChecked = prefs.labels
            setPadding(0, dp(10), 0, dp(10))
            setOnCheckedChangeListener { _, on ->
                prefs.labels = on
                adapter.labels = on
                adapter.notifyDataSetChanged()
            }
        })
        box.addView(Switch(this).apply {
            text = "Lite mode (no animations)"
            isChecked = prefs.lite
            setPadding(0, dp(10), 0, dp(10))
            setOnCheckedChangeListener { _, on ->
                prefs.lite = on
                eye.lite = on
                if (on) stopGlow() else startGlow()
            }
        })
        val columns = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        columns.addView(TextView(this).apply {
            text = "Columns"
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        })
        for (n in 4..6) {
            columns.addView(Button(this).apply {
                text = n.toString()
                setOnClickListener {
                    prefs.columns = n
                    grid.numColumns = n
                }
            })
        }
        box.addView(columns)
        box.addView(Button(this).apply {
            text = "Hidden apps…"
            isAllCaps = false
            setOnClickListener { showHidden() }
        })
        AlertDialog.Builder(this)
            .setTitle("Launcher settings")
            .setView(box)
            .setPositiveButton("Done", null)
            .show()
    }

    private fun showHidden() {
        val hiddenApps = AppRepo.apps.filter { it.key in prefs.hidden }
        if (hiddenApps.isEmpty()) {
            toast("No hidden apps.")
            return
        }
        val names = hiddenApps.map { it.label }.toTypedArray()
        val stillHidden = BooleanArray(hiddenApps.size) { true }
        AlertDialog.Builder(this)
            .setTitle("Untick to bring back")
            .setMultiChoiceItems(names, stillHidden) { _, index, on -> stillHidden[index] = on }
            .setPositiveButton("Save") { _, _ ->
                val restore = hiddenApps.filterIndexed { i, _ -> !stillHidden[i] }.map { it.key }.toSet()
                prefs.hidden = prefs.hidden - restore
                applyFilter(search.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

/**
 * Tells you how far and how fast a finger moved when it lifted. Written by hand (instead of using
 * GestureDetector.onFling) because that method's signature differs between Android SDK versions.
 */
private class SwipeDetector(private val onSwipe: (dy: Float, vx: Float, vy: Float) -> Unit) {
    private var tracker: VelocityTracker? = null
    private var downY = 0f

    fun feed(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { it.addMovement(ev) }
                downY = ev.y
            }
            MotionEvent.ACTION_MOVE -> tracker?.addMovement(ev)
            MotionEvent.ACTION_UP -> {
                val t = tracker ?: return
                t.addMovement(ev)
                t.computeCurrentVelocity(1000)
                val dy = ev.y - downY
                val vx = t.xVelocity
                val vy = t.yVelocity
                t.recycle()
                tracker = null
                onSwipe(dy, vx, vy)
            }
            MotionEvent.ACTION_CANCEL -> {
                tracker?.recycle()
                tracker = null
            }
        }
    }
}
