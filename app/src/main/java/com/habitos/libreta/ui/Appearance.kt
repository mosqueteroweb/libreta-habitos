package com.habitos.libreta.ui

import android.content.Context
import com.habitos.libreta.i18n.Language
import com.habitos.libreta.i18n.Strings
import com.habitos.libreta.widget.HabitWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Tamaño de la letra respecto al del sistema. */
enum class TextSize(val scale: Float) {
    NORMAL(1f),
    LARGE(1.15f),
    XLARGE(1.3f);

    fun label(s: Strings) = when (this) {
        NORMAL -> s.sizeNormal
        LARGE -> s.sizeLarge
        XLARGE -> s.sizeXLarge
    }
}

/**
 * Tipo de letra. [sizeFactor] iguala el tamaño visual: la manuscrita es pequeña para su tamaño
 * nominal y las de imprenta, a ese mismo tamaño, se verían enormes.
 */
enum class FontChoice(val sizeFactor: Float) {
    HANDWRITTEN(1f),
    LEGIBLE(0.78f),
    SYSTEM(0.78f);

    fun label(s: Strings) = when (this) {
        HANDWRITTEN -> s.fontHandwritten
        LEGIBLE -> s.fontLegible
        SYSTEM -> s.fontSystem
    }
}

data class Appearance(
    val textSize: TextSize = TextSize.NORMAL,
    val bold: Boolean = true,
    val font: FontChoice = FontChoice.HANDWRITTEN,
    /** Papel más apagado cuando el móvil está en modo oscuro. */
    val nightPaper: Boolean = true,
    val language: Language = Language.ES,
) {
    val strings: Strings get() = Strings.of(language)
}

/** Ajustes de lectura (tamaño, negrita, papel) e idioma, guardados en el móvil. */
object AppearanceStore {
    private const val PREFS = "ajustes"
    private val state = MutableStateFlow(Appearance())
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Sincronizado: la app y el widget pueden pedirlo a la vez desde hilos distintos. */
    @Synchronized
    fun get(context: Context): StateFlow<Appearance> {
        if (!loaded) {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            state.value = Appearance(
                textSize = TextSize.entries.firstOrNull { it.name == p.getString("letra", null) } ?: TextSize.NORMAL,
                bold = p.getBoolean("negrita", true),
                nightPaper = p.getBoolean("papel_nocturno", true),
                font = FontChoice.entries.firstOrNull { it.name == p.getString("tipo", null) } ?: FontChoice.HANDWRITTEN,
                language = Language.entries.firstOrNull { it.name == p.getString("idioma", null) } ?: Language.fromSystem(),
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
            .putString("idioma", appearance.language.name)
            .apply()
        // El widget también usa el idioma, la letra y el papel; si lleva un rato quieto, no se entera solo.
        val app = context.applicationContext
        scope.launch { runCatching { HabitWidget.refresh(app) } }
    }
}
