package org.fossify.home.models

import java.util.UUID

data class LibraryCategory(val id: String, val title: String, val custom: Boolean = false)

data class LibrarySettings(
    val customNames: Map<String, String> = emptyMap(),
    val order: List<String> = emptyList(),
    val assignments: Map<String, String> = emptyMap()
) {
    fun categories(localize: (Int) -> String): List<LibraryCategory> {
        val defaults = AppCategory.entries.map { LibraryCategory(it.name, localize(it.label)) }
        val custom = customNames.map { (id, name) -> LibraryCategory(id, name, true) }
        val available = (defaults + custom).associateBy { it.id }
        return (order + available.keys).distinct().mapNotNull(available::get)
    }

    fun categoryFor(component: String, automatic: AppCategory): String {
        val id = assignments[component] ?: return automatic.name
        return if (id in customNames || AppCategory.entries.any { it.name == id }) id else automatic.name
    }

    fun renameOrCreate(id: String?, name: String): LibrarySettings {
        val key = id ?: UUID.randomUUID().toString()
        return copy(
            customNames = customNames + (key to name),
            order = if (id == null) listOf(key) + order else order
        )
    }

    fun delete(id: String) = copy(
        customNames = customNames - id,
        order = order - id,
        assignments = assignments.filterValues { it != id }
    )

    fun assign(components: Collection<String>, target: String?): LibrarySettings {
        val updated = assignments.toMutableMap()
        components.forEach { if (target == null) updated.remove(it) else updated[it] = target }
        return copy(assignments = updated)
    }
}
