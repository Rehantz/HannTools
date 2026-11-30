package com.hannzy.mapper.service

import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.hannzy.mapper.core.Store
import com.hannzy.mapper.ui.EditorOverlay
import com.hannzy.mapper.ui.HannzyTheme
import com.hannzy.mapper.ui.MouseCursor
import com.hannzy.mapper.ui.Panel
import com.hannzy.mapper.ui.Trackpad
import kotlin.math.roundToInt

private const val WRAP = WindowManager.LayoutParams.WRAP_CONTENT

/** Owns every floating window. Accessibility overlays need no extra permission. */
class OverlayController(private val service: MapperAccessibilityService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private val owner = OverlayOwner()
    private val handler = Handler(Looper.getMainLooper())

    private var panel: View? = null
    private var editor: View? = null
    private var pad: View? = null
    private var cursor: View? = null
    private var cursorParams: WindowManager.LayoutParams? = null
    private var cursorX = 0f
    private var cursorY = 0f

    private fun params(w: Int, h: Int, extraFlags: Int = 0) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or extraFlags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        // Draw under the notch so editor coordinates match touch coordinates.
        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun add(p: WindowManager.LayoutParams, content: @Composable () -> Unit): View {
        val view = ComposeView(service).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent { HannzyTheme { content() } }
        }
        wm.addView(view, p)
        return view
    }

    private fun remove(view: View?) {
        if (view != null && view.isAttachedToWindow) wm.removeView(view)
    }

    fun showBubble() {
        remove(panel)
        val p = params(WRAP, WRAP).apply { y = 120 }
        panel = add(p) {
            Panel(
                mappingOn = service.mappingEnabled,
                profileName = Store.active.name,
                onDrag = { dx, dy ->
                    p.x += dx.roundToInt()
                    p.y += dy.roundToInt()
                    panel?.let { wm.updateViewLayout(it, p) }
                },
                onToggleMapping = { service.toggleMapping(!service.mappingEnabled) },
                onEdit = ::showEditor,
                onMouse = ::toggleMouse,
                onNextProfile = {
                    service.releaseFingers()
                    Store.select((Store.activeIndex + 1) % Store.profiles.size)
                },
            )
        }
    }

    private fun showEditor() {
        if (editor != null) return
        service.toggleMapping(false)
        hideMouse()
        remove(panel)
        panel = null
        val (w, h) = service.screenSize()
        val full = params(w, h)
        if (Build.VERSION.SDK_INT >= 30) full.fitInsetsTypes = 0
        editor = add(full) {
            EditorOverlay(
                initial = Store.active.bindings,
                captureKey = { service.keyCapture = it },
                onSave = {
                    Store.updateActive(it)
                    closeEditor()
                },
                onCancel = ::closeEditor,
            )
        }
    }

    private fun closeEditor() {
        service.keyCapture = null
        // Posted so the view is not removed while handling its own click.
        handler.post {
            remove(editor)
            editor = null
            showBubble()
        }
    }

    private fun toggleMouse() {
        if (pad != null) {
            hideMouse()
            return
        }
        val (w, h) = service.screenSize()
        cursorX = w / 2f
        cursorY = h / 2f
        val cp = params(WRAP, WRAP, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE).apply {
            x = cursorX.roundToInt()
            y = cursorY.roundToInt()
        }
        cursorParams = cp
        cursor = add(cp) { MouseCursor() }

        val pp = params(WRAP, WRAP).apply { gravity = Gravity.BOTTOM or Gravity.END }
        pad = add(pp) {
            Trackpad(
                onMove = ::moveCursor,
                onClick = { click(40) },
                onLongClick = { click(600) },
            )
        }
    }

    private fun moveCursor(dx: Float, dy: Float) {
        val (w, h) = service.screenSize()
        cursorX = (cursorX + dx * Store.sensitivity).coerceIn(0f, w - 1f)
        cursorY = (cursorY + dy * Store.sensitivity).coerceIn(0f, h - 1f)
        val cp = cursorParams ?: return
        cp.x = cursorX.roundToInt()
        cp.y = cursorY.roundToInt()
        cursor?.let { wm.updateViewLayout(it, cp) }
    }

    private fun click(durationMs: Long) {
        // Wait for the real finger to leave, or Android cancels the injected touch.
        handler.postDelayed({
            // A click on the trackpad itself would trigger another click, forever.
            if (!isOverPad(cursorX, cursorY)) service.tapAt(cursorX, cursorY, durationMs)
        }, 80)
    }

    private fun isOverPad(x: Float, y: Float): Boolean {
        val view = pad ?: return false
        val at = IntArray(2)
        view.getLocationOnScreen(at)
        return x >= at[0] && x < at[0] + view.width && y >= at[1] && y < at[1] + view.height
    }

    private fun hideMouse() {
        handler.removeCallbacksAndMessages(null)
        remove(pad)
        remove(cursor)
        pad = null
        cursor = null
    }

    fun onRotate() {
        hideMouse()
        editor?.let {
            val (w, h) = service.screenSize()
            val p = it.layoutParams as WindowManager.LayoutParams
            p.width = w
            p.height = h
            wm.updateViewLayout(it, p)
        }
    }

    fun destroy() {
        hideMouse()
        remove(editor)
        remove(panel)
        editor = null
        panel = null
        owner.destroy()
    }
}

