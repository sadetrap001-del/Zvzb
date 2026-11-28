package com.example.redstudio

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.lang.ref.WeakReference
import java.util.concurrent.Executors

/**
 * Harici ekranda çalışan konsol modu.
 * Gamepad: D-Pad / sol çubuk = gezin, A = başlat, B = geri, Y = oyunlar/tüm uygulamalar.
 */
class LauncherActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PREFER_REFRESH = "prefer_refresh"
    }

    private val io = Executors.newSingleThreadExecutor()
    private lateinit var adapter: GameAdapter
    private lateinit var grid: RecyclerView
    private lateinit var layoutManager: GridLayoutManager
    private lateinit var modeText: TextView
    private lateinit var filterText: TextView
    private lateinit var lastInput: TextView
    private var gamesOnly = true

    private val gamepad = GamepadInput { handleKey(it) }

    /** Activity.getDisplay() yalnızca Android 11+; eski sürümler için windowManager kullan. */
    @Suppress("DEPRECATION")
    private val currentDisplay: android.view.Display
        get() = if (android.os.Build.VERSION.SDK_INT >= 30) display!! else windowManager.defaultDisplay

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (id == currentDisplay.displayId) updateModeText()
        }
        override fun onDisplayRemoved(id: Int) {
            if (id == currentDisplay.displayId) finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launcher)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        goImmersive()
        applyBestDisplayMode()

        modeText = findViewById(R.id.modeText)
        filterText = findViewById(R.id.filterText)
        lastInput = findViewById(R.id.lastInput)
        findViewById<TextClock>(R.id.clock).format24Hour = "HH:mm"

        grid = findViewById(R.id.grid)
        adapter = GameAdapter { launchGame(it) }
        layoutManager = GridLayoutManager(this, spanCount())
        grid.adapter = adapter
        grid.layoutManager = layoutManager
        grid.itemAnimator = null

        getSystemService(DisplayManager::class.java)
            .registerDisplayListener(displayListener, null)

        InputBridge.target = WeakReference(this)
        getSystemService(android.hardware.input.InputManager::class.java)
            .registerInputDeviceListener(padListener, null)
        refreshPad()
        updateModeText()
        loadApps()
    }

    private val padListener = object : android.hardware.input.InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(id: Int) = refreshPad()
        override fun onInputDeviceRemoved(id: Int) = refreshPad()
        override fun onInputDeviceChanged(id: Int) = refreshPad()
    }

    private fun refreshPad() {
        val bridge = if (GamepadAccessibilityService.isEnabled(this)) "köprü açık" else "köprü kapalı"
        findViewById<TextView>(R.id.padStatus).text = GamepadInfo.describe(this) + "  •  " + bridge
    }

    override fun onResume() {
        super.onResume()
        InputBridge.target = WeakReference(this)
    }

    override fun onPause() {
        gamepad.release()
        super.onPause()
    }

    override fun onDestroy() {
        if (InputBridge.target?.get() === this) InputBridge.target = null
        getSystemService(android.hardware.input.InputManager::class.java)
            .unregisterInputDeviceListener(padListener)
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
        io.shutdown()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    // ---------- Girdi ----------

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode in GamepadInput.NAV_KEYS) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                showInput(event.keyCode, event.device?.name, forwarded = false)
                handleKey(event.keyCode)
            }
            return true   // Android'in kendi odak gezintisini engelle
        }
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            finish(); return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (gamepad.onMotion(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    /** Telefon ekranındaki MainActivity'den iletilen girdi de buraya gelir. */
    fun showInput(keyCode: Int, device: String?, forwarded: Boolean) {
        val name = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        lastInput.text = getString(
            if (forwarded) R.string.forwarded_input else R.string.last_input,
            name, device ?: "?"
        )
    }

    fun handleKey(keyCode: Int): Boolean {
        val span = layoutManager.spanCount
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> move(-1)
            KeyEvent.KEYCODE_DPAD_RIGHT -> move(1)
            KeyEvent.KEYCODE_DPAD_UP -> move(-span)
            KeyEvent.KEYCODE_DPAD_DOWN -> move(span)
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_BUTTON_START -> launchGame(adapter.selected)
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> finish()
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_SELECT -> {
                gamesOnly = !gamesOnly; loadApps()
            }
            else -> return false
        }
        return true
    }

    private fun move(delta: Int) {
        val count = adapter.itemCount
        if (count == 0) return
        val target = (adapter.selected + delta).coerceIn(0, count - 1)
        adapter.select(target)
        grid.smoothScrollToPosition(target)
    }

    // ---------- Görüntü modu (4K) ----------

    private fun applyBestDisplayMode() {
        val d = currentDisplay
        val preferRefresh = intent.getBooleanExtra(EXTRA_PREFER_REFRESH, false)
        val mode = DisplayHelper.bestMode(d, preferRefresh)
        window.attributes = window.attributes.also { it.preferredDisplayModeId = mode.modeId }
    }

    private fun updateModeText() {
        modeText.text = DisplayHelper.describe(currentDisplay.mode)
    }

    private fun spanCount(): Int {
        val widthDp = resources.configuration.screenWidthDp
        return (widthDp / 200).coerceIn(3, 8)
    }

    private fun goImmersive() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // ---------- Uygulama listesi ----------

    private fun loadApps() {
        filterText.text = getString(if (gamesOnly) R.string.filter_games else R.string.filter_all)
        io.execute {
            var list = GameRepository.load(this, gamesOnly)
            if (list.isEmpty() && gamesOnly) list = GameRepository.load(this, false)
            runOnUiThread {
                adapter.submit(list)
                grid.scrollToPosition(0)
                findViewById<View>(R.id.empty).visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    // ---------- Oyunu harici ekranda başlat ----------

    private fun launchGame(position: Int) {
        val app = adapter.items.getOrNull(position) ?: return
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

        val options = ActivityOptions.makeBasic()
        options.launchDisplayId = currentDisplay.displayId

        try {
            startActivity(intent, options.toBundle())
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.launch_failed, app.label), Toast.LENGTH_LONG).show()
        }
    }
}
