package com.example.redstudio

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Android gamepad tuşlarını yalnızca odaktaki pencereye gönderir; odak telefonda
 * (ana ekran, başka uygulama) kalınca konsol hiçbir şey almaz.
 * Erişilebilirlik servisi tuşları odaktan bağımsız yakalar ve konsola iletir.
 * Yalnızca konsol açıkken ve yalnızca gamepad/D-Pad tuşlarını yakalar.
 */
class GamepadAccessibilityService : AccessibilityService() {

    private val main = Handler(Looper.getMainLooper())

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val launcher = InputBridge.launcher ?: return false
        if (event.keyCode !in GamepadInput.NAV_KEYS) return false
        if (event.action == KeyEvent.ACTION_DOWN) {
            val code = event.keyCode
            val device = event.device?.name
            main.post {
                launcher.showInput(code, device, forwarded = true)
                launcher.handleKey(code)
            }
        }
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        fun isEnabled(context: Context): Boolean {
            val me = ComponentName(context, GamepadAccessibilityService::class.java).flattenToString()
            val list = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return list.split(':').any { it.equals(me, ignoreCase = true) }
        }
    }
}
