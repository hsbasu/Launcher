package org.fossify.home.dialogs

import android.text.InputFilter
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.home.R
import org.fossify.home.activities.SettingsActivity
import org.fossify.home.extensions.config
import org.fossify.home.extensions.visibleLauncherActivities
import org.fossify.home.models.AppCategory
import org.fossify.home.models.LibraryCategory
import org.fossify.home.models.LibrarySettings

class CategoryManager(private val activity: SettingsActivity) {
    private data class Entry(val component: String, val title: String, val automatic: AppCategory)

    private lateinit var apps: List<Entry>
    private var settings = activity.config.librarySettings
    private val categories get() = settings.categories { activity.getString(it) }
    private fun categoryId(app: Entry) = settings.categoryFor(app.component, app.automatic)

    fun show() {
        ensureBackgroundThread {
            apps = activity.visibleLauncherActivities().map { info ->
                val title = info.loadLabel(activity.packageManager).toString()
                val item = info.activityInfo
                Entry(
                    "${item.packageName}/${item.name}", title,
                    AppCategory.classify(item.applicationInfo.category, item.packageName, title)
                )
            }.sortedBy { it.title.normalizeString().lowercase() }
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) menu()
            }
        }
    }

    private fun save(updated: LibrarySettings) {
        settings = updated
        activity.config.librarySettings = updated
        menu()
    }

    private fun dialog() = AlertDialog.Builder(activity).setOnCancelListener { menu() }

    private fun menu() {
        val ordered = categories
        val counts = apps.groupingBy(::categoryId).eachCount()
        val rows = ordered.map { activity.getString(R.string.library_title_count, it.title, counts[it.id] ?: 0) }
        val options = listOf(R.string.create_category, R.string.organize_apps, R.string.reset_assignments)
        val entries = options.map { activity.getString(it) } + rows
        AlertDialog.Builder(activity)
            .setTitle(R.string.manage_categories)
            .setItems(entries.toTypedArray()) { _, index ->
                when (options.getOrNull(index)) {
                    R.string.create_category -> editName(null)
                    R.string.organize_apps -> selectApps()
                    R.string.reset_assignments -> confirmReset()
                    else -> actions(ordered[index - options.size])
                }
            }
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun confirmReset() {
        dialog().setMessage(R.string.reset_assignments_confirm)
            .setPositiveButton(android.R.string.ok) { _, _ -> save(settings.copy(assignments = emptyMap())) }
            .setNegativeButton(android.R.string.cancel) { _, _ -> menu() }
            .show()
    }

    private fun actions(category: LibraryCategory) {
        val choices = mutableListOf(R.string.move_apps_here, R.string.reorder_category)
        if (category.custom) choices.addAll(listOf(R.string.rename_category, R.string.delete_category))
        dialog().setTitle(category.title)
            .setItems(choices.map { activity.getString(it) }.toTypedArray()) { _, index ->
                when (choices[index]) {
                    R.string.move_apps_here -> selectApps(category)
                    R.string.reorder_category -> reorder(category)
                    R.string.rename_category -> editName(category)
                    R.string.delete_category -> dialog()
                        .setMessage(activity.getString(R.string.delete_category_confirm, category.title))
                        .setPositiveButton(android.R.string.ok) { _, _ -> save(settings.delete(category.id)) }
                        .setNegativeButton(android.R.string.cancel) { _, _ -> menu() }
                        .show()
                }
            }.show()
    }

    private fun editName(category: LibraryCategory?) {
        val input = EditText(activity).apply {
            isSingleLine = true
            filters = arrayOf(InputFilter.LengthFilter(48))
            hint = activity.getString(R.string.category_name)
            setText(category?.title)
            selectAll()
        }
        val editor = dialog()
            .setTitle(if (category == null) R.string.create_category else R.string.rename_category)
            .setView(input)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(android.R.string.cancel) { _, _ -> menu() }
            .show()
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = input.text.toString().trim()
            if (name.isBlank() || categories.any { it.id != category?.id && it.title.equals(name, true) }) {
                input.error = activity.getString(R.string.invalid_category_name)
            } else {
                editor.dismiss()
                save(settings.renameOrCreate(category?.id, name))
            }
        }
    }

    private fun reorder(category: LibraryCategory) {
        val ordered = categories
        dialog().setTitle(R.string.choose_position)
            .setItems(ordered.mapIndexed { index, item -> "${index + 1}. ${item.title}" }.toTypedArray()) { _, index ->
                val ids = ordered.map { it.id }.toMutableList()
                ids.remove(category.id)
                ids.add(index, category.id)
                save(settings.copy(order = ids))
            }.show()
    }

    private fun selectApps(target: LibraryCategory? = null) {
        val labels = categories.associate { it.id to it.title }
        val available = apps.filter { categoryId(it) != target?.id }
        val selected = BooleanArray(available.size)
        val counts = available.groupingBy { it.title }.eachCount()
        val rows = available.map { app ->
            val name = if (counts[app.title] == 1) app.title else "${app.title} (${app.component})"
            "$name · ${labels[categoryId(app)]}"
        }
        val picker = dialog()
            .setTitle(target?.title ?: activity.getString(R.string.organize_apps))
            .setMultiChoiceItems(rows.toTypedArray(), selected) { _, index, checked -> selected[index] = checked }
            .setPositiveButton(if (target == null) R.string.move_to_category else android.R.string.ok) { _, _ ->
                val ids = available.filterIndexed { i, _ -> selected[i] }.map { it.component }
                when {
                    ids.isEmpty() -> menu()
                    target != null -> save(settings.assign(ids, target.id))
                    else -> chooseTarget(ids)
                }
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> menu() }
        if (available.isEmpty()) picker.setMessage(R.string.no_apps_to_move)
        picker.show()
    }

    private fun chooseTarget(ids: List<String>) {
        val ordered = categories
        val rows = ordered.map { it.title } + activity.getString(R.string.automatic_category)
        dialog().setTitle(R.string.move_to_category)
            .setItems(rows.toTypedArray()) { _, index ->
                save(settings.assign(ids, ordered.getOrNull(index)?.id))
            }.show()
    }
}
