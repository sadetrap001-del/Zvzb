package com.example.redstudio

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import kotlin.math.roundToInt

/** Harici ekranı bulur ve en iyi görüntü modunu (4K veya en yüksek Hz) seçer. */
object DisplayHelper {

    /** HDMI / DisplayPort / kablosuz ekran gibi ilk harici ekranı döndürür. */
    fun externalDisplay(context: Context): Display? {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).firstOrNull()
            ?: dm.displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
    }

    /**
     * preferRefresh = false → önce çözünürlük (4K varsa 4K), sonra Hz.
     * preferRefresh = true  → önce Hz (ör. 1440p@144), sonra çözünürlük.
     */
    fun bestMode(display: Display, preferRefresh: Boolean): Display.Mode {
        val pixels = { m: Display.Mode -> m.physicalWidth.toLong() * m.physicalHeight }
        val hz = { m: Display.Mode -> m.refreshRate }
        val comparator = if (preferRefresh) {
            compareBy<Display.Mode>(hz).thenBy(pixels)
        } else {
            compareBy<Display.Mode>(pixels).thenBy(hz)
        }
        return display.supportedModes.maxWithOrNull(comparator) ?: display.mode
    }

    fun describe(mode: Display.Mode): String {
        val w = mode.physicalWidth
        val h = mode.physicalHeight
        val label = when {
            w >= 3840 || h >= 2160 -> "4K"
            w >= 2560 || h >= 1440 -> "1440p"
            w >= 1920 || h >= 1080 -> "1080p"
            else -> "${h}p"
        }
        return "$label • ${w}×${h} @ ${mode.refreshRate.roundToInt()} Hz"
    }

    fun describe(display: Display): String {
        val modes = display.supportedModes.joinToString("\n") { "  – " + describe(it) }
        return "${display.name} (id ${display.displayId})\nŞu an: ${describe(display.mode)}\n" +
            "Desteklenen modlar:\n$modes"
    }
}
