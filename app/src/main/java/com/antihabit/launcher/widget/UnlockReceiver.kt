package com.antihabit.launcher.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.antihabit.launcher.data.LauncherPreferences

/**
 * 解锁补洗牌：如果距上次洗牌已超过设定间隔（通常是息屏期间被 Doze 延迟的闹钟），
 * 在用户解锁时立即洗一次，保证下次看到桌面时位置已经变化。
 */
class UnlockReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_USER_PRESENT) return

        val prefs = LauncherPreferences(context)
        val intervalMillis = prefs.intervalMinutes.coerceAtLeast(1) * 60_000L
        if (System.currentTimeMillis() - prefs.lastShuffleAt < intervalMillis) return

        val pendingResult = goAsync()
        Thread {
            try {
                WidgetUpdater.shuffleAndRender(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
