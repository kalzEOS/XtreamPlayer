package com.example.xtreamplayer.player

/**
 * Notices a live picture that has stopped moving. Its [maxAttempts] reconnects are shared with
 * the player's error retries, so a channel broken at the source is not reloaded forever.
 */
internal class LiveFreezeGuard(
    private val frozenMs: Long = 10_000L,
    private val startingMs: Long = 20_000L,
    private val healthyMs: Long = 30_000L,
    private val maxAttempts: Int = 3
) {
    enum class Action { NONE, RECONNECT, GIVE_UP }

    private var channel: String? = null
    private var progress = 0L
    private var stillSinceMs: Long? = null
    private var movingSinceMs: Long? = null
    private var hasMoved = false
    private var attempts = 0
    private var gaveUp = false

    /**
     * Called a couple of times a second. [progress] rises while the picture moves and
     * [shouldPlay] is false while paused or stopped.
     */
    fun tick(shouldPlay: Boolean, channel: String?, progress: Long, nowMs: Long): Action {
        follow(channel)
        // A reload moves progress backwards, which does not count.
        val moved = progress > this.progress
        this.progress = progress
        if (!shouldPlay) {
            stillSinceMs = null
            movingSinceMs = null
            return Action.NONE
        }
        if (moved) {
            hasMoved = true
            stillSinceMs = null
            val since = movingSinceMs ?: nowMs.also { movingSinceMs = it }
            if (nowMs - since >= healthyMs) {
                attempts = 0
                gaveUp = false
            }
            return Action.NONE
        }
        val since = stillSinceMs ?: nowMs.also { stillSinceMs = it }
        // One missed step between ticks is not a freeze and keeps the healthy run going.
        if (nowMs - since >= 2_000L) movingSinceMs = null
        if (gaveUp || nowMs - since < if (hasMoved) frozenMs else startingMs) return Action.NONE
        return retry(channel)
    }

    /** Takes one of the channel's reconnects, or says to give up (once) when none are left. */
    fun retry(channel: String?): Action {
        follow(channel)
        if (gaveUp) return Action.NONE
        if (attempts >= maxAttempts) {
            gaveUp = true
            return Action.GIVE_UP
        }
        attempts++
        restart()
        return Action.RECONNECT
    }

    private fun follow(channel: String?) {
        if (channel == this.channel) return
        this.channel = channel
        attempts = 0
        gaveUp = false
        restart()
    }

    private fun restart() {
        stillSinceMs = null
        movingSinceMs = null
        hasMoved = false
    }
}
