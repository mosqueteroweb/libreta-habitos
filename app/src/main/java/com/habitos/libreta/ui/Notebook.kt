package com.habitos.libreta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitos.libreta.R
import com.habitos.libreta.i18n.Strings
import kotlin.random.Random

object Ink {
    /** Papel más apagado por la noche (si está activado y el móvil está en modo oscuro). */
    var night by mutableStateOf(false)
    val paper: Color get() = if (night) Color(0xFFE4DCC6) else Color(0xFFFBF8EF)
    val grid: Color get() = if (night) Color(0xFFB4C0CC) else Color(0xFFC9D8E8)
    private val sheet: Color get() = if (night) Color(0xFFDCD3BA) else Color(0xFFF6F1E2)
    val card: Color get() = sheet
    /** Un tono más oscuro que [card], para lo que va encima: la esfera del reloj, los interruptores apagados. */
    val inset: Color get() = if (night) Color(0xFFCBC09F) else Color(0xFFE9E0C8)
    val blue = Color(0xFF27408B)
    val red = Color(0xFFD2303A)
    val highlighter = Color(0xD9EEEA3C)
    /** Lo elegido en Ajustes se marca con el mismo amarillo, opaco. */
    val chosen = Color(0xFFF0EC57)
    val green = Color(0xFF1E8E3E)
    /** Balance de la semana: recuadro verde a bolígrafo y subrayado naranja de rotulador, claro para que se lea el azul. */
    val boxGreen = Color(0xFF2E9E4F)
    val markerOrange = Color(0xB3FF9A2E)
    val black = Color(0xFF1C1C1E)
    val pencil = Color(0xFF55595F)
    val ring = Color(0xFF2B2D33)
}

// Caveat es una fuente variable: cada grosor se pide por su eje de peso para que la negrita sea real.
@OptIn(ExperimentalTextApi::class)
private fun caveat(weight: FontWeight) =
    Font(R.font.caveat, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val Handwriting = FontFamily(
    caveat(FontWeight.Normal),
    caveat(FontWeight.Medium),
    caveat(FontWeight.SemiBold),
    caveat(FontWeight.Bold),
)

val Legible = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold),
)

fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.HANDWRITTEN -> Handwriting
    FontChoice.LEGIBLE -> Legible
    FontChoice.SYSTEM -> FontFamily.Default
}

/** Textos en el idioma elegido. */
val LocalStrings = staticCompositionLocalOf { Strings.of(com.habitos.libreta.i18n.Language.ES) }

/** Tipo de letra elegido en Ajustes. */
val LocalAppFont = staticCompositionLocalOf<FontFamily> { Handwriting }

/** Grosor del texto corriente: negrita si está activada en Ajustes. */
val LocalBodyWeight = staticCompositionLocalOf { FontWeight.Bold }

/**
 * Aumento de letra elegido en Ajustes. Se aplica multiplicando los tamaños en sp (no tocando la
 * densidad), porque Android 14 escala de forma no lineal y los textos grandes apenas crecerían.
 */
val LocalTextScale = staticCompositionLocalOf { 1f }

/** [size] sp multiplicado por el aumento de letra de Ajustes. */
@Composable
fun scaledSp(size: Float) = (size * LocalTextScale.current).sp

private fun colors(): ColorScheme = lightColorScheme(
    primary = Ink.blue,
    onPrimary = Ink.paper,
    secondary = Ink.red,
    // Opciones elegidas (Ajustes) y reloj de la hora del aviso: sin el lila que trae Material.
    primaryContainer = Ink.chosen,
    onPrimaryContainer = Ink.blue,
    secondaryContainer = Ink.chosen,
    onSecondaryContainer = Ink.blue,
    surfaceContainerHighest = Ink.inset,
    background = Ink.paper,
    surface = Ink.paper,
    onSurface = Ink.blue,
    onBackground = Ink.blue,
    surfaceContainerHigh = Ink.card,
    surfaceContainer = Ink.card,
    onSurfaceVariant = Ink.pencil,
    outline = Ink.grid,
)

private fun typography(family: FontFamily, body: FontWeight, scale: Float) = Typography().let { t ->
    fun TextStyle.hand(size: Int) =
        copy(fontFamily = family, fontSize = (size * scale).sp, lineHeight = (size * scale * 1.15).sp, fontWeight = body)
    t.copy(
        headlineSmall = t.headlineSmall.hand(30),
        titleLarge = t.titleLarge.hand(28),
        titleMedium = t.titleMedium.hand(24),
        bodyLarge = t.bodyLarge.hand(22),
        bodyMedium = t.bodyMedium.hand(20),
        labelLarge = t.labelLarge.hand(20),
    )
}

