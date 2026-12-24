package org.fossify.home.views

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.home.helpers.DRAWER_ALPHABET
import org.fossify.home.helpers.sectionStarts

class AlphabetIndex(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    var jumpTo: (Int) -> Unit = {}
    private var starts = emptyMap<Char, Int>()
    private var letters = emptyList<Char>()
    private var active: Char? = null
    private var pressedLetter: Char? = null
    private val labels = DRAWER_ALPHABET.map { letter ->
        TextView(context).apply {
            text = letter.toString()
            gravity = Gravity.CENTER
            includeFontPadding = false
            setOnClickListener { starts[letter]?.let(jumpTo) }
            addView(this, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }
    }

    init {
        orientation = VERTICAL
    }

    fun setSections(sections: List<Char>) {
        letters = sections
        starts = sectionStarts(letters)
        updateColors()
    }

    fun highlight(position: Int) {
        val current = letters.getOrNull(position)
        if (current != active) {
            active = current
            updateColors()
        }
    }

    fun updateColors() {
        val normal = context.getProperTextColor()
        val accent = context.getProperPrimaryColor()
        labels.forEachIndexed { index, label ->
            val letter = DRAWER_ALPHABET[index]
            val selected = letter == (pressedLetter ?: active)
            label.isEnabled = letter in starts
            label.alpha = if (label.isEnabled) 1f else 0.35f
            label.setTextColor(if (selected) accent else normal)
            label.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            label.isSelected = selected
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom
        val slot = available.toFloat() / labels.size
        val size = minOf(slot * 0.78f, 15f * resources.displayMetrics.density)
        labels.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, size.coerceAtLeast(1f)) }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onInterceptTouchEvent(event: MotionEvent) = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent.requestDisallowInterceptTouchEvent(true)
                val usableHeight = (height - paddingTop - paddingBottom).coerceAtLeast(1)
                val index = ((event.y - paddingTop) * labels.size / usableHeight).toInt().coerceIn(labels.indices)
                val letter = DRAWER_ALPHABET[index]
                if (letter != pressedLetter && letter in starts) {
                    pressedLetter = letter
                    labels[index].performClick()
                    updateColors()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressedLetter = null
                updateColors()
                parent.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}
