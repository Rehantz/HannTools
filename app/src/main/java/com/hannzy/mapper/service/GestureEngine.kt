package com.hannzy.mapper.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import com.hannzy.mapper.core.PointerPlanner

private const val FRAME_MS = 30L

/** Feeds planner frames to Android one at a time, using continued strokes. */
class GestureEngine(
    private val service: AccessibilityService,
    private val planner: PointerPlanner,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val strokes = HashMap<Int, StrokeDescription>()
    private var busy = false
    private var generation = 0

    fun kick() {
        if (!busy) step()
    }

    fun stop() {
        generation++
        busy = false
        strokes.clear()
        planner.reset()
    }

    private fun step() {
        if (!planner.hasWork) {
            busy = false
            return
        }
        val builder = GestureDescription.Builder()
        var count = 0
        for (s in planner.nextFrame()) {
            val path = Path().apply {
                moveTo(s.from.x, s.from.y)
                if (s.from != s.to) lineTo(s.to.x, s.to.y)
            }
            val previous = if (s.isNew) null else strokes[s.pointerId]
            val stroke = previous?.continueStroke(path, 0, FRAME_MS, s.willContinue)
                ?: StrokeDescription(path, 0, FRAME_MS, s.willContinue)
            if (s.willContinue) strokes[s.pointerId] = stroke else strokes.remove(s.pointerId)
            builder.addStroke(stroke)
            count++
        }
        if (count == 0) {
            busy = false
            return
        }
        busy = true
        val mine = generation
        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (mine == generation) step()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                // Usually a real finger touched the screen.
                if (mine == generation) stop()
            }
        }
        if (!service.dispatchGesture(builder.build(), callback, handler)) stop()
    }
}

