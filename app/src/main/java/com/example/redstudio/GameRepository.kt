package com.example.redstudio

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable

data class GameApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable,
    val isGame: Boolean,
)

/** Yüklü uygulamaları okur ve oyunları ayırır. */
object GameRepository {

    @Suppress("DEPRECATION")
    fun load(context: Context, gamesOnly: Boolean): List<GameApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return pm.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { ri ->
                val ai = ri.activityInfo.applicationInfo
                val isGame = ai.category == ApplicationInfo.CATEGORY_GAME ||
                    (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                GameApp(
                    label = ri.loadLabel(pm).toString(),
                    packageName = ri.activityInfo.packageName,
                    activityName = ri.activityInfo.name,
                    // TV banner'ı varsa onu, yoksa normal ikonu kullan
                    icon = pm.getApplicationBanner(ai) ?: ri.loadIcon(pm),
                    isGame = isGame,
                )
            }
            .filter { !gamesOnly || it.isGame }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
