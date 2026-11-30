package com.hannzy.mapper.ui

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hannzy.mapper.core.Binding
import com.hannzy.mapper.core.Kind
import com.hannzy.mapper.core.Point
import kotlin.math.roundToInt

private fun keyName(code: Int) = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")

private fun label(b: Binding) = when (b.kind) {
    Kind.JOYSTICK -> b.keys.joinToString("") { keyName(it) }
    Kind.TAP -> keyName(b.keys[0])
    Kind.HOLD -> keyName(b.keys[0]) + "\nhold"
    Kind.SWIPE -> keyName(b.keys[0]) + "\nswipe"
}

/** Full-screen layer for placing keys on top of the running app. */
@Composable
fun EditorOverlay(
    initial: List<Binding>,
    captureKey: ((Int) -> Unit) -> Unit,
    onSave: (List<Binding>) -> Unit,
    onCancel: () -> Unit,
) {
    var bindings by remember { mutableStateOf(initial) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var prompt by remember { mutableStateOf("Add a control, then drag it into place") }

    fun add(kind: Kind) {
        val id = (bindings.maxOfOrNull { it.id } ?: 0) + 1
        if (kind == Kind.JOYSTICK) {
            val wasd = listOf(
                KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A,
                KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D,
            )
            bindings = bindings + Binding(id, kind, wasd, Point(0.2f, 0.7f))
            selected = id
            prompt = "WASD joystick added"
        } else {
            prompt = "Press a key on your keyboard..."
            captureKey { code ->
                val end = if (kind == Kind.SWIPE) Point(0.7f, 0.5f) else Point(0.5f, 0.5f)
                bindings = bindings + Binding(id, kind, listOf(code), Point(0.5f, 0.5f), end)
                selected = id
                prompt = "Drag it into place"
            }
        }
    }

    fun update(id: Int, change: (Binding) -> Binding) {
        bindings = bindings.map { if (it.id == id) change(it) else it }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0x99000000))) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()

        Canvas(Modifier.fillMaxSize()) {
            for (b in bindings) {
                if (b.kind == Kind.SWIPE) {
                    drawLine(
                        Accent,
                        Offset(b.pos.x * w, b.pos.y * h),
                        Offset(b.end.x * w, b.end.y * h),
                        strokeWidth = 4f,
                    )
                }
            }
        }

        for (b in bindings) {
            key(b.id) {
                Marker(label(b), b.pos, w, h, selected == b.id, { selected = b.id }) { p ->
                    update(b.id) { it.copy(pos = p) }
                }
                if (b.kind == Kind.SWIPE) {
                    Marker("end", b.end, w, h, selected == b.id, { selected = b.id }) { p ->
                        update(b.id) { it.copy(end = p) }
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PanelColor)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(prompt, color = Color.White, fontSize = 13.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton({ add(Kind.TAP) }) { Text("+Tap") }
                TextButton({ add(Kind.HOLD) }) { Text("+Hold") }
                TextButton({ add(Kind.SWIPE) }) { Text("+Swipe") }
                TextButton({ add(Kind.JOYSTICK) }) { Text("+WASD") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(
                    onClick = {
                        bindings = bindings.filterNot { it.id == selected }
                        selected = null
                    },
                    enabled = selected != null,
                ) { Text("Delete") }
                TextButton({ onSave(bindings) }) { Text("Save") }
                TextButton(onCancel) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun Marker(
    text: String,
    pos: Point,
    width: Float,
    height: Float,
    selected: Boolean,
    onSelect: () -> Unit,
    onMove: (Point) -> Unit,
) {
    val size = 56.dp
    val half = with(LocalDensity.current) { size.toPx() / 2 }
    val current by rememberUpdatedState(pos)
    val move by rememberUpdatedState(onMove)
    val select by rememberUpdatedState(onSelect)
    Box(
        Modifier
            .offset {
                IntOffset(
                    (pos.x * width - half).roundToInt(),
                    (pos.y * height - half).roundToInt(),
                )
            }
            .size(size)
            .clip(CircleShape)
            .background(PanelColor)
            .border(if (selected) 3.dp else 1.dp, if (selected) Accent else Color.White, CircleShape)
            .pointerInput(width, height) {
                detectDragGestures(onDragStart = { select() }) { change, amount ->
                    change.consume()
                    move(
                        Point(
                            (current.x + amount.x / width).coerceIn(0f, 1f),
                            (current.y + amount.y / height).coerceIn(0f, 1f),
                        )
                    )
                }
            }
            .clickable { onSelect() },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontSize = 11.sp) }
}

