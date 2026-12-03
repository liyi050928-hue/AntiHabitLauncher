package com.antihabit.launcher.ui.manage

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.antihabit.launcher.ui.theme.AntiHabitTheme
import com.antihabit.launcher.widget.HabitWidgetProvider

/**
 * 应用主入口：管理被管控的应用、洗牌间隔与冷静期，并可一键请求添加小部件。
 */
class ManageActivity : ComponentActivity() {

    private val viewModel: ManageViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            AntiHabitTheme {
                ManageScreen(
                    viewModel = viewModel,
                    onAddWidget = ::requestAddWidget,
                    onRequestBackgroundPermission = ::requestBackgroundPermission
                )
            }
        }
    }

    private fun requestAddWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, HabitWidgetProvider::class.java)

        val requested = runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)

        val message = if (requested) {
            "已发送添加请求；若桌面没有出现，请长按桌面空白处 → 小组件 → AntiHabit 手动添加"
        } else {
            "当前桌面不支持自动添加：长按桌面空白处 → 小组件 → AntiHabit"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    /** 申请忽略电池优化，降低系统冻结后台定时器的概率。 */
    private fun requestBackgroundPermission() {
        val powerManager = getSystemService(PowerManager::class.java)
        if (powerManager?.isIgnoringBatteryOptimizations(packageName) == true) {
            Toast.makeText(
                this,
                "已允许忽略电池优化；若仍不洗牌，请在 i管家/设置中允许 AntiHabit 自启动和后台高耗电",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
            .onFailure {
                runCatching {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
    }
}
