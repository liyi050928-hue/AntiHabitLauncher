package com.antihabit.launcher.widget

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.ui.components.CooldownDialog
import com.antihabit.launcher.ui.theme.AntiHabitTheme

/**
 * 小部件点击后的跳板：
 * - 开启冷静期时，显示 5 秒不可跳过的倒计时，结束后启动目标应用
 * - 关闭冷静期时，直接启动
 *
 * 使用透明主题，对话框背后显示原生桌面。
 */
class CooldownActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val packageName = intent.getStringExtra(WidgetUpdater.EXTRA_PACKAGE)
        val activityName = intent.getStringExtra(WidgetUpdater.EXTRA_ACTIVITY)
        if (packageName.isNullOrEmpty() || activityName.isNullOrEmpty()) {
            finish()
            return
        }
        val label = intent.getStringExtra(WidgetUpdater.EXTRA_LABEL) ?: packageName
        val entry = AppEntry(packageName, activityName, label)

        if (!LauncherPreferences(this).cooldownEnabled) {
            launchTarget(entry)
            finish()
            return
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AntiHabitTheme {
                CooldownDialog(
                    app = entry,
                    totalSeconds = LauncherPreferences.COOLDOWN_SECONDS,
                    onGiveUp = { finish() },
                    onFinished = {
                        launchTarget(entry)
                        finish()
                    }
                )
            }
        }
    }

    private fun launchTarget(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(entry.packageName, entry.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        runCatching { startActivity(intent) }
    }
}
