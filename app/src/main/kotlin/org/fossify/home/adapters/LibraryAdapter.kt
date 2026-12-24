package org.fossify.home.adapters

import android.annotation.SuppressLint
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.home.R
import org.fossify.home.databinding.ItemLibraryCardBinding
import org.fossify.home.models.AppLauncher
import org.fossify.home.models.LibraryCategory
import org.fossify.home.models.LibrarySettings

class LibraryAdapter(private val openCategory: (LibraryCategory) -> Unit) :
    RecyclerView.Adapter<LibraryAdapter.Card>() {

    private var groups = emptyList<Pair<LibraryCategory, List<AppLauncher>>>()

    @SuppressLint("NotifyDataSetChanged")
    fun update(apps: List<AppLauncher>, settings: LibrarySettings, categories: List<LibraryCategory>) {
        val grouped = apps.groupBy { settings.categoryFor(it.getLauncherIdentifier(), it.category) }
        groups = categories.mapNotNull { category ->
            grouped[category.id]?.let { category to it }
        }
        notifyDataSetChanged()
    }

    override fun getItemCount() = groups.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Card {
        return Card(ItemLibraryCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: Card, position: Int) {
        val (category, apps) = groups[position]
        with(holder.binding) {
            val context = root.context
            val color = context.getProperTextColor()
            categoryTitle.setTextColor(color)
            val heading = context.getString(R.string.library_title_count, category.title, apps.size)
            categoryTitle.text = SpannableString(heading).apply {
                setSpan(
                    ForegroundColorSpan(ColorUtils.setAlphaComponent(color, 170)),
                    category.title.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            secondRow.isVisible = apps.size > 2
            listOf(preview1, preview2, preview3, preview4).forEachIndexed { index, preview ->
                val app = apps.getOrNull(index)
                preview.isVisible = app != null
                preview.setImageDrawable(app?.drawable)
            }
            root.setOnClickListener { openCategory(category) }
        }
    }

    class Card(val binding: ItemLibraryCardBinding) : RecyclerView.ViewHolder(binding.root)
}
