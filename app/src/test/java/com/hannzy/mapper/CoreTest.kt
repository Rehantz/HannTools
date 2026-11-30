package com.hannzy.mapper

import com.hannzy.mapper.core.*
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    private val tap = Binding(1, Kind.TAP, listOf(10), Point(0.5f, 0.5f))
    private val hold = Binding(2, Kind.HOLD, listOf(11), Point(0.8f, 0.8f))
    private val stick = Binding(3, Kind.JOYSTICK, listOf(1, 2, 3, 4), Point(0.2f, 0.5f), radius = 0.1f)
    private val swipe = Binding(4, Kind.SWIPE, listOf(12), Point(0.1f, 0.1f), Point(0.7f, 0.1f))
    private val profile = Profile("t", listOf(tap, hold, stick, swipe))
    private fun planner() = PointerPlanner(1000f, 500f)

    @Test fun codecRoundTrip() {
        val list = listOf(profile, Profile("empty"))
        assertEquals(list, ProfileCodec.decode(ProfileCodec.encode(list)))
    }

    @Test fun codecSkipsDamagedLines() {
        val out = ProfileCodec.decode("junk\nP|a\nB|x|y\nB|1|NOPE|1|0|0|0|0|0\nB|1|JOYSTICK|1|0|0|0|0|0")
        assertEquals(listOf(Profile("a")), out)
    }

    @Test fun unboundKeyPassesThrough() {
        assertFalse(planner().onKey(profile, 99, true))
    }

    @Test fun tapGoesDownThenLifts() {
        val p = planner()
        p.onKey(profile, 10, true)
        p.onKey(profile, 10, false)
        val first = p.nextFrame().single()
        assertTrue(first.isNew && first.willContinue)
        assertEquals(Point(500f, 250f), first.to)
        val second = p.nextFrame().single()
        assertFalse(second.isNew || second.willContinue)
        assertFalse(p.hasWork)
    }

    @Test fun holdStaysDownUntilReleased() {
        val p = planner()
        p.onKey(profile, 11, true)
        repeat(5) { assertTrue(p.nextFrame().single().willContinue) }
        p.onKey(profile, 11, false)
        assertFalse(p.nextFrame().single().willContinue)
        assertFalse(p.hasWork)
    }

    @Test fun joystickAndHoldShareAFrame() {
        val p = planner()
        p.onKey(profile, 1, true)
        p.onKey(profile, 11, true)
        assertEquals(2, p.nextFrame().size)
    }

    @Test fun joystickDirectionAndRelease() {
        val p = planner()
        p.onKey(profile, 1, true)
        assertEquals(Point(200f, 200f), p.nextFrame().single().to)
        p.onKey(profile, 4, true)
        val diagonal = p.nextFrame().single()
        assertEquals(235.36f, diagonal.to.x, 0.1f)
        assertEquals(214.64f, diagonal.to.y, 0.1f)
        assertEquals(Point(200f, 200f), diagonal.from)
        p.onKey(profile, 1, false)
        p.onKey(profile, 4, false)
        assertFalse(p.nextFrame().single().willContinue)
        assertFalse(p.hasWork)
    }

    @Test fun swipeEndsAtTarget() {
        val p = planner()
        p.onKey(profile, 12, true)
        val frames = mutableListOf<Segment>()
        while (p.hasWork && frames.size < 20) frames += p.nextFrame()
        assertEquals(PointerPlanner.SWIPE_FRAMES, frames.size)
        assertEquals(700f, frames.last().to.x, 0.1f)
        assertFalse(frames.last().willContinue)
    }

    @Test fun repressLiftsThenTouchesAgain() {
        val p = planner()
        p.onKey(profile, 10, true)
        p.nextFrame()
        p.onKey(profile, 10, false)
        p.onKey(profile, 10, true)
        assertFalse(p.nextFrame().single().willContinue)
        assertTrue(p.nextFrame().single().isNew)
    }

    @Test fun releaseAllLiftsHeldFingers() {
        val p = planner()
        p.onKey(profile, 11, true)
        p.onKey(profile, 1, true)
        p.nextFrame()
        p.releaseAll()
        assertTrue(p.nextFrame().none { it.willContinue })
        assertFalse(p.hasWork)
    }
}

