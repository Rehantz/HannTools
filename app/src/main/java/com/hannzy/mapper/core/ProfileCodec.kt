package com.hannzy.mapper.core

/** Plain text format: "P|name" starts a profile, "B|..." adds a binding to it. */
object ProfileCodec {
    fun encode(profiles: List<Profile>): String = buildString {
        for (p in profiles) {
            appendLine("P|" + clean(p.name))
            for (b in p.bindings) {
                appendLine(
                    listOf(
                        "B", b.id, b.kind.name, b.keys.joinToString(","),
                        b.pos.x, b.pos.y, b.end.x, b.end.y, b.radius,
                    ).joinToString("|")
                )
            }
        }
    }

    /** Skips damaged lines instead of failing the whole load. */
    fun decode(text: String): List<Profile> {
        val out = mutableListOf<Profile>()
        for (line in text.lines()) {
            val f = line.split("|")
            if (f[0] == "P" && f.size == 2) {
                out += Profile(f[1])
            } else if (f[0] == "B" && f.size == 9 && out.isNotEmpty()) {
                val binding = runCatching {
                    Binding(
                        id = f[1].toInt(),
                        kind = Kind.valueOf(f[2]),
                        keys = f[3].split(",").map { it.toInt() },
                        pos = Point(f[4].toFloat(), f[5].toFloat()),
                        end = Point(f[6].toFloat(), f[7].toFloat()),
                        radius = f[8].toFloat(),
                    )
                }.getOrNull() ?: continue
                if (binding.kind == Kind.JOYSTICK && binding.keys.size != 4) continue
                val last = out.last()
                out[out.lastIndex] = last.copy(bindings = last.bindings + binding)
            }
        }
        return out
    }

    fun clean(name: String): String = name.replace("|", " ").replace("\n", " ").trim()
}

