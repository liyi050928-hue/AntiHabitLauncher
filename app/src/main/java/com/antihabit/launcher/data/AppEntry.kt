package com.antihabit.launcher.data

/**
 * 一个可从桌面启动的应用。
 * ```
 * packageName/activityName ``` 构成全局唯一的 key，用于持久化标记与布局。
 */
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String
) {
    val key: String
        get() = "$packageName/$activityName"
}
