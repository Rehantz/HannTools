package com.hannzy.mapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Panel(
    mappingOn: Boolean,
    profileName: String,
    onDrag: (Float, Float) -> Unit,
    onToggleMapping: () -> Unit,
    onEdit: () -> Unit,
    onMouse: () -> Unit,
    onNextProfile: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val drag by rememberUpdatedState(onDrag)
    Column(horizontalAlignment = Alignment.Start) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(PanelColor)
                .border(2.dp, if (mappingOn) Accent else Color.Gray, CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        drag(amount.x, amount.y)
                    }
                }
                .clickable { open = !open },
            contentAlignment = Alignment.Center,
        ) { Text("H", color = if (mappingOn) Accent else Color.White, fontSize = 20.sp) }

        if (open) {
            Column(
                Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PanelColor)
                    .padding(4.dp)
            ) {
                TextButton(onClick = onToggleMapping) {
                    Text(if (mappingOn) "Mapping: ON" else "Mapping: OFF")
                }
                TextButton(onClick = { open = false; onEdit() }) { Text("Edit keys") }
                TextButton(onClick = onMouse) { Text("Virtual mouse") }
                TextButton(onClick = onNextProfile) { Text("Profile: $profileName") }
            }
        }
    }
}

@Composable
fun Trackpad(onMove: (Float, Float) -> Unit, onClick: () -> Unit, onLongClick: () -> Unit) {
    val move by rememberUpdatedState(onMove)
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    Box(
        Modifier
            .padding(12.dp)
            .size(180.dp, 130.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PanelColor)
            .border(1.dp, Accent, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    move(amount.x, amount.y)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { click() }, onLongPress = { longClick() })
            },
        contentAlignment = Alignment.Center,
    ) { Text("drag: move\ntap: click\nhold: long click", color = Color.Gray, fontSize = 12.sp) }
}

@Composable
fun MouseCursor() {
    Canvas(Modifier.size(24.dp)) {
        val arrow = Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, size.height * 0.9f)
            lineTo(size.width * 0.65f, size.height * 0.65f)
            close()
        }
        drawPath(arrow, Accent)
    }
}

