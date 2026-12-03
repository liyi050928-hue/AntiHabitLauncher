package com.antihabit.launcher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import com.antihabit.launcher.R
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.AppRepository
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.ui.manage.ManageActivity

/**
 * 小部件渲染与洗牌的核心逻辑。
 *
 * 自适应尺寸：
 * - 1×1（<100dp）：透明背景 + 方形轮廓，应用图标在轮廓内；点击后选择应用
 * - 2×2 / 3×3（<200dp）：2×2 共 4 个应用
 * - 4×4（>=200dp）：4×3 共 12 个应用
 *
 * 标记数超过 12 时，每次洗牌随机挑选 12 个。
 */
object WidgetUpdater {

    const val MAX_SLOTS = 12
    private const val COMPACT_SLOTS = 4

    const val ACTION_SHUFFLE = "com.antihabit.launcher.action.SHUFFLE_WIDGET"
    const val EXTRA_PACKAGE = "extra_package"
    const val EXTRA_ACTIVITY = "extra_activity"
    const val EXTRA_LABEL = "extra_label"

    private const val BUCKET_SMALL = 0
    private const val BUCKET_COMPACT = 1
    private const val BUCKET_LARGE = 2

    private val CELL_IDS = intArrayOf(
        R.id.cell_0, R.id.cell_1, R.id.cell_2, R.id.cell_3,
        R.id.cell_4, R.id.cell_5, R.id.cell_6, R.id.cell_7,
        R.id.cell_8, R.id.cell_9, R.id.cell_10, R.id.cell_11
    )

    private val ICON_IDS = intArrayOf(
        R.id.icon_0, R.id.icon_1, R.id.icon_2, R.id.icon_3,
        R.id.icon_4, R.id.icon_5, R.id.icon_6, R.id.icon_7,
        R.id.icon_8, R.id.icon_9, R.id.icon_10, R.id.icon_11
    )

    private val LABEL_IDS = intArrayOf(
        R.id.label_0, R.id.label_1, R.id.label_2, R.id.label_3,
        R.id.label_4, R.id.label_5, R.id.label_6, R.id.label_7,
        R.id.label_8, R.id.label_9, R.id.label_10, R.id.label_11
    )

    /** 真正洗牌：随机挑选并打乱，然后更新所有小部件。 */
    fun shuffleAndRender(context: Context) {
        val prefs = LauncherPreferences(context)
        val apps = AppRepository(context).loadLaunchableApps()
        val markedKeys = prefs.markedKeys
        val markedApps = apps.filter { it.key in markedKeys }.shuffled()
        val shown = markedApps.take(MAX_SLOTS)

        prefs.widgetOrder = shown.map { it.key }
        prefs.lastShuffleAt = System.currentTimeMillis()

        render(context, shown, markedApps.size)
    }

    /**
     * 保持现有顺序刷新（标记变化、开机、尺寸变化等场景）：
     * 去掉已取消标记/已卸载的项，把新标记的应用随机补到末尾。
     */
    fun refresh(context: Context) {
        val prefs = LauncherPreferences(context)
        val apps = AppRepository(context).loadLaunchableApps()
        val byKey = apps.associateBy { it.key }
        val markedKeys = prefs.markedKeys

        val ordered = prefs.widgetOrder
            .mapNotNull { byKey[it] }
            .filter { it.key in markedKeys }
            .distinctBy { it.key }
            .take(MAX_SLOTS)

        val shownKeys = ordered.map { it.key }.toSet()
        val newcomers = apps
            .filter { it.key in markedKeys && it.key !in shownKeys }
            .shuffled()

        val finalList = (ordered + newcomers).take(MAX_SLOTS)
        prefs.widgetOrder = finalList.map { it.key }

        render(context, finalList, markedKeys.size)
    }

    private fun render(context: Context, shown: List<AppEntry>, markedCount: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, HabitWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return

        val packageManager = context.packageManager
        val icons: List<Bitmap?> = shown.map { app ->
            runCatching {
                packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96)
            }.getOrNull()
        }

        ids.forEach { widgetId ->
            val options = manager.getAppWidgetOptions(widgetId)
            val views = buildRemoteViews(context, widgetId, options, shown, icons, markedCount)
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun buildRemoteViews(
        context: Context,
        widgetId: Int,
        options: Bundle,
        shown: List<AppEntry>,
        icons: List<Bitmap?>,
        markedCount: Int
    ): RemoteViews {
        return when (bucketFor(options)) {
            BUCKET_SMALL -> buildFolder(context, widgetId, shown, icons, markedCount)
            BUCKET_COMPACT -> buildCompact(context, widgetId, shown, icons)
            else -> buildLarge(context, widgetId, shown, icons, markedCount)
        }
    }

    private fun bucketFor(options: Bundle): Int {
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 250)
        return when {
            width < 100 || height < 100 -> BUCKET_SMALL
            width < 200 || height < 200 -> BUCKET_COMPACT
            else -> BUCKET_LARGE
        }
    }

