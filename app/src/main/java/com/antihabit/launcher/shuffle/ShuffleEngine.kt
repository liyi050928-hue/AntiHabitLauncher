package com.antihabit.launcher.shuffle

import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.AppRef
import com.antihabit.launcher.data.DesktopItem
import kotlin.random.Random

/**
 * 反惯性洗牌引擎。
 *
 * 规则：
 * 1. 未标记的应用保持原有相对顺序（它们填在列表中的相对位置不变）。
 * 2. 被标记的应用彼此乱序后，随机插入到网格的任意位置。
 * 3. 当高成瘾应用足够多（>= 4）时，生成 2 个（>= 8 时随机 2~3 个）虚拟文件夹，
 *    并按 40%~65% 的比例把一部分高成瘾应用随机放进文件夹。
 * 4. 每次洗牌都保证：所有应用出现且仅出现一次，文件夹非空。
 */
object ShuffleEngine {

    private val FOLDER_NAMES = listOf("文件夹 A", "文件夹 B", "文件夹 C")

    fun shuffle(
        apps: List<AppEntry>,
        markedKeys: Set<String>,
        random: Random = Random.Default
    ): List<DesktopItem> {
        val unmarked = apps.filter { it.key !in markedKeys }
        val marked = apps.filter { it.key in markedKeys }

        // 未标记应用先按原始顺序落位
        val desktop: MutableList<DesktopItem> = unmarked
            .map { DesktopItem.AppItem(it.packageName, it.activityName) }
            .toMutableList()

        if (marked.isEmpty()) return desktop

        val shuffledMarked = marked.shuffled(random)
        val folderCount = folderCountFor(shuffledMarked.size, random)
        val folders = mutableListOf<DesktopItem.FolderItem>()
        val desktopMarked: List<AppEntry>

        if (folderCount > 0) {
            val percent = 40 + random.nextInt(26) // 40% ~ 65%
            val minBound = folderCount
            val maxBound = shuffledMarked.size - 1
            val boundCount = (shuffledMarked.size * percent / 100).coerceIn(minBound, maxBound)

            // 轮询分配，保证每个文件夹至少 1 个应用
            val buckets = MutableList(folderCount) { mutableListOf<AppEntry>() }
            shuffledMarked.take(boundCount).forEachIndexed { index, app ->
                buckets[index % folderCount] += app
            }
            buckets.forEachIndexed { index, bucket ->
                folders += DesktopItem.FolderItem(
                    id = "folder-$index-${random.nextInt(100_000, 1_000_000)}",
                    name = FOLDER_NAMES[index],
                    apps = bucket.map { AppRef(it.packageName, it.activityName) }
                )
            }
            desktopMarked = shuffledMarked.drop(boundCount)
        } else {
            desktopMarked = shuffledMarked
        }

        // 桌面上的高成瘾图标与文件夹一起打乱，再随机插到未标记应用之间/前后
        val extras = buildList {
            desktopMarked.forEach { add(DesktopItem.AppItem(it.packageName, it.activityName)) }
            addAll(folders)
        }.shuffled(random)

        for (item in extras) {
            desktop.add(random.nextInt(desktop.size + 1), item)
        }
        return desktop
    }

    /** 标记应用少于 4 个时不建文件夹，避免「每个文件夹只有 1 个应用」的尴尬。 */
    private fun folderCountFor(markedCount: Int, random: Random): Int = when {
        markedCount >= 8 -> random.nextInt(2, 4) // 2 或 3
        markedCount >= 4 -> 2
        else -> 0
    }
}