@Composable
fun NotebookTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val body = if (appearance.bold) FontWeight.Bold else FontWeight.Normal
    val scale = appearance.textSize.scale * appearance.font.sizeFactor
    val family = appearance.font.family()
    val night = appearance.nightPaper && isSystemInDarkTheme()
    Ink.night = night
    MaterialTheme(colorScheme = remember(night) { colors() }, typography = remember(family, body, scale) { typography(family, body, scale) }) {
        CompositionLocalProvider(
            LocalContentColor provides Ink.blue,
            LocalAppFont provides family,
            LocalBodyWeight provides body,
            LocalTextScale provides scale,
            LocalStrings provides appearance.strings,
            content = content,
        )
    }
}

/** Fondo de papel cuadriculado, como el de la libreta. */
@Composable
fun GridPaper(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .background(Ink.paper)
            .drawBehind {
                val step = 22.dp.toPx()
                val w = 1.dp.toPx()
                var x = step / 2
                while (x < size.width) {
                    drawLine(Ink.grid, Offset(x, 0f), Offset(x, size.height), w)
                    x += step
                }
                var y = step / 2
                while (y < size.height) {
                    drawLine(Ink.grid, Offset(0f, y), Offset(size.width, y), w)
                    y += step
                }
            },
    ) { content() }
}

/** Espiral de anillas en el borde superior. */
fun DrawScope.drawSpiral() {
    val gap = 26.dp.toPx()
    val r = 6.dp.toPx()
    val stroke = 2.5.dp.toPx()
    var x = gap / 2
    while (x < size.width) {
        drawCircle(Color(0xFFDCD6C4), r * 0.55f, Offset(x, r * 2.2f))
        drawArc(
            Ink.ring, startAngle = 180f, sweepAngle = 200f, useCenter = false,
            topLeft = Offset(x - r, 0f), size = Size(r * 2, r * 3),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        x += gap
    }
}

/** Línea de tinta con un leve temblor de pulso, siempre igual para la misma semilla. */
fun DrawScope.inkLine(from: Offset, to: Offset, seed: Int, color: Color = Ink.blue, width: Float = 1.6f) {
    val rnd = Random(seed)
    val path = Path().apply {
        moveTo(from.x + rnd.jitter(1.5f), from.y + rnd.jitter(1.5f))
        val mid = Offset((from.x + to.x) / 2 + rnd.jitter(2f), (from.y + to.y) / 2 + rnd.jitter(2f))
        quadraticTo(mid.x, mid.y, to.x + rnd.jitter(1.5f), to.y + rnd.jitter(1.5f))
    }
    drawPath(path, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round))
}

/** Franja de subrayador fosforito con los bordes algo irregulares. */
fun DrawScope.highlighter(left: Float, top: Float, right: Float, bottom: Float, seed: Int) {
    val rnd = Random(seed)
    val j = 4.dp.toPx()
    val path = Path().apply {
        moveTo(left + rnd.jitter(j), top + rnd.jitter(j))
        lineTo(right + rnd.jitter(j), top + rnd.jitter(j))
        lineTo(right + rnd.jitter(j), bottom + rnd.jitter(j))
        lineTo(left + rnd.jitter(j), bottom + rnd.jitter(j))
        close()
    }
    drawPath(path, Ink.highlighter)
}

/**
 * Trazo de rotulador discontinuo bajo una línea de texto, de [left] a [right] a la altura [y],
 * dibujado hasta [progress] (0..1). Grueso, con los extremos redondeados y un leve temblor de pulso.
 */
fun DrawScope.dashedUnderline(left: Float, right: Float, y: Float, thickness: Float, seed: Int, color: Color, progress: Float) {
    if (progress <= 0f || right <= left) return
    val rnd = Random(seed)
    val end = left + (right - left) * progress
    val path = Path().apply {
        moveTo(left, y + rnd.jitter(thickness * 0.15f))
        quadraticTo((left + end) / 2, y + rnd.jitter(thickness * 0.3f), end, y + rnd.jitter(thickness * 0.15f))
    }
    // Los extremos redondeados alargan cada trazo medio grosor por cada lado: el hueco tiene que ser mayor.
    val dashes = PathEffect.dashPathEffect(floatArrayOf(thickness * 1.3f, thickness * 2f))
    drawPath(path, color, style = Stroke(thickness, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashes))
}

/**
 * Recuadro a bolígrafo alrededor de un texto: esquinas redondeadas, lados casi rectos con un leve
 * temblor y el final pasando un poco del principio, como al cerrarlo a mano. Se dibuja hasta [progress].
 */
