package com.habitos.libreta.data

import java.time.LocalDate

data class HabitStats(
    val habit: Habit,
    /** Días seguidos con ✓ hasta hoy (si hoy aún no está marcado, no rompe la racha). */
    val currentStreak: Int,
    val bestStreak: Int,
    /** Porcentaje de ✓ este mes, o null si aún no hay días que contar. */
    val monthPercent: Int?,
    /** Porcentaje de ✓ desde que se creó, o null si aún no hay días que contar. */
    val totalPercent: Int?,
)

/** Cuánto se cumplió un día: 0..1, o null si ese día no había hábitos o era futuro. */
fun AppData.dayCompletion(day: LocalDate, today: LocalDate): Float? {
    if (day > today) return null
    val habits = habitsCountingOn(day)
    if (habits.isEmpty()) return null
    val dayMarks = marks[day].orEmpty()
    return habits.count { dayMarks[it.id] == Mark.DONE }.toFloat() / habits.size
}

fun AppData.habitStats(habit: Habit, today: LocalDate): HabitStats {
    val start = habit.created
    // Hoy solo cuenta si ya está marcado: así no baja el porcentaje por la mañana.
    val lastCounted = if (markOf(habit.id, today) == null) today.minusDays(1) else today

    var current = 0
    var day = if (markOf(habit.id, today) == null) today.minusDays(1) else today
    while (day >= start && markOf(habit.id, day) == Mark.DONE) {
        current++
        day = day.minusDays(1)
    }

    var best = 0
    var run = 0
    day = start
    while (day <= today) {
        if (markOf(habit.id, day) == Mark.DONE) {
            run++
            if (run > best) best = run
        } else {
            run = 0
        }
        day = day.plusDays(1)
    }

    fun percent(from: LocalDate): Int? {
        if (from > lastCounted) return null
        var days = 0
        var done = 0
        var d = from
        while (d <= lastCounted) {
            val mark = markOf(habit.id, d)
            // Los días que estuvo archivado no cuentan.
            if (mark != null || habit.isRunningOn(d)) days++
            if (mark == Mark.DONE) done++
            d = d.plusDays(1)
        }
        if (days == 0) return null
        return Math.round(done * 100f / days)
    }

    val monthStart = maxOf(today.withDayOfMonth(1), start)
    return HabitStats(habit, current, best, percent(monthStart), percent(start))
}

/** Días perfectos entre dos fechas, ambas incluidas. */
fun AppData.perfectDays(from: LocalDate, to: LocalDate): Int {
    var count = 0
    var d = from
    while (d <= to) {
        if (isPerfectDay(d)) count++
        d = d.plusDays(1)
    }
    return count
}
