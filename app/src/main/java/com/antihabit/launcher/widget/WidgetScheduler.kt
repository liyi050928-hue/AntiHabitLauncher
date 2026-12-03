package com.antihabit.launcher.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.antihabit.launcher.data.LauncherPreferences

/**
 * 用 AlarmManager 周期性触发小部件洗牌。
 *
 * 说明：Android 8+ 不允许静态注册 ACTION_SCREEN_OFF，因此无法在息屏瞬间精确触发；
 * 这里采用「周期闹钟 + 解锁补洗牌」的组合。Doze 会延迟非精确闹钟，
 * 解锁时若发现距上次洗牌已超过一个间隔，会立即补一次。
 */
object WidgetScheduler {

    const val ACTION_ALARM = "com.antihabit.launcher.action.WIDGET_ALARM"
    private const val REQUEST_CODE = 201

    fun schedule(context: Context) {
        val prefs = LauncherPreferences(context)
        val intervalMillis = prefs.intervalMinutes.coerceAtLeast(1) * 60_000L

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = alarmPendingIntent(context)

        alarmManager.cancel(pendingIntent)
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + intervalMillis,
            intervalMillis,
            pendingIntent
        )
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetAlarmReceiver::class.java)
            .setAction(ACTION_ALARM)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
