package com.habitos.libreta.ui

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tamaño de la letra respecto al del sistema. */
enum class TextSize(val label: String, val scale: Float) {
    NORMAL("Normal", 1f),
    LARGE("Grande", 1.15f),
    XLARGE("Muy grande", 1.3f),
}

data class Appearance(val textSize: TextSize = TextSize.NORMAL, val bold: Boolean = true)

/** Ajustes de lectura (tamaño y negrita), guardados en el móvil. */
object AppearanceStore {
    private const val PREFS = "ajustes"
    private val state = MutableStateFlow(Appearance())
    private var loaded = false

    fun get(context: Context): StateFlow<Appearance> {
        if (!loaded) {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            state.value = Appearance(
                textSize = TextSize.entries.firstOrNull { it.name == p.getString("letra", null) } ?: TextSize.NORMAL,
                bold = p.getBoolean("negrita", true),
            )
            loaded = true
        }
        return state.asStateFlow()
    }

    fun save(context: Context, appearance: Appearance) {
        state.value = appearance
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("letra", appearance.textSize.name)
            .putBoolean("negrita", appearance.bold)
            .apply()
    }
}
