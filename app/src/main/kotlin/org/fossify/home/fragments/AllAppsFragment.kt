package org.fossify.home.fragments

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PointF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.OnScrollListener
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.views.MyGridLayoutManager
import org.fossify.home.R
import org.fossify.home.activities.MainActivity
import org.fossify.home.adapters.LaunchersAdapter
import org.fossify.home.adapters.LibraryAdapter
import org.fossify.home.databinding.AllAppsFragmentBinding
import org.fossify.home.extensions.config
import org.fossify.home.extensions.launchApp
import org.fossify.home.extensions.setupDrawerBackground
import org.fossify.home.helpers.ITEM_TYPE_ICON
import org.fossify.home.helpers.sectionLetter
import org.fossify.home.interfaces.AllAppsListener
import org.fossify.home.models.AppLauncher
import org.fossify.home.models.DrawerMode
import org.fossify.home.models.HomeScreenGridItem
import kotlin.math.hypot

class AllAppsFragment(
    context: Context,
    attributeSet: AttributeSet
) : MyFragment<AllAppsFragmentBinding>(context, attributeSet), AllAppsListener {

    private var lastTouchCoords = Pair(0f, 0f)
    var touchDownY = -1
    var ignoreTouches = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var mode = context.config.drawerMode
    private var selectedCategory: String? = null
    private var emptyTap: PointF? = null
    private var settings = context.config.librarySettings
    private var categories = settings.categories { context.getString(it) }
    private val libraryAdapter = LibraryAdapter { category ->
        selectedCategory = category.id
        submitList(launchers)
        binding.allAppsGrid.scrollToPosition(0)
    }
    private val columns get() = if (mode == DrawerMode.LIST) 1 else context.config.drawerColumnCount
    private val libraryColumns get() = (resources.configuration.screenWidthDp / 172).coerceIn(2, 5)

    private var launchers = emptyList<AppLauncher>()

    @SuppressLint("ClickableViewAccessibility")
    override fun setupFragment(activity: MainActivity) {
        this.activity = activity
        this.binding = AllAppsFragmentBinding.bind(this)

        binding.libraryCards.layoutManager = GridLayoutManager(context, libraryColumns)
        binding.libraryCards.adapter = libraryAdapter
        binding.drawerModes.check(when (mode) {
            DrawerMode.GRID -> R.id.drawer_grid
            DrawerMode.LIST -> R.id.drawer_list
            DrawerMode.LIBRARY -> R.id.drawer_library
        })
        binding.drawerModes.setOnCheckedChangeListener { _, id ->
            mode = when (id) {
                R.id.drawer_list -> DrawerMode.LIST
                R.id.drawer_library -> DrawerMode.LIBRARY
                else -> DrawerMode.GRID
            }
            context.config.drawerMode = mode
            selectedCategory = null
            binding.allAppsFastscroller.resetManualScrolling()
            submitList(launchers)
            binding.allAppsGrid.scrollToPosition(0)
            binding.libraryCards.scrollToPosition(0)
        }
        binding.categoryBack.setOnClickListener { showCategories() }
        // dispatchTouchEvent handles the heading and empty cells with the same tap threshold.
        binding.categoryBack.setOnTouchListener { _, _ -> true }
        binding.alphabetIndex.jumpTo = { position ->
            binding.allAppsGrid.stopScroll()
            (binding.allAppsGrid.layoutManager as GridLayoutManager).scrollToPositionWithOffset(position, 0)
        }

        val keyboardListener = object : OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (recyclerView === binding.allAppsGrid && binding.alphabetIndex.isVisible) {
                    updateSection()
                }
                if (binding.searchBar.hasFocus() && dy > 0 && recyclerView.canScrollVertically(-1)) {
                    activity?.hideKeyboard()
                }
            }
        }
        binding.allAppsGrid.addOnScrollListener(keyboardListener)
        binding.libraryCards.addOnScrollListener(keyboardListener)

        binding.allAppsGrid.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                touchDownY = -1
            }

            return@setOnTouchListener false
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        setupDrawerBackground()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun onResume() {
        if (binding.allAppsGrid.layoutManager == null || binding.allAppsGrid.adapter == null) {
            return
        }

        val layoutManager = binding.allAppsGrid.layoutManager as MyGridLayoutManager
        if (layoutManager.spanCount != columns) {
            onConfigurationChanged()
            // Force redraw due to changed item size
            (binding.allAppsGrid.adapter as LaunchersAdapter).notifyDataSetChanged()
        }
    }

    fun onConfigurationChanged() {
        binding.allAppsGrid.scrollToPosition(0)
        binding.allAppsFastscroller.resetManualScrolling()
        setupViews()

        (binding.libraryCards.layoutManager as GridLayoutManager).spanCount = libraryColumns
        binding.categoryBack.setPaddingRelative(
            binding.categoryBack.paddingStart, resources.getDimensionPixelSize(R.dimen.category_space),
            binding.categoryBack.paddingEnd, binding.categoryBack.paddingBottom
        )
        setupAdapter(launchers)
    }

    private fun updateSection() {
        val manager = binding.allAppsGrid.layoutManager as GridLayoutManager
        binding.alphabetIndex.highlight(manager.findFirstVisibleItemPosition())
    }

    // Observe unused grid space without stealing an app press or a scrolling gesture.
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (!binding.categoryBack.isVisible) {
            emptyTap = null
            return super.dispatchTouchEvent(event)
        }
        val grid = binding.allAppsGrid
        val x = event.x - binding.allAppsFastscroller.left - grid.left
        val y = event.y - binding.allAppsFastscroller.top - grid.top
        val empty = event.y >= binding.categoryBack.top &&
            (event.y < binding.categoryBack.bottom || grid.findChildViewUnder(x, y) == null)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                emptyTap = if (empty && grid.scrollState == RecyclerView.SCROLL_STATE_IDLE) {
                    PointF(event.x, event.y)
                } else null
            }
            MotionEvent.ACTION_MOVE -> emptyTap?.let {
                if (hypot(event.x - it.x, event.y - it.y) > touchSlop) emptyTap = null
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> emptyTap = null
        }
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val start = emptyTap
            emptyTap = null
            if (start != null && empty && hypot(event.x - start.x, event.y - start.y) <= touchSlop &&
                event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout()
            ) {
                binding.categoryBack.performClick()
                return true
            }
        }
        return handled || emptyTap != null
    }

    override fun onInterceptTouchEvent(event: MotionEvent?): Boolean {
        if (event == null) {
            return super.onInterceptTouchEvent(event)
        }

        var shouldIntercept = false

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchDownY = event.y.toInt()
            }

            MotionEvent.ACTION_MOVE -> {
                if (ignoreTouches) {
                    // some devices ACTION_MOVE keeps triggering for the whole long press duration, but we are interested in real moves only, when coords change
                    if (lastTouchCoords.first != event.x || lastTouchCoords.second != event.y) {
                        touchDownY = -1
                        return true
                    }
                }

                // pull the whole fragment down if it is scrolled way to the top and the user pulls it even further
                if (touchDownY != -1) {
                    val distance = event.y.toInt() - touchDownY
                    val activeList = if (binding.libraryCards.isVisible) binding.libraryCards else binding.allAppsGrid
                    shouldIntercept = distance > touchSlop &&
                        !activeList.canScrollVertically(-1)
                    if (shouldIntercept) {
                        // Hiding is expensive, only do it if focused
                        if (binding.searchBar.hasFocus()) {
                            activity?.hideKeyboard()
                        }
                        activity?.startHandlingTouches(touchDownY)
                        touchDownY = -1
                    }
                }
            }
        }

        lastTouchCoords = Pair(event.x, event.y)
        return shouldIntercept
    }

    fun gotLaunchers(appLaunchers: List<AppLauncher>) {
        val sorted = appLaunchers.sortedWith(
            compareBy(
                { it.title.normalizeString().lowercase() },
                { it.packageName }
            )
        )

        setupAdapter(sorted)
    }

    private fun getAdapter() = binding.allAppsGrid.adapter as? LaunchersAdapter

    private fun setupAdapter(launchers: List<AppLauncher>) {
        activity?.runOnUiThread {
            this.launchers = launchers
            settings = context.config.librarySettings
            categories = settings.categories { context.getString(it) }
            libraryAdapter.update(launchers, settings, categories)

            if (getAdapter() == null) {
                LaunchersAdapter(activity!!, this) {
                    activity?.launchApp((it as AppLauncher).packageName, it.activityName)
                    if (activity?.config?.closeAppDrawer == true) {
                        activity?.closeAppDrawer(delayed = true)
                    }
                    ignoreTouches = false
                    touchDownY = -1
                }.apply {
                    binding.allAppsGrid.itemAnimator = null
                    binding.allAppsGrid.adapter = this
                }
            }

            submitList(launchers)
        }
    }

    fun onIconHidden(item: HomeScreenGridItem) {
        val itemToRemove = launchers.firstOrNull {
            it.getLauncherIdentifier() == item.getItemIdentifier()
        }

        if (itemToRemove != null) {
            val position = launchers.indexOfFirst {
                it.getLauncherIdentifier() == item.getItemIdentifier()
            }

            launchers = launchers.toMutableList().apply {
                removeAt(position)
            }
            libraryAdapter.update(launchers, settings, categories)

            submitList(launchers)
        }
    }

    fun setupViews() {
        if (activity == null) {
            return
        }

        binding.allAppsFastscroller.updateColors(context.getProperPrimaryColor())
        setupDrawerBackground()
        val textColor = context.getProperTextColor()
        getAdapter()?.updateTextColor(textColor)
        binding.drawerGrid.setTextColor(textColor)
        binding.drawerList.setTextColor(textColor)
        binding.drawerLibrary.setTextColor(textColor)
        binding.categoryBack.setTextColor(textColor)
        binding.alphabetIndex.updateColors()

        binding.searchBar.beVisibleIf(context.config.showSearchBar)
        binding.searchBar.requireToolbar().beGone()
        binding.searchBar.updateColors()
        binding.searchBar.setupMenu()

        binding.searchBar.onSearchTextChangedListener = {
            submitList(launchers)
        }

        binding.searchBar.binding.topToolbarSearch.setOnEditorActionListener { _, actionId, _ ->
            if (binding.searchBar.getCurrentQuery().isEmpty()) return@setOnEditorActionListener false
            when (actionId) {
                EditorInfo.IME_ACTION_DONE,
                EditorInfo.IME_ACTION_SEARCH,
                EditorInfo.IME_ACTION_GO -> getAdapter()?.launchFirstApp() == true
                else -> false
            }
        }
    }

    private fun showNoResultsPlaceholderIfNeeded() {
        val itemCount = getAdapter()?.itemCount
        binding.noResultsPlaceholder.beVisibleIf(!binding.libraryCards.isVisible && itemCount == 0)
    }

    override fun onAppLauncherLongPressed(x: Float, y: Float, appLauncher: AppLauncher) {
        val gridItem = HomeScreenGridItem(
            id = null,
            left = -1,
            top = -1,
            right = -1,
            bottom = -1,
            page = 0,
            packageName = appLauncher.packageName,
            activityName = appLauncher.activityName,
            title = appLauncher.title,
            type = ITEM_TYPE_ICON,
            className = "",
            widgetId = -1,
            shortcutId = "",
            icon = null,
            docked = false,
            parentId = null,
            drawable = appLauncher.drawable
        )

        activity?.showHomeIconMenu(x, y, gridItem, true)
        ignoreTouches = true

        binding.searchBar.closeSearch()
    }

    fun onBackPressed(): Boolean {
        if (binding.searchBar.isSearchOpen) {
            binding.searchBar.closeSearch()
            return true
        }

        if (selectedCategory != null) {
            showCategories()
            return true
        }
        return false
    }

    private fun showCategories() {
        selectedCategory = null
        submitList(launchers)
    }

    private fun submitList(items: List<AppLauncher>) {
        val searchQuery = binding.searchBar.getCurrentQuery()
        val selected = categories.find { it.id == selectedCategory }
        val members = selected?.let { group ->
            items.filter { settings.categoryFor(it.getLauncherIdentifier(), it.category) == group.id }
        }.orEmpty()
        if (members.isEmpty()) selectedCategory = null
        val category = selected.takeIf { members.isNotEmpty() && searchQuery.isEmpty() }
        val showLibrary = mode == DrawerMode.LIBRARY && category == null && searchQuery.isEmpty()
        binding.libraryCards.beVisibleIf(showLibrary)
        binding.allAppsFastscroller.beVisibleIf(!showLibrary)
        binding.alphabetIndex.beVisibleIf(mode == DrawerMode.LIST)
        binding.allAppsFastscroller.isFastScrollEnabled = mode != DrawerMode.LIST && category == null
        binding.categoryBack.beVisibleIf(category != null)
        if (category != null) {
            val heading = context.getString(R.string.library_title_count, category.title, members.size)
            binding.categoryBack.text = heading
            binding.categoryBack.contentDescription = "$heading. ${context.getString(R.string.return_to_library)}"
        }
        if (showLibrary) {
            binding.noResultsPlaceholder.beGone()
            return
        }

        (binding.allAppsGrid.layoutManager as MyGridLayoutManager).spanCount = columns
        getAdapter()?.listMode = mode == DrawerMode.LIST
        val query = searchQuery.normalizeString()
        val filtered = when {
            query.isNotEmpty() -> items.filter { it.title.normalizeString().contains(query, ignoreCase = true) }
            category != null -> members
            else -> items
        }

        // Group once per result, preserving normalized title order within each letter.
        val sections = if (mode == DrawerMode.LIST) {
            filtered.groupBy { sectionLetter(it.title.normalizeString()) }.toSortedMap()
        } else null
        val display = sections?.values?.flatten() ?: filtered
        getAdapter()?.submitList(display) {
            showNoResultsPlaceholderIfNeeded()
            if (sections != null && mode == DrawerMode.LIST) {
                binding.alphabetIndex.setSections(sections.flatMap { (letter, apps) -> List(apps.size) { letter } })
                updateSection()
            }
        }
    }
}