fun DrawScope.handBox(left: Float, top: Float, right: Float, bottom: Float, seed: Int, color: Color, progress: Float) {
    if (progress <= 0f || right <= left || bottom <= top) return
    val rnd = Random(seed)
    val r = minOf(8.dp.toPx(), (bottom - top) / 3)
    val j = 1.2.dp.toPx()
    fun w() = rnd.jitter(j)
    val path = Path().apply {
        moveTo(left + r, top)
        quadraticTo((left + right) / 2, top + w(), right - r, top + w())
        quadraticTo(right, top, right + w(), top + r)
        quadraticTo(right + w(), (top + bottom) / 2, right + w(), bottom - r)
        quadraticTo(right, bottom, right - r, bottom + w())
        quadraticTo((left + right) / 2, bottom + w(), left + r, bottom + w())
        quadraticTo(left, bottom, left + w(), bottom - r)
        quadraticTo(left + w(), (top + bottom) / 2, left + w(), top + r)
        // Cierra pasando un poco del principio, por la misma línea, sin piquito.
        quadraticTo(left, top, left + r * 1.4f, top + j * 0.3f)
    }
    val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (progress >= 1f) {
        drawPath(path, color, style = stroke)
        return
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val partial = Path()
    measure.getSegment(0f, measure.length * progress, partial, true)
    drawPath(partial, color, style = stroke)
}

/** ✓ a mano, trazado hasta [progress] (0..1). */
fun DrawScope.checkMark(seed: Int, progress: Float, color: Color = Ink.green) {
    val rnd = Random(seed)
    val s = size.minDimension
    val cx = size.width / 2
    val cy = size.height / 2
    val path = Path().apply {
        moveTo(cx - s * 0.30f + rnd.jitter(s * 0.04f), cy - s * 0.02f + rnd.jitter(s * 0.04f))
        quadraticTo(
            cx - s * 0.14f, cy + s * 0.12f,
            cx - s * 0.08f + rnd.jitter(s * 0.03f), cy + s * 0.28f + rnd.jitter(s * 0.03f),
        )
        quadraticTo(
            cx + s * 0.05f, cy - s * 0.12f,
            cx + s * 0.32f + rnd.jitter(s * 0.05f), cy - s * 0.36f + rnd.jitter(s * 0.05f),
        )
    }
    drawPartial(path, progress, color, s)
}

/** ✗ a mano, trazado hasta [progress] (0..1). */
fun DrawScope.crossMark(seed: Int, progress: Float, color: Color = Ink.red) {
    val rnd = Random(seed)
    val s = size.minDimension
    val cx = size.width / 2
    val cy = size.height / 2
    val a = s * 0.26f
    val first = Path().apply {
        moveTo(cx - a + rnd.jitter(s * 0.04f), cy - a + rnd.jitter(s * 0.04f))
        quadraticTo(cx + rnd.jitter(s * 0.05f), cy + rnd.jitter(s * 0.05f), cx + a + rnd.jitter(s * 0.04f), cy + a + rnd.jitter(s * 0.04f))
    }
    val second = Path().apply {
        moveTo(cx + a + rnd.jitter(s * 0.04f), cy - a + rnd.jitter(s * 0.04f))
        quadraticTo(cx + rnd.jitter(s * 0.05f), cy + rnd.jitter(s * 0.05f), cx - a + rnd.jitter(s * 0.04f), cy + a + rnd.jitter(s * 0.04f))
    }
    drawPartial(first, (progress * 2).coerceAtMost(1f), color, s)
    if (progress > 0.5f) drawPartial(second, (progress - 0.5f) * 2, color, s)
}

/** Círculo a mano alrededor del centro (para marcar el día de hoy). */
fun DrawScope.handCircle(seed: Int, color: Color = Ink.red) {
    val rnd = Random(seed)
    val rx = size.width * 0.46f
    val ry = size.height * 0.44f
    val c = Offset(size.width / 2, size.height / 2)
    val path = Path()
    val steps = 36
    for (i in 0..steps + 4) {
        val t = (i.toFloat() / steps) * 2 * Math.PI
        val wobble = 1f + rnd.jitter(0.05f)
        val p = Offset(c.x + (rx * wobble * kotlin.math.cos(t)).toFloat(), c.y + (ry * wobble * kotlin.math.sin(t)).toFloat())
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    drawPath(path, color, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawPartial(path: Path, progress: Float, color: Color, s: Float) {
    if (progress <= 0f) return
    val stroke = Stroke((s * 0.075f).coerceAtLeast(2.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (progress >= 1f) {
        drawPath(path, color, style = stroke)
        return
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val partial = Path()
    measure.getSegment(0f, measure.length * progress, partial, true)
    drawPath(partial, color, style = stroke)
}

private fun Random.jitter(amount: Float): Float = (nextFloat() * 2 - 1) * amount
