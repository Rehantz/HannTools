package com.hannzy.mapper.core

/** Positions are fractions of the screen (0..1), so profiles survive different resolutions. */
data class Point(val x: Float, val y: Float)

enum class Kind { TAP, HOLD, JOYSTICK, SWIPE }

data class Binding(
    val id: Int,
    val kind: Kind,
    /** TAP/HOLD/SWIPE: one Android key code. JOYSTICK: up, left, down, right. */
    val keys: List<Int>,
    val pos: Point,
    /** SWIPE only. */
    val end: Point = pos,
    /** JOYSTICK only, as a fraction of the screen's shorter side. */
    val radius: Float = 0.12f,
)

data class Profile(val name: String, val bindings: List<Binding> = emptyList()) {
    fun nextId(): Int = (bindings.maxOfOrNull { it.id } ?: 0) + 1
}

