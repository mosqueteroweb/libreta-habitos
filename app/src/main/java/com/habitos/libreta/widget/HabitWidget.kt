package com.habitos.libreta.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.habitos.libreta.MainActivity
import com.habitos.libreta.R
import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.Mark
import com.habitos.libreta.data.Store
import com.habitos.libreta.data.dayLetter
import com.habitos.libreta.data.weekDays
import com.habitos.libreta.data.weekStartOf
import com.habitos.libreta.ui.AppearanceStore
import com.habitos.libreta.ui.Ink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/** El amarillo de la app es translúcido; en el widget se mezclaría con el fondo de pantalla. */
private val WidgetYellow = androidx.compose.ui.graphics.Color(0xFFF0EB55)

private val DAY_PAPER = androidx.compose.ui.graphics.Color(0xFFFBF8EF)
private val NIGHT_PAPER = androidx.compose.ui.graphics.Color(0xFFE4DCC6)

private val SPANISH = Locale.forLanguageTag("es-ES")
private val MONTHS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** El día que muestra el widget. Lo renueva la alarma de medianoche. */
object WidgetClock {
    val today = MutableStateFlow(LocalDate.now())
    fun refresh() { today.value = LocalDate.now() }
}

/**
 * Widget adaptable:
 * - pequeño: el día y cuántos hábitos van hechos (amarillo si es un día perfecto);
 * - mediano: la lista de hábitos de hoy, que se marcan tocándolos;
 * - grande: la semana entera como en la libreta.
 */
class HabitWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        WidgetClock.refresh()
        val store = Store.get(context)
        val appearance = AppearanceStore.get(context)
        provideContent {
            val data by store.data.collectAsState()
            val look by appearance.collectAsState()
            val today by WidgetClock.today.collectAsState()
            val style = WidgetStyle(look.textSize.scale, if (look.bold) FontWeight.Bold else FontWeight.Normal)
            Content(data, today, style, look.nightPaper)
        }
    }

    companion object {
        suspend fun refresh(context: Context) {
            if (GlanceAppWidgetManager(context).getGlanceIds(HabitWidget::class.java).isNotEmpty()) {
                HabitWidget().updateAll(context)
            }
        }
    }
}

private data class WidgetStyle(val scale: Float, val weight: FontWeight) {
    fun text(size: Float, color: androidx.compose.ui.graphics.Color = Ink.blue, bold: Boolean = false) = TextStyle(
        color = ColorProvider(color),
        fontSize = (size * scale).sp,
        fontWeight = if (bold) FontWeight.Bold else weight,
    )
}

@Composable
private fun Content(data: AppData, today: LocalDate, style: WidgetStyle, nightPaper: Boolean) {
    val size = LocalSize.current
    val habits = data.habitsFor(weekStartOf(today))
    Box(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .background(
                when {
                    habits.isNotEmpty() && data.isPerfectDay(today) -> ColorProvider(WidgetYellow)
                    // El widget sigue al modo oscuro del sistema por su cuenta, aunque la app esté cerrada.
                    nightPaper -> ColorProvider(day = DAY_PAPER, night = NIGHT_PAPER)
                    else -> ColorProvider(DAY_PAPER)
                },
            ),
    ) {
        when {
            habits.isEmpty() -> Empty(style)
            size.width < 150.dp || size.height < 96.dp -> Compact(data, habits, today, style)
            size.width >= 280.dp && size.height >= 180.dp -> Week(data, habits, today, style, size)
            else -> TodayList(data, habits, today, style)
        }
    }
}

private val openApp get() = actionStartActivity<MainActivity>()

