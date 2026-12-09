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
import com.habitos.libreta.data.habitStats
import com.habitos.libreta.data.perfectDays
import com.habitos.libreta.data.weekDays
import com.habitos.libreta.data.weekStartOf
import java.time.LocalDate

private const val HISTORY_WEEKS = 12

@Composable
fun StatsScreen(data: AppData, today: LocalDate, onOpenWeek: (LocalDate) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    GridPaper(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ScreenHeader(s.stats, onBack)
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 8.dp)) {
                if (data.activeHabits.isEmpty()) {
                    Text(s.nothingToCount, style = MaterialTheme.typography.titleMedium, color = Ink.pencil)
                    return@Column
                }
                val perfectMonth = data.perfectDays(today.withDayOfMonth(1), today)
                Text(
                    s.perfectThisMonth(perfectMonth),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                Heading(s.byHabit)
                data.activeHabits.forEach { habit -> HabitStatsRow(data.habitStats(habit, today)) }

                Heading(s.recentWeeks)
                Text(
                    s.recentWeeksHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                WeekHistory(data, today, onOpenWeek)

                if (data.notes.isNotEmpty()) {
                    Heading(s.notes)
                    Text(s.notesHelp, style = MaterialTheme.typography.bodyMedium, color = Ink.pencil)
                    data.notes.toSortedMap(compareByDescending { it }).forEach { (week, note) ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onOpenWeek(week) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(s.weekTitle(week), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
private fun HabitStatsRow(stats: HabitStats) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(stats.habit.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            s.streaks(stats.currentStreak, stats.bestStreak),
            style = MaterialTheme.typography.titleMedium,
            color = Ink.black,
        )
        PercentLine(s.thisMonth, stats.monthPercent)
        PercentLine(s.sinceStart, stats.totalPercent)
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
    val s = LocalStrings.current
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("", modifier = Modifier.width(96.dp))
            weekDays(current).forEach { day ->
                Text(
                    s.dayLetter(day),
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
                    .semantics { contentDescription = s.historyWeek(week, perfect) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    s.shortDate(week),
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
