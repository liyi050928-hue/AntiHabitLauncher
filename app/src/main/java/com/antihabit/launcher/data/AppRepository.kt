package com.antihabit.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Locale

/**
 * 通过 PackageManager 读取所有带 LAUNCHER 入口的应用，并排除本应用自身。
 */
class AppRepository(private val context: Context) {

    fun loadLaunchableApps(): List<AppEntry> {
        val packageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        return resolved
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                if (activityInfo.packageName == selfPackage) return@mapNotNull null
                AppEntry(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = info.loadLabel(packageManager)?.toString()
                        ?: activityInfo.loadLabel(packageManager).toString()
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
}
