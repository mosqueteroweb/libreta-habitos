package com.habitos.libreta.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Estado de una casilla. Una casilla vacía no se guarda. */
enum class Mark(val code: String) {
    DONE("D"),
    FAILED("F");

    companion object {
        fun fromCode(code: String): Mark? = entries.firstOrNull { it.code == code }
    }
}

/** Orden al tocar una casilla: vacía → ✓ → ✗ → vacía. */
fun Mark?.next(): Mark? = when (this) {
    null -> Mark.DONE
    Mark.DONE -> Mark.FAILED
    Mark.FAILED -> null
}

data class Habit(
    val id: String,
    val name: String,
    /** Día en que se creó: aparece desde la semana que contiene ese día. */
    val created: LocalDate,
    /** Día en que se archivó: desaparece desde la semana que contiene ese día. */
    val archived: LocalDate? = null,
) {
    fun isVisibleIn(weekStart: LocalDate): Boolean {
        if (weekStartOf(created) > weekStart) return false
        val archivedOn = archived ?: return true
        return weekStart < weekStartOf(archivedOn)
    }
}

data class AppData(
    /** Orden de la lista = orden en la libreta. */
    val habits: List<Habit> = emptyList(),
    /** día → (id de hábito → marca) */
    val marks: Map<LocalDate, Map<String, Mark>> = emptyMap(),
    /** lunes de la semana → nota */
    val notes: Map<LocalDate, String> = emptyMap(),
) {
    val activeHabits: List<Habit> get() = habits.filter { it.archived == null }
    val archivedHabits: List<Habit> get() = habits.filter { it.archived != null }

    fun habitsFor(weekStart: LocalDate): List<Habit> = habits.filter { it.isVisibleIn(weekStart) }

    fun markOf(habitId: String, day: LocalDate): Mark? = marks[day]?.get(habitId)

    /** Día perfecto: todos los hábitos de esa semana están en ✓. */
    fun isPerfectDay(day: LocalDate): Boolean {
        val habits = habitsFor(weekStartOf(day))
        if (habits.isEmpty()) return false
        val dayMarks = marks[day] ?: return false
        return habits.all { dayMarks[it.id] == Mark.DONE }
    }

    /** ¿Queda algún hábito de ese día sin marcar? */
    fun hasPending(day: LocalDate): Boolean {
        val dayMarks = marks[day].orEmpty()
        return habitsFor(weekStartOf(day)).any { dayMarks[it.id] == null }
    }

    fun withMark(habitId: String, day: LocalDate, mark: Mark?): AppData {
        val dayMarks = marks[day].orEmpty().toMutableMap()
        if (mark == null) dayMarks.remove(habitId) else dayMarks[habitId] = mark
        val newMarks = marks.toMutableMap()
        if (dayMarks.isEmpty()) newMarks.remove(day) else newMarks[day] = dayMarks
        return copy(marks = newMarks)
    }

    fun withNote(weekStart: LocalDate, text: String): AppData {
        val newNotes = notes.toMutableMap()
        if (text.isBlank()) newNotes.remove(weekStart) else newNotes[weekStart] = text
        return copy(notes = newNotes)
    }

    fun withoutHabit(habitId: String): AppData = copy(
        habits = habits.filterNot { it.id == habitId },
        marks = marks.mapValues { (_, m) -> m - habitId }.filterValues { it.isNotEmpty() },
    )

    /** Cuenta los ✓ de un hábito en una semana. */
    fun doneCount(habitId: String, weekStart: LocalDate): Int =
        weekDays(weekStart).count { markOf(habitId, it) == Mark.DONE }
}

fun weekStartOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun weekDays(weekStart: LocalDate): List<LocalDate> = (0L..6L).map { weekStart.plusDays(it) }

private val MONTHS = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)

/** «Semana del 23 al 29 de noviembre», «del 30 de noviembre al 6 de diciembre». */
fun weekTitle(weekStart: LocalDate): String {
    val end = weekStart.plusDays(6)
    val endMonth = MONTHS[end.monthValue - 1]
    return when {
        weekStart.year != end.year ->
            "Del ${weekStart.dayOfMonth} de ${MONTHS[weekStart.monthValue - 1]} ${weekStart.year} " +
                "al ${end.dayOfMonth} de $endMonth ${end.year}"
        weekStart.month != end.month ->
            "Del ${weekStart.dayOfMonth} de ${MONTHS[weekStart.monthValue - 1]} al ${end.dayOfMonth} de $endMonth"
        else -> "Semana del ${weekStart.dayOfMonth} al ${end.dayOfMonth} de $endMonth"
    }
}

/** L M X J V S D */
fun dayLetter(day: LocalDate): String = "LMXJVSD"[day.dayOfWeek.value - 1].toString()
