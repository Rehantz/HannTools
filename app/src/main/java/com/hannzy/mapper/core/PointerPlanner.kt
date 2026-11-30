package com.hannzy.mapper.core

import kotlin.math.min
import kotlin.math.sqrt

/** One finger's movement during one gesture frame, in pixels. */
data class Segment(
    val pointerId: Int,
    val from: Point,
    val to: Point,
    val isNew: Boolean,
    val willContinue: Boolean,
)

/**
 * Turns key presses into virtual fingers. Android cancels a running gesture when a new
 * one is dispatched, so all fingers must be advanced together, frame by frame.
 * No Android imports here, so it can be unit tested on the JVM.
 */
class PointerPlanner(private var width: Float, private var height: Float) {
    private class Finger(var target: Point, var last: Point) {
        var isNew = true
        var released = false
        var restart = false
        val path = ArrayDeque<Point>()
        var autoRelease = false
    }

    private val fingers = LinkedHashMap<Int, Finger>()
    private val downKeys = mutableSetOf<Int>()

    val hasWork: Boolean get() = fingers.isNotEmpty()

    fun resize(w: Float, h: Float) {
        if (w != width || h != height) {
            reset()
            width = w
            height = h
        }
    }

    fun reset() {
        fingers.clear()
        downKeys.clear()
    }

    /** Lifts every finger on the next frame, so none stays stuck down. */
    fun releaseAll() {
        downKeys.clear()
        for (f in fingers.values) {
            f.path.clear()
            f.restart = false
            f.released = true
        }
    }

    /** Returns true if the key belongs to a binding and should be consumed. */
    fun onKey(profile: Profile, key: Int, down: Boolean): Boolean {
        val matches = profile.bindings.filter { key in it.keys }
        if (matches.isEmpty()) return false
        if (down) {
            if (!downKeys.add(key)) return true // key repeat
        } else {
            downKeys.remove(key)
        }
        for (b in matches) when (b.kind) {
            Kind.TAP -> if (down) press(b.id, px(b.pos)).autoRelease = true
            Kind.HOLD -> if (down) press(b.id, px(b.pos)) else fingers[b.id]?.released = true
            Kind.SWIPE -> if (down) {
                val f = press(b.id, px(b.pos))
                val a = px(b.pos)
                val z = px(b.end)
                f.path.clear()
                for (i in 1..SWIPE_FRAMES) {
                    val t = i.toFloat() / SWIPE_FRAMES
                    f.path.add(Point(a.x + (z.x - a.x) * t, a.y + (z.y - a.y) * t))
                }
                f.autoRelease = true
            }
            Kind.JOYSTICK -> updateJoystick(b)
        }
        return true
    }

    private fun updateJoystick(b: Binding) {
        val (up, left, down, right) = b.keys
        var dx = 0f
        var dy = 0f
        if (up in downKeys) dy -= 1f
        if (down in downKeys) dy += 1f
        if (left in downKeys) dx -= 1f
        if (right in downKeys) dx += 1f
        if (b.keys.none { it in downKeys }) {
            fingers[b.id]?.released = true
            return
        }
        val c = px(b.pos)
        val len = sqrt(dx * dx + dy * dy)
        val r = b.radius * min(width, height)
        val target = if (len == 0f) c else clamp(Point(c.x + dx / len * r, c.y + dy / len * r))
        val existing = fingers[b.id]
        if (existing == null) {
            fingers[b.id] = Finger(target, c)
        } else {
            existing.target = target
            existing.released = false
        }
    }

    private fun press(id: Int, at: Point): Finger {
        val old = fingers[id]
        if (old != null) {
            // Already on screen: lift on the next frame, then touch again.
            if (!old.isNew) old.restart = true
            return old
        }
        return Finger(at, at).also { fingers[id] = it }
    }

    /** Produces the next frame and forgets fingers that lift in it. */
    fun nextFrame(): List<Segment> {
        val out = mutableListOf<Segment>()
        val iterator = fingers.entries.iterator()
        val restarts = mutableListOf<Pair<Int, Finger>>()
        while (iterator.hasNext() && out.size < MAX_FINGERS) {
            val (id, f) = iterator.next()
            val to = f.path.removeFirstOrNull() ?: f.target
            f.target = to
            // A new finger always stays down for at least one frame.
            val lift = f.restart ||
                (!f.isNew && f.path.isEmpty() && (f.released || f.autoRelease))
            out += Segment(id, f.last, to, f.isNew, !lift)
            f.last = to
            f.isNew = false
            if (lift) {
                iterator.remove()
                if (f.restart) {
                    val start = f.last
                    restarts += id to Finger(start, start).also { it.autoRelease = f.autoRelease }
                }
            }
        }
        for ((id, f) in restarts) fingers[id] = f
        return out
    }

    private fun px(p: Point) = clamp(Point(p.x * width, p.y * height))

    private fun clamp(p: Point) =
        Point(p.x.coerceIn(0f, width - 1f), p.y.coerceIn(0f, height - 1f))

    companion object {
        const val SWIPE_FRAMES = 6
        const val MAX_FINGERS = 10
    }
}

