package com.example.xtreamplayer.player

import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView

private const val SUBTITLE_TICK_MS = 50L

/**
 * Draws shifted subtitles over the player's own subtitle view, so a timing change
 * never touches the media item. With no offset the player's view is used as before.
 */
@OptIn(UnstableApi::class)
internal class SubtitleShiftOverlay(private val host: PlayerView) {
    var shifted: ShiftedSubtitles? = null
        set(value) {
            if (field == value) return
            field = value
            shownCues = null
            restart()
        }

    private var overlay: SubtitleView? = null
    private var shownCues: List<Cue>? = null
    private val tick = object : Runnable {
        override fun run() {
            render()
            host.postDelayed(this, SUBTITLE_TICK_MS)
        }
    }

    /** The overlay, created on first use so appearance settings can be applied to it. */
    fun view(): SubtitleView? {
        overlay?.let { return it }
        val original = host.subtitleView ?: return null
        val parent = original.parent as? ViewGroup ?: return null
        return SubtitleView(host.context).also {
            it.setUserDefaultStyle()
            it.setUserDefaultTextSize()
            it.visibility = View.GONE
            parent.addView(it, parent.indexOfChild(original) + 1, original.layoutParams)
            overlay = it
        }
    }

    fun restart() {
        host.removeCallbacks(tick)
        val active = shifted
        if (active != null && active.offsetMs != 0L && host.isAttachedToWindow) {
            tick.run()
        } else {
            showOriginal()
        }
    }

    fun stop() = host.removeCallbacks(tick)

    private fun render() {
        val active = shifted ?: return
        val player = host.player
        // Stays out of the way when subtitles are off or a different track is chosen.
        if (player == null || active.label !in player.selectedTextLabels()) {
            showOriginal()
            return
        }
        val view = view() ?: return
        host.subtitleView?.visibility = View.INVISIBLE
        view.visibility = View.VISIBLE
        val cues = active.cuesAt(player.currentPosition)
        if (cues != shownCues) {
            view.setCues(cues)
            shownCues = cues
        }
    }

    private fun showOriginal() {
        overlay?.visibility = View.GONE
        host.subtitleView?.visibility = View.VISIBLE
    }
}
