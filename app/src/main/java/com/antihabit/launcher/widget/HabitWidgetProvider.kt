package com.antihabit.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * 4x4 随机小部件。
 * - 添加到桌面 / 尺寸变化时洗牌并刷新
 * - 小部件右上角洗牌按钮发送 ACTION_SHUFFLE
 */
class HabitWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WidgetUpdater.ACTION_SHUFFLE) {
            runAsync(context) { WidgetUpdater.shuffleAndRender(context) }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        runAsync(context) { WidgetUpdater.shuffleAndRender(context) }
    }

    /** 用户拖动改变尺寸时，保持当前顺序切换到对应的 1×1 / 2×2 / 4×4 布局。 */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        runAsync(context) { WidgetUpdater.refresh(context) }
    }

    private fun runAsync(context: Context, block: () -> Unit) {
        val pendingResult = goAsync()
        Thread {
            try {
                block()
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