@Composable
private fun Empty(style: WidgetStyle) {
    Column(
        GlanceModifier.fillMaxSize().padding(10.dp).clickable(openApp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Hábitos", style = style.text(16f, bold = true))
        Text("Toca para apuntar el primero", style = style.text(13f, Ink.pencil).copy(textAlign = TextAlign.Center))
    }
}

@Composable
private fun Compact(data: AppData, habits: List<Habit>, today: LocalDate, style: WidgetStyle) {
    val done = habits.count { data.markOf(it.id, today) == Mark.DONE }
    // En un widget pequeño pero alto o ancho, los números crecen con él.
    val size = LocalSize.current
    val grow = (minOf(size.width.value, size.height.value) / 70f).coerceIn(1f, 1.8f)
    val big = style.copy(scale = style.scale * grow)
    Column(
        GlanceModifier
            .fillMaxSize()
            .padding(6.dp)
            .clickable(openApp)
            .semantics { contentDescription = "Hoy, $done de ${habits.size} hábitos hechos" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${dayLetter(today)} ${today.dayOfMonth}", style = big.text(13f, Ink.red, bold = true))
        Text("$done/${habits.size}", style = big.text(24f, Ink.blue, bold = true))
    }
}

@Composable
private fun TodayList(data: AppData, habits: List<Habit>, today: LocalDate, style: WidgetStyle) {
    val done = habits.count { data.markOf(it.id, today) == Mark.DONE }
    val dayName = today.dayOfWeek.getDisplayName(DateTextStyle.FULL, SPANISH)
    Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            GlanceModifier.fillMaxWidth().clickable(openApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Hoy, $dayName ${today.dayOfMonth}", style = style.text(16f, bold = true), modifier = GlanceModifier.defaultWeight())
            Text("$done/${habits.size}", style = style.text(16f, Ink.pencil, bold = true))
        }
        LazyColumn(GlanceModifier.fillMaxSize()) {
            items(habits, itemId = { it.id.hashCode().toLong() }) { habit ->
                val mark = data.markOf(habit.id, today)
                Row(
                    GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable(cycle(habit, today))
                        .semantics { contentDescription = "${habit.name}: ${describe(mark)}. Toca para cambiar" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(habit.name, style = style.text(18f), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                    MarkImage(mark, (30 * style.scale).dp)
                }
            }
        }
    }
}

@Composable
private fun Week(data: AppData, habits: List<Habit>, today: LocalDate, style: WidgetStyle, size: DpSize) {
    val weekStart = weekStartOf(today)
    val days = weekDays(weekStart)
    val padding = 10.dp
    val inner = size.width - padding * 2
    val nameW = inner * 0.3f
    val cellW = (inner - nameW) / 7
    val headerH = (42 * style.scale).dp
    val titleH = (28 * style.scale).dp
    // Se deja un pequeño margen para que la lista no desborde y no salga la barra de desplazamiento.
    val rowH = ((size.height - padding * 2 - headerH - titleH - 6.dp) / habits.size.coerceAtLeast(1) - 1.dp).coerceIn(30.dp, 72.dp)
    val markSize = minOf(cellW, rowH) * 0.8f
    val end = weekStart.plusDays(6)

    Column(GlanceModifier.fillMaxSize().padding(padding)) {
        Text(
            "Semana del ${weekStart.dayOfMonth} ${MONTHS[weekStart.monthValue - 1]} al ${end.dayOfMonth} ${MONTHS[end.monthValue - 1]}",
            style = style.text(16f, bold = true),
            maxLines = 1,
            modifier = GlanceModifier.fillMaxWidth().height(titleH).clickable(openApp),
        )
        Row(GlanceModifier.fillMaxWidth().height(headerH), verticalAlignment = Alignment.CenterVertically) {
            Spacer(GlanceModifier.width(nameW))
            days.forEach { day ->
                Column(
                    GlanceModifier.width(cellW).height(headerH).background(columnColor(data, day)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = if (day == today) Ink.red else Ink.blue
                    Text(dayLetter(day), style = style.text(15f, color, bold = true))
                    Text(day.dayOfMonth.toString(), style = style.text(13f, color, bold = true))
                }
            }
        }
        LazyColumn(GlanceModifier.fillMaxSize()) {
            items(habits, itemId = { it.id.hashCode().toLong() }) { habit ->
              Column {
                // Línea de tinta entre filas, como en la libreta
                Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(Ink.blue))
                Row(GlanceModifier.fillMaxWidth().height(rowH), verticalAlignment = Alignment.CenterVertically) {
                    Text(habit.name, style = style.text(15f), maxLines = 2, modifier = GlanceModifier.width(nameW))
                    days.forEach { day ->
                        val mark = data.markOf(habit.id, day)
                        val cell = GlanceModifier
                            .width(cellW)
                            .height(rowH)
                            .background(columnColor(data, day))
                            .semantics { contentDescription = "${habit.name}, ${dayLetter(day)} ${day.dayOfMonth}: ${describe(mark)}" }
                        Box(
                            if (day <= today) cell.clickable(cycle(habit, day)) else cell,
                            contentAlignment = Alignment.Center,
                        ) {
                            if (mark != null || day <= today) MarkImage(mark, markSize, faded = mark == null)
                        }
                    }
                }
              }
            }
        }
    }
}

private fun columnColor(data: AppData, day: LocalDate) =
    if (data.isPerfectDay(day)) WidgetYellow else androidx.compose.ui.graphics.Color.Transparent

@Composable
private fun MarkImage(mark: Mark?, size: Dp, faded: Boolean = false) {
    Image(
        provider = ImageProvider(
            when (mark) {
                Mark.DONE -> R.drawable.mark_done
                Mark.FAILED -> R.drawable.mark_failed
                null -> R.drawable.mark_empty
            },
        ),
        contentDescription = null,
        modifier = GlanceModifier.size(size),
        colorFilter = if (faded) ColorFilter.tint(ColorProvider(Ink.grid)) else null,
    )
}

private fun describe(mark: Mark?) = when (mark) {
    Mark.DONE -> "hecho"
    Mark.FAILED -> "no hecho"
    null -> "sin marcar"
}

private val HabitKey = ActionParameters.Key<String>("habito")
private val DayKey = ActionParameters.Key<Long>("dia")

private fun cycle(habit: Habit, day: LocalDate) =
    actionRunCallback<CycleMarkAction>(actionParametersOf(HabitKey to habit.id, DayKey to day.toEpochDay()))

/** Toque en una casilla del widget: vacía → ✓ → ✗ → vacía. */
class CycleMarkAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HabitKey] ?: return
        val day = LocalDate.ofEpochDay(parameters[DayKey] ?: return)
        if (day > LocalDate.now()) return
        val store = Store.get(context)
        store.cycleMark(habitId, day)
        store.writeNow()
        HabitWidget().update(context, glanceId)
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightReceiver.schedule(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MidnightReceiver.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        MidnightReceiver.cancel(context)
    }
}

/** Cambia el widget de día a medianoche. */
class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        WidgetClock.refresh()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                HabitWidget.refresh(context)
                schedule(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun schedule(context: Context) {
            val next = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(1)
            val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            context.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC, millis, intent(context))
        }

        fun cancel(context: Context) {
            context.getSystemService(AlarmManager::class.java).cancel(intent(context))
        }

        private fun intent(context: Context) = PendingIntent.getBroadcast(
            context, 1, Intent(context, MidnightReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
