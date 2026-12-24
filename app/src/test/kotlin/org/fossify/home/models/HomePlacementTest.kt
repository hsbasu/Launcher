package org.fossify.home.models

import org.fossify.home.helpers.HomeCell
import org.fossify.home.helpers.findFreeHomeCell
import org.junit.Assert.assertEquals
import org.junit.Test

class HomePlacementTest {
    @Test
    fun placementAccountsForWidgetsAndExcludesDockAndFolderChildren() {
        val widget = HomeScreenGridItem().apply { left = 0; top = 0; right = 1; bottom = 1 }
        val child = HomeScreenGridItem().apply { left = 2; top = 0; right = 2; bottom = 0; parentId = 1 }
        val docked = child.copy(parentId = null, docked = true)
        assertEquals(HomeCell(0, 2, 0), findFreeHomeCell(listOf(widget, child, docked), 3, 3))
        assertEquals(HomeCell(1, 0, 0), findFreeHomeCell(listOf(widget), 2, 3))
    }

    @Test
    fun firstFreeCellIncludesLastPageAndEmptyHomes() {
        val full = HomeScreenGridItem().apply { left = 0; top = 0; right = 1; bottom = 2 }
        assertEquals(HomeCell(0, 0, 0), findFreeHomeCell(emptyList(), 2, 4))
        assertEquals(HomeCell(1, 1, 0), findFreeHomeCell(listOf(full, full.copy(page = 1, right = 0)), 2, 4))
    }
}
