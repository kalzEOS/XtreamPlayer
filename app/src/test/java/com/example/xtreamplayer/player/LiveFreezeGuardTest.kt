package com.example.xtreamplayer.player

import com.example.xtreamplayer.player.LiveFreezeGuard.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveFreezeGuardTest {

    private val guard = LiveFreezeGuard()
    private var now = 0L
    private var position = 0L

    private fun run(seconds: Int, moving: Boolean, shouldPlay: Boolean = true): List<Action> =
        (1..seconds * 2).map {
            now += 500
            if (moving) position += 500
            guard.tick(shouldPlay, "channel", position, now)
        }.filter { it != Action.NONE }

    @Test
    fun frozenPictureReconnectsThreeTimesThenGivesUpOnce() {
        run(5, moving = true)

        assertEquals(
            listOf(Action.RECONNECT, Action.RECONNECT, Action.RECONNECT, Action.GIVE_UP),
            run(120, moving = false)
        )
    }

    @Test
    fun aHealthyStretchEarnsNewAttempts() {
        run(5, moving = true)
        run(60, moving = false)
        run(40, moving = true)

        assertEquals(Action.RECONNECT, run(11, moving = false).single())
    }

    @Test
    fun errorRetriesUseTheSameAllowance() {
        run(5, moving = true)
        repeat(3) { assertEquals(Action.RECONNECT, guard.retry("channel")) }

        assertEquals(Action.GIVE_UP, guard.retry("channel"))
        assertEquals(emptyList<Action>(), run(60, moving = false))
    }

    @Test
    fun pausingIsNotAFreeze() {
        run(5, moving = true)

        assertEquals(emptyList<Action>(), run(60, moving = false, shouldPlay = false))
    }
}
