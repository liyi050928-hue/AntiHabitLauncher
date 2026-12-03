package com.antihabit.launcher.ui.manage

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.LauncherPreferences
import com.antihabit.launcher.ui.components.rememberAppIcon
import com.antihabit.launcher.widget.WidgetUpdater

/**
 * 小部件管理页。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageScreen(
    viewModel: ManageViewModel,
    onAddWidget: () -> Unit,
    onRequestBackgroundPermission: () -> Unit
) {
    val apps by viewModel.apps.collectAsState()
    val markedKeys by viewModel.markedKeys.collectAsState()
    val intervalMinutes by viewModel.intervalMinutes.collectAsState()
    val cooldownEnabled by viewModel.cooldownEnabled.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    val filteredApps = remember(apps, query) {
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "AntiHabit",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "保留原生桌面，只把高成瘾应用放进随机小部件",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SettingsCard(
                    intervalMinutes = intervalMinutes,
                    cooldownEnabled = cooldownEnabled,
                    markedCount = markedKeys.size,
                    onIntervalChange = viewModel::setInterval,
                    onCooldownChange = viewModel::setCooldownEnabled,
                    onShuffleNow = viewModel::shuffleNow,
                    onAddWidget = onAddWidget,
                    onRequestBackgroundPermission = onRequestBackgroundPermission
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索应用") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                )
            }

            item {
                Text(
                    text = "选择需要管控的应用（点一行即可切换）",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            }

            items(filteredApps, key = { it.key }) { app ->
                AppToggleRow(
                    app = app,
                    marked = app.key in markedKeys,
                    onToggle = { viewModel.toggleMarked(app.key) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsCard(
    intervalMinutes: Int,
    cooldownEnabled: Boolean,
    markedCount: Int,
    onIntervalChange: (Int) -> Unit,
    onCooldownChange: (Boolean) -> Unit,
    onShuffleNow: () -> Unit,
    onAddWidget: () -> Unit,
    onRequestBackgroundPermission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "随机小部件",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Android 不允许第三方修改原生桌面的图标位置，所以用 4×4 小部件承载被标记应用：它们只在小部件内部随机换位，原生桌面其他图标完全不动。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            Text("洗牌间隔", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LauncherPreferences.INTERVAL_OPTIONS.forEach { minutes ->
                    FilterChip(
                        selected = intervalMinutes == minutes,
                        onClick = { onIntervalChange(minutes) },
                        label = { Text("$minutes 分钟") }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("启动冷静期", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "点小部件里的应用也要先等 5 秒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = cooldownEnabled,
                    onCheckedChange = onCooldownChange
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onShuffleNow,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("立即洗牌")
                }
                OutlinedButton(
                    onClick = onAddWidget,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("添加小部件")
                }
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onRequestBackgroundPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("允许后台运行（提高定时洗牌可靠性）")
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "已在管控：$markedCount 个应用。小部件最多显示 ${WidgetUpdater.MAX_SLOTS} 个，超过时每次随机挑选。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "自动添加失败时：长按系统桌面空白处 → 小组件 → AntiHabit → 拖入 4×4 小部件。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "vivo/iQOO 若洗牌不生效：设置 → 电池 → 后台耗电管理 → AntiHabit → 允许后台高耗电；并在 i管家 中允许自启动。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppToggleRow(
    app: AppEntry,
    marked: Boolean,
    onToggle: () -> Unit
) {
    val icon: ImageBitmap? = rememberAppIcon(app, 96)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (marked) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = marked,
                onCheckedChange = { onToggle() }
            )
        }
    }
}
