package com.example.xtreamplayer.player

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.widget.TextView

/**
 * A TextView that keeps the scroll position its ticker animation set. A plain one jumps back to
 * the start for a frame whenever the controls are laid out again, such as on each clock update.
 */
@SuppressLint("AppCompatCustomView")
class TickerTextView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    TextView(context, attrs) {

    override fun onPreDraw(): Boolean {
        val x = scrollX
        val draw = super.onPreDraw()
        if (scrollX == x) return draw
        scrollTo(x, scrollY)
        return true
    }
}
