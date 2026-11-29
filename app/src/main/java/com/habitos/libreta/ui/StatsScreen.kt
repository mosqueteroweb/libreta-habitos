package com.habitos.libreta.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.HabitStats
import com.habitos.libreta.data.dayCompletion
import com.habitos.libreta.data.dayLetter
import com.habitos.libreta.data.habitStats
import com.habitos.libreta.data.perfectDays
import com.habitos.libreta.data.weekDays
import com.habitos.libreta.data.weekStartOf
import com.habitos.libreta.data.weekTitle
import java.time.LocalDate

private const val HISTORY_WEEKS = 12
private val SHORT_MONTHS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

@Composable
fun StatsScreen(data: AppData, today: LocalDate, onOpenWeek: (LocalDate) -> Unit, onBack: () -> Unit) {
    GridPaper(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ScreenHeader("Estadísticas", onBack)
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 8.dp)) {
                if (data.activeHabits.isEmpty()) {
                    Text("Aún no hay hábitos que contar.", style = MaterialTheme.typography.titleMedium, color = Ink.pencil)
                    return@Column
                }
                val perfectMonth = data.perfectDays(today.withDayOfMonth(1), today)
                Text(
                    when (perfectMonth) {
                        0 -> "Este mes aún no hay días perfectos"
                        1 -> "Este mes llevas 1 día perfecto"
                        else -> "Este mes llevas $perfectMonth días perfectos"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                Heading("Por hábito")
                data.activeHabits.forEach { habit -> HabitStatsRow(data.habitStats(habit, today)) }

                Heading("Últimas semanas")
                Text(
                    "Amarillo: día perfecto. Más verde, más hábitos cumplidos. Toca una semana para abrirla.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                WeekHistory(data, today, onOpenWeek)

                if (data.notes.isNotEmpty()) {
                    Heading("Notas")
                    Text("Toca una para abrir su semana.", style = MaterialTheme.typography.bodyMedium, color = Ink.pencil)
                    data.notes.toSortedMap(compareByDescending { it }).forEach { (week, note) ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onOpenWeek(week) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(weekTitle(week), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(note, style = MaterialTheme.typography.titleMedium, color = Ink.black)
                        }
                        HorizontalDivider(color = Ink.blue.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun HabitStatsRow(s: HabitStats) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(s.habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Racha: ${days(s.currentStreak)} · Mejor: ${days(s.bestStreak)}",
            style = MaterialTheme.typography.titleMedium,
            color = Ink.black,
        )
        PercentLine("Este mes", s.monthPercent)
        PercentLine("Desde el principio", s.totalPercent)
        HorizontalDivider(Modifier.padding(top = 6.dp), color = Ink.blue.copy(alpha = 0.3f))
    }
}

@Composable
private fun PercentLine(label: String, percent: Int?) {
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$label: ${percent?.let { "$it %" } ?: "—"}",
            style = MaterialTheme.typography.titleMedium,
            color = Ink.black,
            modifier = Modifier.weight(1f),
        )
        if (percent != null) {
            Canvas(Modifier.width(110.dp).height(14.dp)) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(Ink.green, size = Size(size.width * percent / 100f, size.height), cornerRadius = r)
                drawRoundRect(Ink.blue, cornerRadius = r, style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}

@Composable
private fun WeekHistory(data: AppData, today: LocalDate, onOpenWeek: (LocalDate) -> Unit) {
    val current = weekStartOf(today)
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("", modifier = Modifier.width(96.dp))
            weekDays(current).forEach { day ->
                Text(
                    dayLetter(day),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(32.dp),
                )
            }
        }
        val firstWeek = data.habits.minOfOrNull { weekStartOf(it.created) } ?: current
        for (i in 0 until HISTORY_WEEKS) {
            val week = current.minusWeeks(i.toLong())
            if (week < firstWeek) break
            val perfect = weekDays(week).count { data.isPerfectDay(it) }
            Row(
                Modifier
                    .clickable(role = Role.Button) { onOpenWeek(week) }
                    .semantics { contentDescription = "Semana del ${week.dayOfMonth} de ${SHORT_MONTHS[week.monthValue - 1]}: ${if (perfect == 1) "1 día perfecto" else "$perfect días perfectos"}" }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${week.dayOfMonth} ${SHORT_MONTHS[week.monthValue - 1]}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.width(96.dp),
                )
                weekDays(week).forEach { day ->
                    val completion = data.dayCompletion(day, today)
                    val isPerfect = data.isPerfectDay(day)
                    Canvas(Modifier.size(32.dp).padding(3.dp)) {
                        val r = CornerRadius(4.dp.toPx())
                        when {
                            isPerfect -> drawRoundRect(Ink.highlighter, cornerRadius = r)
                            completion != null && completion > 0f ->
                                drawRoundRect(Ink.green.copy(alpha = 0.15f + 0.6f * completion), cornerRadius = r)
                        }
                        if (completion != null) {
                            drawRoundRect(Ink.blue.copy(alpha = 0.5f), Offset.Zero, size, r, style = Stroke(1.dp.toPx()))
                        }
                    }
                }
            }
        }
    }
}

private fun days(n: Int) = if (n == 1) "1 día" else "$n días"
