package com.example.redstudio

import android.app.ActivityOptions
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

/** Telefon ekranı: harici ekran durumunu gösterir, konsol modunu başlatır. */
class MainActivity : AppCompatActivity() {

    private lateinit var status: TextView
    private lateinit var startButton: Button
    private lateinit var preferRefresh: SwitchCompat
    private lateinit var autoStart: SwitchCompat

    private lateinit var lastInput: TextView
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    /**
     * Android girdiyi "odaktaki ekrana" gönderir. Telefona dokununca odak telefona geçer
     * ve gamepad tuşları buraya düşer. Konsol açıksa onları harici ekrana iletiyoruz.
     */
    private val gamepad = GamepadInput { key ->
        InputBridge.launcher?.let {
            it.showInput(key, "analog/HAT", forwarded = true)
            it.handleKey(key)
        }
        showLocal(key, "analog/HAT")
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode in GamepadInput.NAV_KEYS) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                showLocal(event.keyCode, event.device?.name)
                val target = InputBridge.launcher
                if (target != null) {
                    target.showInput(event.keyCode, event.device?.name, forwarded = true)
                    target.handleKey(event.keyCode)
                    return true
                }
            } else if (InputBridge.launcher != null) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (InputBridge.launcher != null && gamepad.onMotion(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    private fun showLocal(keyCode: Int, device: String?) {
        val name = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        lastInput.text = getString(R.string.last_input, name, device ?: "?")
    }

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) {
            refresh()
            if (autoStart.isChecked) startConsoleMode()
        }
        override fun onDisplayRemoved(id: Int) = refresh()
        override fun onDisplayChanged(id: Int) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        status = findViewById(R.id.status)
        startButton = findViewById(R.id.startButton)
        preferRefresh = findViewById(R.id.preferRefresh)
        autoStart = findViewById(R.id.autoStart)
        lastInput = findViewById(R.id.lastInput)

        preferRefresh.isChecked = prefs.getBoolean("prefer_refresh", false)
        autoStart.isChecked = prefs.getBoolean("auto_start", true)
        preferRefresh.setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("prefer_refresh", v).apply() }
        autoStart.setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("auto_start", v).apply() }

        startButton.setOnClickListener { startConsoleMode() }
        findViewById<Button>(R.id.bridgeButton).setOnClickListener {
            startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        // Konsol açıkken telefon ekranı kapanmasın; yoksa tuş iletimi durur
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private val padListener = object : android.hardware.input.InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(id: Int) = refreshPad()
        override fun onInputDeviceRemoved(id: Int) = refreshPad()
        override fun onInputDeviceChanged(id: Int) = refreshPad()
    }

    private fun refreshPad() {
        findViewById<TextView>(R.id.padStatus).text = GamepadInfo.describe(this)
        val on = GamepadAccessibilityService.isEnabled(this)
        findViewById<TextView>(R.id.bridgeStatus).text =
            getString(if (on) R.string.bridge_on else R.string.bridge_off)
        findViewById<Button>(R.id.bridgeButton).visibility =
            if (on) android.view.View.GONE else android.view.View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        refreshPad()
    }

    override fun onStart() {
        super.onStart()
        getSystemService(DisplayManager::class.java).registerDisplayListener(listener, null)
        getSystemService(android.hardware.input.InputManager::class.java).registerInputDeviceListener(padListener, null)
        refresh()
    }

    override fun onStop() {
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(listener)
        getSystemService(android.hardware.input.InputManager::class.java).unregisterInputDeviceListener(padListener)
        super.onStop()
    }

    private fun refresh() {
        val ext = DisplayHelper.externalDisplay(this)
        if (ext == null) {
            status.text = getString(R.string.no_display)
            startButton.isEnabled = false
        } else {
            val best = DisplayHelper.bestMode(ext, preferRefresh.isChecked)
            status.text = DisplayHelper.describe(ext) +
                "\n\nSeçilecek mod: " + DisplayHelper.describe(best)
            startButton.isEnabled = true
        }
    }

    private fun startConsoleMode() {
        val ext = DisplayHelper.externalDisplay(this) ?: run {
            Toast.makeText(this, R.string.no_display, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, LauncherActivity::class.java)
            .putExtra(LauncherActivity.EXTRA_PREFER_REFRESH, preferRefresh.isChecked)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(ext.displayId)
        try {
            startActivity(intent, options.toBundle())
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.display_denied, Toast.LENGTH_LONG).show()
        }
    }
}
