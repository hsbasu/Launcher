package org.fossify.home.helpers

import android.content.Context
import org.fossify.commons.helpers.BaseConfig
import org.fossify.home.R
import org.fossify.home.models.DrawerMode
import org.fossify.home.models.LibrarySettings

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    var wasHomeScreenInit: Boolean
        get() = prefs.getBoolean(WAS_HOME_SCREEN_INIT, false)
        set(wasHomeScreenInit) = prefs.edit().putBoolean(WAS_HOME_SCREEN_INIT, wasHomeScreenInit).apply()

    var homeColumnCount: Int
        get() = prefs.getInt(HOME_COLUMN_COUNT, COLUMN_COUNT)
        set(homeColumnCount) = prefs.edit().putInt(HOME_COLUMN_COUNT, homeColumnCount).apply()

    var homeRowCount: Int
        get() = prefs.getInt(HOME_ROW_COUNT, ROW_COUNT)
        set(homeRowCount) = prefs.edit().putInt(HOME_ROW_COUNT, homeRowCount).apply()

    // Only stable category IDs precede the separator. Names may contain any punctuation.
    private fun readCategoryMap(key: String) = prefs.getStringSet(key, emptySet()).orEmpty()
        .associate { it.substringAfter(':') to it.substringBefore(':') }

    var librarySettings: LibrarySettings
        get() = LibrarySettings(
            customNames = prefs.getStringSet("category_names", emptySet()).orEmpty()
                .associate { it.substringBefore(':') to it.substringAfter(':') },
            order = prefs.getString("category_order", null)?.split(',').orEmpty(),
            assignments = readCategoryMap("category_assignments")
        )
        set(value) {
            prefs.edit()
                .putStringSet("category_names", value.customNames.map { (id, name) -> "$id:$name" }.toSet())
                .putString("category_order", value.order.joinToString(","))
                .putStringSet("category_assignments", value.assignments.map { (app, id) -> "$id:$app" }.toSet())
                .apply()
        }

    var drawerMode: DrawerMode
        get() {
            val saved = prefs.getString(DRAWER_MODE, null)
            return DrawerMode.entries.firstOrNull { it.name == saved } ?: DrawerMode.GRID
        }
        set(value) = prefs.edit().putString(DRAWER_MODE, value.name).apply()

    var drawerColumnCount: Int
        get() = prefs.getInt(DRAWER_COLUMN_COUNT, context.resources.getInteger(R.integer.portrait_column_count))
        set(drawerColumnCount) = prefs.edit().putInt(DRAWER_COLUMN_COUNT, drawerColumnCount).apply()

    var showSearchBar: Boolean
        get() = prefs.getBoolean(SHOW_SEARCH_BAR, true)
        set(showSearchBar) = prefs.edit().putBoolean(SHOW_SEARCH_BAR, showSearchBar).apply()

    var closeAppDrawer: Boolean
        get() = prefs.getBoolean(CLOSE_APP_DRAWER, false)
        set(closeAppDrawer) = prefs.edit().putBoolean(CLOSE_APP_DRAWER, closeAppDrawer).apply()

    var autoShowKeyboardInAppDrawer: Boolean
        get() = prefs.getBoolean(AUTO_SHOW_KEYBOARD_IN_APP_DRAWER, false)
        set(autoShowKeyboardInAppDrawer) = prefs.edit()
            .putBoolean(AUTO_SHOW_KEYBOARD_IN_APP_DRAWER, autoShowKeyboardInAppDrawer).apply()

    var showDrawerAppLabels: Boolean
        get() = prefs.getBoolean(SHOW_DRAWER_APP_LABELS, true)
        set(showDrawerAppLabels) = prefs.edit().putBoolean(SHOW_DRAWER_APP_LABELS, showDrawerAppLabels).apply()

    var showHomeAppLabels: Boolean
        get() = prefs.getBoolean(SHOW_HOME_APP_LABELS, true)
        set(showHomeAppLabels) = prefs.edit().putBoolean(SHOW_HOME_APP_LABELS, showHomeAppLabels).apply()
}
