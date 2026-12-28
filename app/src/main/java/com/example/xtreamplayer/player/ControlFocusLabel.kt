package com.example.xtreamplayer.player

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import com.example.xtreamplayer.R
import kotlin.math.roundToInt

/** Names the focused control button, since the icons alone are not always obvious. */
internal class ControlFocusLabel(private val host: FrameLayout) {

    private val density = host.resources.displayMetrics.density

    private val label = TextView(host.context).apply {
        visibility = View.GONE
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        background = GradientDrawable().apply {
            setColor(0xF2101624.toInt())
            cornerRadius = 6 * density
        }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    // Runs before each frame, so the label follows focus, fading and hiding of the controls.
    private val follow = ViewTreeObserver.OnPreDrawListener {
        update()
        true
    }

    fun start() {
        if (label.parent == null) {
            host.addView(
                label,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        host.viewTreeObserver.addOnPreDrawListener(follow)
    }

    fun stop() {
        host.viewTreeObserver.removeOnPreDrawListener(follow)
        label.visibility = View.GONE
    }

    private fun update() {
        val button = host.findFocus()?.takeIf {
            host.hasWindowFocus() && it.isShown && (it is ImageButton || it is Button || it.id == R.id.exo_resize_mode)
        }
        val name = button?.contentDescription
        if (button == null || name.isNullOrEmpty()) {
            if (label.visibility != View.GONE) label.visibility = View.GONE
            return
        }
        if (label.text.toString() != name.toString()) {
            label.typeface = host.findViewById<TextView>(R.id.exo_title)?.typeface
            label.text = name
        }
        // Stays invisible until it has been measured, so it never flashes in the corner.
        if (label.visibility != View.VISIBLE) label.visibility = View.VISIBLE
        if (label.width == 0 || label.isLayoutRequested) {
            label.alpha = 0f
            return
        }

        val hostAt = IntArray(2).also(host::getLocationInWindow)
        val buttonAt = IntArray(2).also(button::getLocationInWindow)
        val gap = dp(6)
        val x = buttonAt[0] - hostAt[0] + (button.width - label.width) / 2
        val above = buttonAt[1] - hostAt[1] - label.height - gap
        // The back button sits at the very top, so its name goes underneath.
        val y = if (above >= 0) above else buttonAt[1] - hostAt[1] + button.height + gap
        label.translationX = x.coerceIn(gap, (host.width - label.width - gap).coerceAtLeast(gap)).toFloat()
        label.translationY = y.toFloat()
        label.alpha = generateSequence(button.parent as? View) { it.parent as? View }
            .takeWhile { it !== host }
            .fold(1f) { alpha, view -> alpha * view.alpha }
    }

    private fun dp(value: Int) = (value * density).roundToInt()
}
