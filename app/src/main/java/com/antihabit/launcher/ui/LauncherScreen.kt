package com.antihabit.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.DesktopItem
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.ui.components.AppIconCell
import com.antihabit.launcher.ui.components.CooldownDialog
import com.antihabit.launcher.ui.components.FolderCell
import com.antihabit.launcher.ui.components.SettingsSheet
import com.antihabit.launcher.ui.components.rememberAppIcon

/**
 * 桌面主界面：
 * - 4 列应用 / 文件夹网格
 * - 长按切换「高成瘾」标记
 * - 点击高成瘾应用进入 5 秒冷静期
 * - 设置抽屉：洗牌间隔、冷静期开关、立即洗牌、设为默认桌面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    onLaunchApp: (AppEntry) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit
) {
    val apps by viewModel.apps.collectAsState()
    val markedKeys by viewModel.markedKeys.collectAsState()
    val layout by viewModel.layout.collectAsState()
    val intervalMinutes by viewModel.intervalMinutes.collectAsState()
    val cooldownEnabled by viewModel.cooldownEnabled.collectAsState()

    val appsByKey = remember(apps) { apps.associateBy { it.key } }

    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAppKey by rememberSaveable { mutableStateOf<String?>(null) }

    val handleAppClick: (AppEntry) -> Unit = { entry ->
        if (entry.key in markedKeys && cooldownEnabled) {
            pendingAppKey = entry.key
        } else {
            onLaunchApp(entry)
        }
    }

    val openFolder = layout
        .filterIsInstance<DesktopItem.FolderItem>()
        .firstOrNull { it.id == openFolderId }

    LaunchedEffect(openFolderId, openFolder) {
        if (openFolderId != null && openFolder == null) {
            openFolderId = null
        }
    }

    val pendingApp = pendingAppKey?.let { appsByKey[it] }
    LaunchedEffect(pendingAppKey, pendingApp) {
        if (pendingAppKey != null && pendingApp == null) {
            pendingAppKey = null
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LauncherHeader(
                markedCount = markedKeys.size,
                onSettingsClick = { settingsOpen = true }
            )

            if (layout.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(strokeWidth = 3.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "正在读取应用…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 40.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(layout, key = { it.id }) { item ->
                        when (item) {
                            is DesktopItem.AppItem -> {
                                appsByKey[item.id]?.let { app ->
                                    AppIconCell(
                                        label = app.label,
                                        icon = rememberAppIcon(app),
                                        marked = app.key in markedKeys,
                                        onClick = { handleAppClick(app) },
                                        onLongClick = { viewModel.toggleMarked(app.key) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            is DesktopItem.FolderItem -> {
                                FolderCell(
                                    folder = item,
                                    appsByKey = appsByKey,
                                    onClick = { openFolderId = item.id },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (settingsOpen) {
        SettingsSheet(
            intervalMinutes = intervalMinutes,
            cooldownEnabled = cooldownEnabled,
            markedCount = markedKeys.size,
            onIntervalChange = viewModel::setInterval,
            onCooldownChange = viewModel::setCooldownEnabled,
            onShuffleNow = viewModel::shuffleNow,
            onSetDefaultHome = onRequestDefaultHome,
            onOpenHomeSettings = onOpenHomeSettings,
            onDismiss = { settingsOpen = false }
        )
    }

    openFolder?.let { folder ->
        FolderSheet(
            folder = folder,
            appsByKey = appsByKey,
            markedKeys = markedKeys,
            onAppClick = { entry ->
                openFolderId = null
                handleAppClick(entry)
            },
            onToggleMark = viewModel::toggleMarked,
            onDismiss = { openFolderId = null }
        )
    }

    pendingApp?.let { entry ->
        CooldownDialog(
            app = entry,
            totalSeconds = LauncherPreferences.COOLDOWN_SECONDS,
            onGiveUp = { pendingAppKey = null },
            onFinished = {
                pendingAppKey = null
                onLaunchApp(entry)
            }
        )
    }
}

@Composable
private fun LauncherHeader(
    markedCount: Int,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "AntiHabit",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (markedCount == 0) {
                    "长按图标即可标记高成瘾应用"
                } else {
                    "$markedCount 个应用处于随机管控中"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 文件夹内容抽屉。应用数量一般不多，用 chunked 的非惰性网格，
 * 避免在 Column 里嵌套可滚动组件导致的测量问题。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderSheet(
    folder: DesktopItem.FolderItem,
    appsByKey: Map<String, AppEntry>,
    markedKeys: Set<String>,
    onAppClick: (AppEntry) -> Unit,
    onToggleMark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${folder.apps.size} 个应用",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "这些应用正在冷却中。长按可以取消标记。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            folder.apps.chunked(4).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { ref ->
                        val app = appsByKey[ref.key]
                        if (app != null) {
                            AppIconCell(
                                label = app.label,
                                icon = rememberAppIcon(app),
                                marked = app.key in markedKeys,
                                onClick = { onAppClick(app) },
                                onLongClick = { onToggleMark(app.key) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    repeat(4 - rowApps.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
