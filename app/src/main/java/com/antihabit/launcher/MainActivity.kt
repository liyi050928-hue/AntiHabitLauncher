package com.antihabit.launcher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.ui.LauncherScreen
import com.antihabit.launcher.ui.LauncherViewModel
import com.antihabit.launcher.ui.theme.AntiHabitTheme

/**
 * 作为 HOME Activity 运行的主界面。
 *
 * - 拦截返回键：默认桌面上误触返回不应该退出
 * - 动态注册 ACTION_SCREEN_OFF：息屏瞬间洗牌
 *   （Android 8+ 不允许在 manifest 中静态注册该广播）
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private var screenOffReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        onBackPressedDispatcher.addCallback(this) {
            // 故意吞掉返回事件，防止在桌面误触退出
        }

        registerScreenOffReceiver()

        setContent {
            AntiHabitTheme {
                LauncherScreen(
                    viewModel = viewModel,
                    onLaunchApp = ::launchApp,
                    onRequestDefaultHome = ::requestDefaultHome,
                    onOpenHomeSettings = ::openHomeSettings
                )
            }
        }
    }

    private fun registerScreenOffReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    viewModel.shuffleNow()
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(receiver, filter)
        }
        screenOffReceiver = receiver
    }

    /** 精确启动应用入口；不在前台时也能正常拉起（NEW_TASK）。 */
    private fun launchApp(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(entry.packageName, entry.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        runCatching { startActivity(intent) }
    }

    /** Android 10+ 直接请求 HOME role；更老的系统跳到主屏幕设置页。 */
    private fun requestDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                startActivity(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        openHomeSettings()
    }

    private fun openHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS)
        runCatching { startActivity(intent) }
            .onFailure {
                runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
    }

    override fun onDestroy() {
        screenOffReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        screenOffReceiver = null
        super.onDestroy()
    }
}
