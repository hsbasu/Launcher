package org.fossify.home.helpers

import org.fossify.home.models.HomeScreenGridItem

data class HomeCell(val page: Int, val x: Int, val y: Int)

fun findFreeHomeCell(items: List<HomeScreenGridItem>, columns: Int, rows: Int): HomeCell {
    val home = items.filter { it.parentId == null && !it.docked }
    val lastPage = home.maxOfOrNull { it.page } ?: 0
    for (page in 0..lastPage) {
        for (y in 0 until rows - 1) {
            for (x in 0 until columns) {
                if (home.none { it.page == page && x in it.left..it.right && y in it.top..it.bottom }) {
                    return HomeCell(page, x, y)
                }
            }
        }
    }
    return HomeCell(lastPage + 1, 0, 0)
}
