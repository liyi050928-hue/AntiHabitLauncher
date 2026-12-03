package com.antihabit.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.antihabit.launcher.data.LauncherPreferences

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    intervalMinutes: Int,
    cooldownEnabled: Boolean,
    markedCount: Int,
    onIntervalChange: (Int) -> Unit,
    onCooldownChange: (Boolean) -> Unit,
    onShuffleNow: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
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
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "设置",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (markedCount == 0) {
                    "长按桌面图标，把容易上瘾的应用标记出来"
                } else {
                    "已标记 $markedCount 个高成瘾应用"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "自动洗牌间隔",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LauncherPreferences.INTERVAL_OPTIONS.forEach { minutes ->
                    FilterChip(
                        selected = intervalMinutes == minutes,
                        onClick = { onIntervalChange(minutes) },
                        label = { Text("$minutes 分钟") }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "启动冷静期",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "打开高成瘾应用前先等 5 秒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = cooldownEnabled,
                    onCheckedChange = onCooldownChange
                )
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onShuffleNow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("立即洗牌")
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = onSetDefaultHome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("设为默认桌面")
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = onOpenHomeSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("打开系统主屏幕设置")
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
            Spacer(Modifier.height(12.dp))

            Text(
                text = "洗牌只作用于被标记的应用：未标记应用保持原有相对顺序。" +
                    "每次洗牌时，高成瘾应用会被重新排序、随机分散到网格中，" +
                    "并可能被放进 2~3 个虚拟文件夹。息屏时也会立即洗牌。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
