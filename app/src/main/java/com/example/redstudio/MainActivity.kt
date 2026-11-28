package com.example.redstudio

import android.app.ActivityOptions
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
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

    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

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

        preferRefresh.isChecked = prefs.getBoolean("prefer_refresh", false)
        autoStart.isChecked = prefs.getBoolean("auto_start", true)
        preferRefresh.setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("prefer_refresh", v).apply() }
        autoStart.setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("auto_start", v).apply() }

        startButton.setOnClickListener { startConsoleMode() }
    }

    override fun onStart() {
        super.onStart()
        getSystemService(DisplayManager::class.java).registerDisplayListener(listener, null)
        refresh()
    }

    override fun onStop() {
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(listener)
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
