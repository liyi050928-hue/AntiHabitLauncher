package com.antihabit.launcher.data

import android.content.Context

/**
 * SharedPreferences 封装：标记集合、洗牌间隔、冷静期开关、桌面布局。
 */
class LauncherPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 被标记为「高成瘾」的应用 key 集合（packageName/activityName）。 */
    var markedKeys: Set<String>
        get() = prefs.getStringSet(KEY_MARKED, emptySet()).orEmpty().toSet()
        set(value) = prefs.edit().putStringSet(KEY_MARKED, HashSet(value)).apply()

    /** 自动洗牌间隔，单位分钟。 */
    var intervalMinutes: Int
        get() = prefs.getInt(KEY_INTERVAL, DEFAULT_INTERVAL_MINUTES)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value).apply()

    /** 是否在打开高成瘾应用前弹 5 秒冷静期。 */
    var cooldownEnabled: Boolean
        get() = prefs.getBoolean(KEY_COOLDOWN, true)
        set(value) = prefs.edit().putBoolean(KEY_COOLDOWN, value).apply()

    /** 当前桌面布局的 JSON 快照。 */
    var layoutJson: String?
        get() = prefs.getString(KEY_LAYOUT, null)
        set(value) = prefs.edit().putString(KEY_LAYOUT, value).apply()

    /** 小部件当前展示的应用顺序（key 以换行分隔）。 */
    var widgetOrder: List<String>
        get() = prefs.getString(KEY_WIDGET_ORDER, null)
            ?.lineSequence()
            ?.filter { it.isNotBlank() }
            ?.toList()
            .orEmpty()
        set(value) = prefs.edit()
            .putString(KEY_WIDGET_ORDER, value.joinToString("\n"))
            .apply()

    /** 上一次洗牌的时间戳（毫秒），用于解锁时判断是否需要补洗牌。 */
    var lastShuffleAt: Long
        get() = prefs.getLong(KEY_LAST_SHUFFLE, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SHUFFLE, value).apply()

    companion object {
        private const val PREFS_NAME = "anti_habit_launcher"
        private const val KEY_MARKED = "marked_keys"
        private const val KEY_INTERVAL = "interval_minutes"
        private const val KEY_COOLDOWN = "cooldown_enabled"
        private const val KEY_LAYOUT = "layout_json"
        private const val KEY_WIDGET_ORDER = "widget_order"
        private const val KEY_LAST_SHUFFLE = "last_shuffle_at"

        val INTERVAL_OPTIONS = listOf(1, 5, 15, 30)
        const val DEFAULT_INTERVAL_MINUTES = 5
        const val COOLDOWN_SECONDS = 5
    }
}
