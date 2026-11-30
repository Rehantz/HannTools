package com.hannzy.mapper.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Shared by the activity and the service, which run in the same process. */
object Store {
    private var prefs: SharedPreferences? = null

    var profiles by mutableStateOf(listOf(Profile("Default")))
        private set
    var activeIndex by mutableStateOf(0)
        private set
    var sensitivity by mutableStateOf(1.5f)
        private set

    val active: Profile get() = profiles.getOrElse(activeIndex) { profiles.first() }

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("mapper", Context.MODE_PRIVATE)
        prefs = p
        val loaded = ProfileCodec.decode(p.getString("profiles", "").orEmpty())
        if (loaded.isNotEmpty()) profiles = loaded
        activeIndex = p.getInt("active", 0).coerceIn(0, profiles.lastIndex)
        sensitivity = p.getFloat("sensitivity", 1.5f)
    }

    fun select(index: Int) {
        activeIndex = index.coerceIn(0, profiles.lastIndex)
        save()
    }

    fun addProfile(name: String) {
        val clean = ProfileCodec.clean(name).ifEmpty { "Profile ${profiles.size + 1}" }
        profiles = profiles + Profile(clean)
        select(profiles.lastIndex)
    }

    fun deleteActive() {
        if (profiles.size <= 1) return
        profiles = profiles.filterIndexed { i, _ -> i != activeIndex }
        select(0)
    }

    fun updateActive(bindings: List<Binding>) {
        profiles = profiles.mapIndexed { i, p ->
            if (i == activeIndex) p.copy(bindings = bindings) else p
        }
        save()
    }

    fun updateSensitivity(value: Float) {
        sensitivity = value
        save()
    }

    private fun save() {
        prefs?.edit()
            ?.putString("profiles", ProfileCodec.encode(profiles))
            ?.putInt("active", activeIndex)
            ?.putFloat("sensitivity", sensitivity)
            ?.apply()
    }
}

