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

/**
 * Tipo de letra. [sizeFactor] iguala el tamaño visual: la manuscrita es pequeña para su tamaño
 * nominal y las de imprenta, a ese mismo tamaño, se verían enormes.
 */
enum class FontChoice(val label: String, val sizeFactor: Float) {
    HANDWRITTEN("Manuscrita", 1f),
    LEGIBLE("Muy legible", 0.78f),
    SYSTEM("Del móvil", 0.78f),
}

data class Appearance(
    val textSize: TextSize = TextSize.NORMAL,
    val bold: Boolean = true,
    val font: FontChoice = FontChoice.HANDWRITTEN,
    /** Papel más apagado cuando el móvil está en modo oscuro. */
    val nightPaper: Boolean = true,
)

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
                nightPaper = p.getBoolean("papel_nocturno", true),
                font = FontChoice.entries.firstOrNull { it.name == p.getString("tipo", null) } ?: FontChoice.HANDWRITTEN,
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
            .putString("tipo", appearance.font.name)
            .putBoolean("papel_nocturno", appearance.nightPaper)
            .apply()
    }
}
