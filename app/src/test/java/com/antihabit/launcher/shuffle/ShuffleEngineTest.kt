package com.antihabit.launcher.shuffle

import com.antihabit.launcher.data.AppEntry
import com.antihabit.launcher.data.DesktopItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShuffleEngineTest {

    private fun apps(count: Int): List<AppEntry> = (1..count).map {
        AppEntry("pkg.$it", "pkg.$it.Main", "App $it")
    }

    private fun keyOf(entry: AppEntry): String = entry.key

    @Test
    fun `unmarked apps keep their relative order`() {
        val all = apps(12)
        val marked = setOf(1, 4, 7, 9, 12).map { "pkg.$it/pkg.$it.Main" }.toSet()

        val layout = ShuffleEngine.shuffle(all, marked, Random(42))

        val unmarkedInLayout = layout
            .filterIsInstance<DesktopItem.AppItem>()
            .map { it.id }
            .filter { it !in marked }
        val expectedUnmarked = all
            .filter { it.key !in marked }
            .map { keyOf(it) }

        assertEquals(expectedUnmarked, unmarkedInLayout)
    }

    @Test
    fun `every app appears exactly once across desktop and folders`() {
        val all = apps(15)
        val marked = all.take(9).map { it.key }.toSet()

        val layout = ShuffleEngine.shuffle(all, marked, Random(7))

        val ids = layout.flatMap { item ->
            when (item) {
                is DesktopItem.AppItem -> listOf(item.id)
                is DesktopItem.FolderItem -> item.apps.map { it.key }
            }
        }

        assertEquals(all.size, ids.size)
        assertEquals(all.map { it.key }.toSet(), ids.toSet())
    }

    @Test
    fun `enough marked apps produce two or three non-empty folders`() {
        val all = apps(20)
        val marked = all.take(10).map { it.key }.toSet()

        val layout = ShuffleEngine.shuffle(all, marked, Random(123))
        val folders = layout.filterIsInstance<DesktopItem.FolderItem>()

        assertTrue("folder count was ${folders.size}", folders.size in 2..3)
        assertTrue(folders.all { it.apps.isNotEmpty() })
        assertTrue(folders.flatMap { folder -> folder.apps }.isNotEmpty())
    }

    @Test
    fun `few marked apps do not create folders`() {
        val all = apps(6)
        val marked = all.take(3).map { it.key }.toSet()

        val layout = ShuffleEngine.shuffle(all, marked, Random(5))

        assertTrue(layout.none { it is DesktopItem.FolderItem })
    }

    @Test
    fun `shuffle is deterministic for a fixed seed`() {
        val all = apps(10)
        val marked = all.take(6).map { it.key }.toSet()

        val first = ShuffleEngine.shuffle(all, marked, Random(99))
        val second = ShuffleEngine.shuffle(all, marked, Random(99))

        assertEquals(first, second)
    }
}
