# AntiHabit（原生桌面 + 随机小部件）

> 产品说明见 [PRODUCT.md](PRODUCT.md)

[![Android CI](https://github.com/liyi050928-hue/AntiHabitLauncher/actions/workflows/android.yml/badge.svg)](https://github.com/liyi050928-hue/AntiHabitLauncher/actions/workflows/android.yml)

一款 Kotlin + Jetpack Compose 编写的极简反成瘾工具：**保留手机原生桌面**，只把被标记为「高成瘾」的应用放进一个 4×4 随机小部件里，让它们的位置不断变化，并在打开前强制 5 秒冷静期。

最低支持 Android 8.0（API 26），编译/目标 SDK 35。

## 为什么是「小部件」而不是直接动原生桌面图标

Android 没有开放「读取/修改其他桌面图标布局」的 API：

- 桌面布局是各家启动器的私有数据（vivo 的 OriginOS 桌面也一样）；
- `ShortcutManager.requestPinShortcut` 只能往桌面**新增**快捷方式，不能移动/删除已有图标；
- 无障碍服务模拟拖拽理论上可行，但必须亮屏解锁、依赖桌面暴露节点、极易误触，且系统更新随时失效，不适合日常使用。

因此本应用采用官方支持的 AppWidget 方案：

- 原生桌面和你的其他图标完全不动；
- 被标记的应用只在小部件内部随机换位；
- 点小部件里的应用仍然走 5 秒冷静期。

## 功能

| 功能 | 实现 |
| --- | --- |
| 标记高成瘾应用 | 管理页应用列表，点一行切换，持久化到 SharedPreferences |
| 随机小部件 | 所有尺寸统一为**白色轮廓 + 透明底色**：1×1 方形轮廓内 4 格预览；2×2/3×3 显示 4 个；4×4 显示 12 个 |
| 文件夹入口 | 1×1 为透明背景 + 方形轮廓，最多 4 个应用图标显示在轮廓内；点开后列出全部被标记应用，选中仍走冷静期 |
| 自由缩放 | `minResizeWidth/Height=40dp`，可缩到 1×1；尺寸变化时自动切换布局并保持顺序 |
| 点击冷却 | 小部件点击 → 透明跳板 Activity → 5 秒倒计时 → 启动应用 |
| 定时洗牌 | AlarmManager 周期闹钟（1/5/15/30 分钟，默认 5） |
| 解锁补洗牌 | 距上次洗牌超过间隔时，解锁瞬间补一次（弥补 Doze 延迟） |
| 手动洗牌 | 管理页「立即洗牌」+ 小部件右上角洗牌按钮 |
| 添加小部件 | 管理页「添加小部件」，调用 `requestPinAppWidget`；若桌面忽略该请求，可按提示手动添加 |
| 后台可靠性 | 管理页「允许后台运行」申请忽略电池优化；vivo/iQOO 还需在 i管家允许自启动/后台高耗电 |
| 开机恢复 | BOOT_COMPLETED 重新注册闹钟并刷新小部件 |
| 可选全屏桌面 | 旧版全屏随机桌面仍保留（`MainActivity`），但不再是应用入口 |

## 目录结构

```
AntiHabitLauncher/
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradlew / gradlew.bat / gradle/wrapper/
├── local.properties
├── README.md
└── app/
    ├── build.gradle.kts
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/antihabit/launcher/
        │   │   ├── MainActivity.kt                 # 可选的全屏桌面（旧模式）
        │   │   ├── data/
        │   │   │   ├── AppEntry.kt
        │   │   │   ├── AppRepository.kt
        │   │   │   ├── LauncherPreferences.kt      # 标记 / 间隔 / 冷静期 / 小部件顺序
        │   │   │   └── DesktopItem.kt              # 全屏桌面布局模型（旧模式）
        │   │   ├── shuffle/
        │   │   │   └── ShuffleEngine.kt            # 全屏桌面洗牌引擎（旧模式）
        │   │   ├── ui/
        │   │   │   ├── LauncherViewModel.kt        # 旧模式
        │   │   │   ├── LauncherScreen.kt           # 旧模式
        │   │   │   ├── components/                 # 图标、冷静期对话框、设置抽屉
        │   │   │   ├── theme/Theme.kt
        │   │   │   └── manage/
        │   │   │       ├── ManageActivity.kt       # 应用主入口
        │   │   │       ├── ManageViewModel.kt
        │   │   │       └── ManageScreen.kt         # 应用列表 + 小部件设置
        │   │   └── widget/
        │   │       ├── HabitWidgetProvider.kt      # 4×4 小部件
        │   │       ├── WidgetUpdater.kt            # 洗牌 + RemoteViews 渲染
        │   │       ├── WidgetScheduler.kt          # 周期闹钟
        │   │       ├── WidgetAlarmReceiver.kt
        │   │       ├── UnlockReceiver.kt           # 解锁补洗牌
        │   │       ├── BootReceiver.kt
        │   │       ├── CooldownActivity.kt         # 小部件点击跳板
        │   │       └── WidgetFolderActivity.kt     # 1×1 文件夹的应用选择器
        │   └── res/
        │       ├── layout/widget_habit.xml          # 4×4 / 12 格
        │       ├── layout/widget_habit_compact.xml  # 2×2 附近 / 4 格
        │       ├── layout/widget_habit_folder.xml   # 1×1 / 文件夹入口
        │       ├── xml/widget_info.xml
        │       ├── drawable/{widget_background,ic_widget_shuffle,ic_launcher_foreground}.xml
        │       ├── mipmap-anydpi-v26/ic_launcher.xml
        │       └── values/{colors,strings,themes}.xml
        └── test/java/com/antihabit/launcher/shuffle/ShuffleEngineTest.kt
```

## 编译

```bash
# 需要 JDK 17+ 与 Android SDK（platforms;android-35、build-tools;35.0.0）
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

单元测试与 Lint：

```bash
./gradlew testDebugUnitTest lintDebug
```

## 使用步骤

1. 安装并打开 **AntiHabit**（管理页）。
2. 在应用列表里点选需要管控的应用，右侧开关变蓝即已标记。
3. 点「添加小部件」→ 系统弹窗确认；若桌面不支持，按提示：
   长按桌面空白处 → 小组件 → AntiHabit → 拖入小部件。
4. 所有尺寸都是白色轮廓 + 透明底色，不显示深色底板。长按小部件拖动边缘可任意缩放：
   - 1×1：透明背景 + 方形轮廓，2×2 应用图标位于轮廓内；点开后列出全部被标记应用；
   - 2×2 / 3×3：显示 4 个应用；
   - 4×4：显示最多 12 个应用。
5. 选择/点击应用 → 5 秒冷静期 → 倒计时结束自动启动，或点「算了，不打开了」；从文件夹进入时，取消会回到文件夹继续选择。
6. 4×4 布局右上角按钮可立即洗牌；1×1 时通过定时器或管理页「立即洗牌」更换顺序。
7. 设置里可改洗牌间隔（1/5/15/30 分钟）或关闭冷静期。

## 已知限制（重要）

- **无法让原生桌面上的图标本身随机换位**，这是 Android 权限模型限制，不是本应用的问题；随机发生在小部件内部。
- 小部件最多显示 **12 个**应用；标记超过 12 个时，每次洗牌随机挑选 12 个展示。
- 1×1 是方形轮廓入口：轮廓内显示最多 4 个应用图标，其余区域透明；应用总数显示在选择器标题里；选中后仍需冷静期。
- 2×2/4×4 同样只有白色描边，底色透明；文字带阴影以便在浅色壁纸上辨认。
- 能否缩到 1×1 取决于桌面。vivo OriginOS 实测可以缩到约 56×70dp；部分桌面会限制最小 2×2。
- AppWidget 即使缩到 1×1 也仍是「组件单元格」，不能变成原生桌面图标网格中的一员；1 格通常比普通图标略大。
- 息屏瞬间无法精确触发洗牌（Android 8+ 禁止静态注册 `ACTION_SCREEN_OFF`）。采用「周期闹钟 + 解锁补洗牌」：
  - 闹钟会被 Doze 延迟，未必准点；
  - 解锁时如果发现距上次洗牌已超过设定间隔，会立即补一次。
- **国产 ROM 的后台冻结**会进一步延迟闹钟（日志中可看到 `Reason=frozen`）。请把 AntiHabit 加入电池优化白名单、i管家自启动/后台高耗电白名单；即使被冻结，点小部件右上角洗牌按钮始终立即生效。
- 部分桌面（如 vivo OriginOS）会忽略 `requestPinAppWidget`，需要长按桌面空白处 → 小组件 → AntiHabit → 拖入 4×4 小部件。
- 小部件通常会被放到独立的一页；可以自行拖动、缩放或删除，不影响原生桌面其他图标。
- 多个小部件实例共享同一顺序（同一份「洗牌结果」）。
- 手机重启后闹钟自动恢复；但如果在系统设置里「强行停止」应用，闹钟会失效，直到再次打开管理页。
- `QUERY_ALL_PACKAGES` 是 Google Play 敏感权限，本项目面向个人侧载；上架需改用 `queries` 白名单。
- 旧版全屏桌面仍保留：在系统「默认主屏幕」设置里仍可把 AntiHabit 选为主屏幕（不推荐，除非你想要全屏随机桌面）。正常使用只需小部件。
