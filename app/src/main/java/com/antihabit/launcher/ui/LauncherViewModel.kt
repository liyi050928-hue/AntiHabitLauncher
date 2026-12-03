package com.antihabit.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.AppRepository
import com.antihabit.launcher.data.DesktopItem
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.data.deserializeLayout
import com.antihabit.launcher.data.serializeLayout
import com.antihabit.launcher.shuffle.ShuffleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * 桌面状态持有者：
 * - 已安装应用列表
 * - 「高成瘾」标记集合
 * - 当前桌面布局（应用 + 虚拟文件夹）
 * - 定时洗牌 / 息屏洗牌 / 手动洗牌
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val preferences = LauncherPreferences(application)
    private val random = Random.Default

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _markedKeys = MutableStateFlow<Set<String>>(emptySet())
    val markedKeys: StateFlow<Set<String>> = _markedKeys.asStateFlow()

    private val _layout = MutableStateFlow<List<DesktopItem>>(emptyList())
    val layout: StateFlow<List<DesktopItem>> = _layout.asStateFlow()

    private val _intervalMinutes = MutableStateFlow(preferences.intervalMinutes)
    val intervalMinutes: StateFlow<Int> = _intervalMinutes.asStateFlow()

    private val _cooldownEnabled = MutableStateFlow(preferences.cooldownEnabled)
    val cooldownEnabled: StateFlow<Boolean> = _cooldownEnabled.asStateFlow()

    private var autoShuffleJob: Job? = null

    init {
        loadApps()
        startAutoShuffle()
    }

    private fun loadApps() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.loadLaunchableApps() }
            _apps.value = loaded

            val installedKeys = loaded.map { it.key }.toSet()
            val storedMarked = preferences.markedKeys
            val validMarked = storedMarked.filter { it in installedKeys }.toSet()
            if (validMarked != storedMarked) {
                preferences.markedKeys = validMarked
            }
            _markedKeys.value = validMarked

            restoreLayout(loaded)
        }
    }

    /**
     * 进程重启后恢复上次的布局；过滤已卸载的应用，补上新增应用。
     * 若没有历史布局，则立即生成一份。
     */
    private fun restoreLayout(apps: List<AppEntry>) {
        val entriesByKey = apps.associateBy { it.key }
        val stored = preferences.layoutJson
            ?.let { deserializeLayout(it) }
            .orEmpty()

        val placedKeys = mutableSetOf<String>()
        val restored = mutableListOf<DesktopItem>()

        for (item in stored) {
            when (item) {
                is DesktopItem.AppItem -> {
                    if (item.id in entriesByKey && placedKeys.add(item.id)) {
                        restored += item
                    }
                }

                is DesktopItem.FolderItem -> {
                    val appsInFolder = item.apps
                        .filter { it.key in entriesByKey && it.key !in placedKeys }
                        .distinctBy { it.key }
                    if (appsInFolder.isNotEmpty()) {
                        appsInFolder.forEach { placedKeys += it.key }
                        restored += item.copy(apps = appsInFolder)
                    }
                }
            }
        }

        val missing = apps
            .filter { it.key !in placedKeys }
            .map { DesktopItem.AppItem(it.packageName, it.activityName) }

        _layout.value = if (restored.isEmpty()) {
            ShuffleEngine.shuffle(apps, _markedKeys.value, random)
        } else {
            restored + missing
        }
        persistLayout()
    }

    /** 立即执行一次洗牌（设置页按钮 / 息屏广播 / 定时器都走这里）。 */
    fun shuffleNow() {
        val currentApps = _apps.value
        if (currentApps.isEmpty()) return
        _layout.value = ShuffleEngine.shuffle(currentApps, _markedKeys.value, random)
        persistLayout()
    }

    /** 长按图标：切换高成瘾标记。取消标记时把应用从文件夹里放回桌面。 */
    fun toggleMarked(key: String) {
        val current = _markedKeys.value
        val updated = if (key in current) current - key else current + key
        _markedKeys.value = updated
        preferences.markedKeys = updated

        if (key !in updated) {
            removeFromFolders(key)
        }
        persistLayout()
    }

    private fun removeFromFolders(key: String) {
        val entry = _apps.value.firstOrNull { it.key == key } ?: return
        var removed = false
        val rebuilt = _layout.value.mapNotNull { item ->
            when (item) {
                is DesktopItem.AppItem -> item
                is DesktopItem.FolderItem -> {
                    val remaining = item.apps.filterNot { it.key == key }
                    if (remaining.size != item.apps.size) removed = true
                    if (remaining.isEmpty()) null else item.copy(apps = remaining)
                }
            }
        }
        if (removed) {
            _layout.value = rebuilt + DesktopItem.AppItem(entry.packageName, entry.activityName)
        }
    }

    fun setInterval(minutes: Int) {
        if (minutes !in LauncherPreferences.INTERVAL_OPTIONS) return
        _intervalMinutes.value = minutes
        preferences.intervalMinutes = minutes
        startAutoShuffle()
    }

    fun setCooldownEnabled(enabled: Boolean) {
        _cooldownEnabled.value = enabled
        preferences.cooldownEnabled = enabled
    }

    private fun startAutoShuffle() {
        autoShuffleJob?.cancel()
        autoShuffleJob = viewModelScope.launch {
            while (isActive) {
                delay(_intervalMinutes.value * 60_000L)
                shuffleNow()
            }
        }
    }

    private fun persistLayout() {
        preferences.layoutJson = serializeLayout(_layout.value)
    }
}
