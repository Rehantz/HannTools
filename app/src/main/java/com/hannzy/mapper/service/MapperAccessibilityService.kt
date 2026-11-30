package com.hannzy.mapper.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.res.Configuration
import android.graphics.Path
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hannzy.mapper.core.PointerPlanner
import com.hannzy.mapper.core.Store

private val SYSTEM_KEYS = setOf(
    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER,
    KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN,
    KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_APP_SWITCH,
)

class MapperAccessibilityService : AccessibilityService() {
    private val planner = PointerPlanner(1f, 1f)
    private lateinit var engine: GestureEngine
    private var overlays: OverlayController? = null
    private val consumed = mutableSetOf<Int>()

    var mappingEnabled by mutableStateOf(false)
        private set

    /** Set by the editor while it waits for the user to press a key. */
    var keyCapture: ((Int) -> Unit)? = null

    override fun onServiceConnected() {
        Store.init(this)
        engine = GestureEngine(this, planner)
        overlays = OverlayController(this).also { it.showBubble() }
        running = true
    }

    fun toggleMapping(on: Boolean) {
        releaseFingers()
        mappingEnabled = on
    }

    fun releaseFingers() {
        planner.releaseAll()
        engine.kick()
    }

    fun screenSize(): Pair<Int, Int> {
        val display = getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)
        return metrics.widthPixels to metrics.heightPixels
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val key = event.keyCode
        if (key in SYSTEM_KEYS) return false
        val down = event.action == KeyEvent.ACTION_DOWN

        // Always swallow the release of a key whose press we swallowed.
        val wasConsumed = !down && consumed.remove(key)

        val capture = keyCapture
        if (capture != null && down) {
            keyCapture = null
            consumed.add(key)
            capture(key)
            return true
        }
        if (!mappingEnabled) return wasConsumed

        val (w, h) = screenSize()
        planner.resize(w.toFloat(), h.toFloat())
        val mapped = planner.onKey(Store.active, key, down)
        if (mapped) {
            if (down) consumed.add(key)
            engine.kick()
        }
        return mapped || wasConsumed
    }

    /** Single tap used by the virtual mouse. */
    fun tapAt(x: Float, y: Float, durationMs: Long) {
        engine.stop()
        val path = Path().apply { moveTo(x.coerceAtLeast(0f), y.coerceAtLeast(0f)) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::engine.isInitialized) engine.stop()
        overlays?.onRotate()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        if (::engine.isInitialized) engine.stop()
    }

    override fun onDestroy() {
        running = false
        if (::engine.isInitialized) engine.stop()
        overlays?.destroy()
        overlays = null
        super.onDestroy()
    }

    companion object {
        var running by mutableStateOf(false)
            private set
    }
}