    /** 1×1：透明背景 + 方形轮廓，最多 4 个应用图标显示在轮廓内。 */
    private fun buildFolder(
        context: Context,
        widgetId: Int,
        shown: List<AppEntry>,
        icons: List<Bitmap?>,
        markedCount: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_habit_folder)

        val previewIds = intArrayOf(
            R.id.mini_icon_0,
            R.id.mini_icon_1,
            R.id.mini_icon_2,
            R.id.mini_icon_3
        )
        previewIds.forEachIndexed { index, id ->
            if (index < shown.size) {
                val icon = icons.getOrNull(index)
                if (icon != null) {
                    views.setImageViewBitmap(id, icon)
                } else {
                    views.setImageViewResource(id, R.mipmap.ic_launcher)
                }
                views.setViewVisibility(id, View.VISIBLE)
            } else {
                views.setViewVisibility(id, View.GONE)
            }
        }

        val clickIntent = if (markedCount == 0) {
            managePendingIntent(context)
        } else {
            folderPendingIntent(context, widgetId)
        }
        views.setOnClickPendingIntent(R.id.widget_folder_root, clickIntent)
        return views
    }

    private fun buildCompact(
        context: Context,
        widgetId: Int,
        shown: List<AppEntry>,
        icons: List<Bitmap?>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_habit_compact)

        if (shown.isEmpty()) {
            views.setViewVisibility(R.id.cell_0, View.VISIBLE)
            views.setImageViewResource(R.id.icon_0, R.mipmap.ic_launcher)
            views.setTextViewText(R.id.label_0, "管理")
            views.setOnClickPendingIntent(R.id.cell_0, managePendingIntent(context))
            for (index in 1 until COMPACT_SLOTS) {
                views.setViewVisibility(CELL_IDS[index], View.GONE)
            }
            return views
        }

        for (index in 0 until COMPACT_SLOTS) {
            if (index < shown.size) {
                bindCell(views, index, shown[index], icons.getOrNull(index), context, widgetId)
            } else {
                views.setViewVisibility(CELL_IDS[index], View.GONE)
            }
        }
        return views
    }

    private fun buildLarge(
        context: Context,
        widgetId: Int,
        shown: List<AppEntry>,
        icons: List<Bitmap?>,
        markedCount: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_habit)
        views.setTextViewText(R.id.widget_title, titleFor(shown.size, markedCount))
        views.setOnClickPendingIntent(R.id.widget_shuffle, shufflePendingIntent(context))

        if (shown.isEmpty()) {
            views.setViewVisibility(R.id.widget_grid, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_empty, managePendingIntent(context))
            return views
        }

        views.setViewVisibility(R.id.widget_grid, View.VISIBLE)
        views.setViewVisibility(R.id.widget_empty, View.GONE)

        for (index in 0 until MAX_SLOTS) {
            if (index < shown.size) {
                bindCell(views, index, shown[index], icons.getOrNull(index), context, widgetId)
            } else {
                views.setViewVisibility(CELL_IDS[index], View.GONE)
            }
        }
        return views
    }

    private fun bindCell(
        views: RemoteViews,
        index: Int,
        app: AppEntry,
        icon: Bitmap?,
        context: Context,
        widgetId: Int
    ) {
        views.setViewVisibility(CELL_IDS[index], View.VISIBLE)
        views.setTextViewText(LABEL_IDS[index], app.label)
        if (icon != null) {
            views.setImageViewBitmap(ICON_IDS[index], icon)
        } else {
            views.setImageViewResource(ICON_IDS[index], R.drawable.ic_launcher_foreground)
        }
        views.setOnClickPendingIntent(
            CELL_IDS[index],
            cooldownPendingIntent(context, app, widgetId, index)
        )
    }

    private fun titleFor(shownCount: Int, markedCount: Int): String = when {
        markedCount == 0 -> "AntiHabit"
        markedCount > MAX_SLOTS -> "AntiHabit · $shownCount/$markedCount"
        else -> "AntiHabit · $markedCount"
    }

    private fun cooldownPendingIntent(
        context: Context,
        app: AppEntry,
        widgetId: Int,
        index: Int
    ): PendingIntent {
        val intent = Intent(context, CooldownActivity::class.java).apply {
            // data 保证每个组件/格子的 PendingIntent 相互独立，避免 extras 被覆盖
            data = Uri.parse("antihabit://cooldown/$widgetId/$index")
            putExtra(EXTRA_PACKAGE, app.packageName)
            putExtra(EXTRA_ACTIVITY, app.activityName)
            putExtra(EXTRA_LABEL, app.label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            1000 + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun folderPendingIntent(context: Context, widgetId: Int): PendingIntent {
        val intent = Intent(context, WidgetFolderActivity::class.java).apply {
            data = Uri.parse("antihabit://folder/$widgetId")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            950,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun shufflePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, HabitWidgetProvider::class.java)
            .setAction(ACTION_SHUFFLE)
        return PendingIntent.getBroadcast(
            context,
            777,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun managePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ManageActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            900,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
