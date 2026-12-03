package com.antihabit.launcher.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 重启后闹钟会被清空，这里重新注册并刷新小部件。 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        WidgetScheduler.schedule(context)

        val pendingResult = goAsync()
        Thread {
            try {
                WidgetUpdater.refresh(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
