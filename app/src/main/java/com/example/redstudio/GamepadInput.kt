package com.example.redstudio

import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs

/**
 * Birçok gamepad (Xbox, PS, jenerik Bluetooth) D-Pad'i tuş olarak değil
 * HAT ekseni olarak gönderir. Bu sınıf HAT + sol analog çubuğu
 * D-Pad tuş kodlarına çevirir; basılı tutunca tekrar eder.
 */
class GamepadInput(private val onKey: (Int) -> Unit) {

    private val handler = Handler(Looper.getMainLooper())
    private var heldKey = 0
    private val repeat = object : Runnable {
        override fun run() {
            if (heldKey != 0) {
                onKey(heldKey)
                handler.postDelayed(this, 150)
            }
        }
    }

    fun onMotion(event: MotionEvent): Boolean {
        val fromPad = event.isFromSource(InputDevice.SOURCE_JOYSTICK) ||
            event.isFromSource(InputDevice.SOURCE_GAMEPAD)
        if (!fromPad || event.actionMasked != MotionEvent.ACTION_MOVE) return false

        var x = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        var y = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        if (abs(x) < DEAD && abs(y) < DEAD) {
            x = event.getAxisValue(MotionEvent.AXIS_X)
            y = event.getAxisValue(MotionEvent.AXIS_Y)
        }

        val key = when {
            abs(x) < DEAD && abs(y) < DEAD -> 0
            abs(x) > abs(y) -> if (x > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            else -> if (y > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
        }

        if (key != heldKey) {
            handler.removeCallbacks(repeat)
            heldKey = key
            if (key != 0) {
                onKey(key)
                handler.postDelayed(repeat, 400)
            }
        }
        return true
    }

    fun release() {
        heldKey = 0
        handler.removeCallbacks(repeat)
    }

    companion object {
        private const val DEAD = 0.5f

        /** Konsol arayüzünün kullandığı tuşlar (telefonun ses/güç tuşları hariç). */
        val NAV_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_ESCAPE,
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT,
        )
    }
}

/** Bağlı gamepad'leri listeler (algılanıyor mu diye görmek için). */
object GamepadInfo {
    fun describe(context: android.content.Context): String {
        val im = context.getSystemService(android.hardware.input.InputManager::class.java)
        val pads = im.inputDeviceIds.toList().mapNotNull { id -> InputDevice.getDevice(id) }.filter { d ->
            val s = d.sources
            (s and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (s and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        }
        return if (pads.isEmpty()) "⚠ Gamepad algılanmadı"
        else "🎮 Bağlı: " + pads.joinToString { it.name }
    }
}

/** Telefon ekranına düşen gamepad girdisini harici ekrandaki konsola iletmek için. */
object InputBridge {
    var target: java.lang.ref.WeakReference<LauncherActivity>? = null
    val launcher: LauncherActivity? get() = target?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
}
