package com.antihabit.launcher.data

import org.json.JSONArray
import org.json.JSONObject

/** 文件夹内的应用引用（不带 label，label 在运行时从已安装列表补全）。 */
data class AppRef(
    val packageName: String,
    val activityName: String
) {
    val key: String
        get() = "$packageName/$activityName"
}

/**
 * 桌面网格项：普通应用图标或虚拟文件夹。
 */
sealed interface DesktopItem {
    val id: String

    data class AppItem(
        val packageName: String,
        val activityName: String
    ) : DesktopItem {
        override val id: String
            get() = "$packageName/$activityName"
    }

    data class FolderItem(
        override val id: String,
        val name: String,
        val apps: List<AppRef>
    ) : DesktopItem
}

fun serializeLayout(items: List<DesktopItem>): String {
    val array = JSONArray()
    for (item in items) {
        val obj = JSONObject()
        when (item) {
            is DesktopItem.AppItem -> {
                obj.put("type", "app")
                obj.put("pkg", item.packageName)
                obj.put("act", item.activityName)
            }

            is DesktopItem.FolderItem -> {
                obj.put("type", "folder")
                obj.put("id", item.id)
                obj.put("name", item.name)
                val apps = JSONArray()
                for (app in item.apps) {
                    apps.put(
                        JSONObject()
                            .put("pkg", app.packageName)
                            .put("act", app.activityName)
                    )
                }
                obj.put("apps", apps)
            }
        }
        array.put(obj)
    }
    return array.toString()
}

fun deserializeLayout(json: String): List<DesktopItem> {
    return runCatching {
        val array = JSONArray(json)
        val result = mutableListOf<DesktopItem>()
        for (index in 0 until array.length()) {
            val obj = array.optJSONObject(index) ?: continue
            when (obj.optString("type")) {
                "app" -> {
                    val pkg = obj.optString("pkg")
                    val act = obj.optString("act")
                    if (pkg.isNotEmpty() && act.isNotEmpty()) {
                        result += DesktopItem.AppItem(pkg, act)
                    }
                }

                "folder" -> {
                    val appsArray = obj.optJSONArray("apps") ?: JSONArray()
                    val apps = mutableListOf<AppRef>()
                    for (appIndex in 0 until appsArray.length()) {
                        val appObj = appsArray.optJSONObject(appIndex) ?: continue
                        val pkg = appObj.optString("pkg")
                        val act = appObj.optString("act")
                        if (pkg.isNotEmpty() && act.isNotEmpty()) {
                            apps += AppRef(pkg, act)
                        }
                    }
                    if (apps.isNotEmpty()) {
                        result += DesktopItem.FolderItem(
                            id = obj.optString("id").ifEmpty { "folder-$index" },
                            name = obj.optString("name").ifEmpty { "文件夹" },
                            apps = apps
                        )
                    }
                }
            }
        }
        result
    }.getOrDefault(emptyList())
}
