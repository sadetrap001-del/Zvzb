package com.example.redstudio

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.KeyEvent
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
import java.util.concurrent.Executors

/**
 * Harici ekranda çalışan konsol modu.
 * Gamepad: D-Pad = gezin, A = başlat, B = geri, Y = oyunlar/tüm uygulamalar.
 */
class LauncherActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PREFER_REFRESH = "prefer_refresh"
    }

    private val io = Executors.newSingleThreadExecutor()
    private lateinit var adapter: GameAdapter
    private lateinit var grid: RecyclerView
    private lateinit var modeText: TextView
    private lateinit var filterText: TextView
    private var gamesOnly = true

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {}
        override fun onDisplayChanged(id: Int) {
            if (id == display?.displayId) updateModeText()
        }
        override fun onDisplayRemoved(id: Int) {
            // Kablo çıkarıldı → konsol modunu kapat
            if (id == display?.displayId) finish()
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
        findViewById<TextClock>(R.id.clock).format24Hour = "HH:mm"

        grid = findViewById(R.id.grid)
        adapter = GameAdapter(::launchGame)
        grid.adapter = adapter
        grid.layoutManager = GridLayoutManager(this, spanCount())

        getSystemService(DisplayManager::class.java)
            .registerDisplayListener(displayListener, null)

        updateModeText()
        loadApps()
    }

    override fun onDestroy() {
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
        io.shutdown()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goImmersive()
    }

    // ---------- Görüntü modu (4K) ----------

    private fun applyBestDisplayMode() {
        val d = display ?: return
        val preferRefresh = intent.getBooleanExtra(EXTRA_PREFER_REFRESH, false)
        val mode = DisplayHelper.bestMode(d, preferRefresh)
        window.attributes = window.attributes.also { it.preferredDisplayModeId = mode.modeId }
    }

    private fun updateModeText() {
        display?.let { modeText.text = DisplayHelper.describe(it.mode) }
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
            // Hiç "oyun" etiketli uygulama yoksa hepsini göster
            if (list.isEmpty() && gamesOnly) list = GameRepository.load(this, false)
            runOnUiThread {
                adapter.submit(list)
                findViewById<View>(R.id.empty).visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
                grid.post { grid.getChildAt(0)?.requestFocus() }
            }
        }
    }

    // ---------- Oyunu harici ekranda başlat ----------

    private fun launchGame(app: GameApp) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

        val options = ActivityOptions.makeBasic()
        display?.let { options.launchDisplayId = it.displayId }

        try {
            startActivity(intent, options.toBundle())
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.launch_failed, app.label), Toast.LENGTH_LONG).show()
        }
    }

    // ---------- Gamepad tuşları ----------

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> {
                    currentFocus?.performClick(); return true
                }
                KeyEvent.KEYCODE_BUTTON_B -> {
                    finish(); return true
                }
                KeyEvent.KEYCODE_BUTTON_Y -> {
                    gamesOnly = !gamesOnly; loadApps(); return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
