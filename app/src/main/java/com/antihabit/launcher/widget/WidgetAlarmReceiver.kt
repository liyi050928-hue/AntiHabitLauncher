package com.antihabit.launcher.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 周期闹钟到点：洗牌并刷新小部件。 */
class WidgetAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetScheduler.ACTION_ALARM) return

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
