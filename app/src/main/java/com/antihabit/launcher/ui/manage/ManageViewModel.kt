package com.antihabit.launcher.ui.manage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.AppRepository
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.widget.WidgetScheduler
import com.antihabit.launcher.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 小部件管理页状态：应用列表、标记集合、洗牌间隔、冷静期开关。
 */
class ManageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val preferences = LauncherPreferences(application)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _markedKeys = MutableStateFlow<Set<String>>(emptySet())
    val markedKeys: StateFlow<Set<String>> = _markedKeys.asStateFlow()

    private val _intervalMinutes = MutableStateFlow(preferences.intervalMinutes)
    val intervalMinutes: StateFlow<Int> = _intervalMinutes.asStateFlow()

    private val _cooldownEnabled = MutableStateFlow(preferences.cooldownEnabled)
    val cooldownEnabled: StateFlow<Boolean> = _cooldownEnabled.asStateFlow()

    init {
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

            withContext(Dispatchers.IO) {
                WidgetScheduler.schedule(getApplication())
                WidgetUpdater.refresh(getApplication())
            }
        }
    }

    fun toggleMarked(key: String) {
        val updated = if (key in _markedKeys.value) {
            _markedKeys.value - key
        } else {
            _markedKeys.value + key
        }
        _markedKeys.value = updated
        preferences.markedKeys = updated

        viewModelScope.launch(Dispatchers.IO) {
            WidgetUpdater.refresh(getApplication())
        }
    }

    fun setInterval(minutes: Int) {
        if (minutes !in LauncherPreferences.INTERVAL_OPTIONS) return
        _intervalMinutes.value = minutes
        preferences.intervalMinutes = minutes
        WidgetScheduler.schedule(getApplication())
    }

    fun setCooldownEnabled(enabled: Boolean) {
        _cooldownEnabled.value = enabled
        preferences.cooldownEnabled = enabled
    }

    fun shuffleNow() {
        viewModelScope.launch(Dispatchers.IO) {
            WidgetUpdater.shuffleAndRender(getApplication())
        }
    }
}
