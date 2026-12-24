package org.fossify.home.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySettingsTest {
    private val components = listOf("example/First", "example/Second")

    @Test
    fun assignmentsSurviveRenameAndAreIndependentPerActivity() {
        val created = LibrarySettings().renameOrCreate(null, "My: apps")
        val id = created.customNames.keys.single()
        val edited = created.assign(components, id).renameOrCreate(id, "Office")
            .assign(listOf(components.last()), AppCategory.WORK.name)
        assertEquals("Office", edited.customNames[id])
        assertEquals(id, edited.categoryFor(components.first(), AppCategory.TOOLS))
        assertEquals("WORK", edited.categoryFor(components.last(), AppCategory.TOOLS))
        assertEquals("NEWS", edited.categoryFor("new/App", AppCategory.NEWS))
    }

    @Test
    fun deletingCategoryRestoresOnlyItsOwnAutomaticAssignments() {
        val created = LibrarySettings().renameOrCreate(null, "Books")
        val id = created.customNames.keys.single()
        val deleted = created.assign(components, id)
            .assign(listOf("other/App"), "WORK").delete(id)
        assertTrue(deleted.order.isEmpty())
        assertTrue(deleted.customNames.isEmpty())
        assertEquals(mapOf("other/App" to "WORK"), deleted.assignments)
        assertEquals("TOOLS", deleted.categoryFor(components.first(), AppCategory.TOOLS))
        assertEquals("AUDIO", deleted.assign(listOf("other/App"), null).categoryFor("other/App", AppCategory.AUDIO))
    }

    @Test
    fun savedOrderIncludesNewDefaultsAndIgnoresMissingCategories() {
        val settings = LibrarySettings(mapOf("custom" to "Books"), listOf("TOOLS", "unknown", "custom", "TOOLS"))
        val ids = settings.categories { "Default" }.map { it.id }
        assertEquals(listOf("TOOLS", "custom"), ids.take(2))
        assertEquals(AppCategory.entries.size + 1, ids.size)
    }
}
