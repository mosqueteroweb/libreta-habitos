package com.habitos.libreta

import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.Mark
import com.habitos.libreta.data.dayCompletion
import com.habitos.libreta.data.habitStats
import com.habitos.libreta.data.perfectDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private val start = LocalDate.of(2026, 11, 23)
    private val today = LocalDate.of(2026, 11, 29)
    private val habit = Habit("a", "Leer", start)

    /** "1" = ✓, "2" = ✗, "0" = vacío, a partir del 23 de noviembre. */
    private fun data(pattern: String): AppData {
        var d = AppData(habits = listOf(habit))
        pattern.forEachIndexed { i, c ->
            val mark = when (c) { '1' -> Mark.DONE; '2' -> Mark.FAILED; else -> null }
            d = d.withMark("a", start.plusDays(i.toLong()), mark)
        }
        return d
    }

    @Test fun streaksAndPercent() {
        val s = data("1112111").habitStats(habit, today)
        assertEquals(3, s.currentStreak)
        assertEquals(3, s.bestStreak)
        assertEquals(86, s.totalPercent) // 6 de 7
    }

    @Test fun unmarkedTodayDoesNotBreakStreakNorLowerPercent() {
        val s = data("1111110").habitStats(habit, today)
        assertEquals(6, s.currentStreak)
        assertEquals(100, s.totalPercent)
    }

    @Test fun failedTodayBreaksStreak() {
        val s = data("1111112").habitStats(habit, today)
        assertEquals(0, s.currentStreak)
        assertEquals(6, s.bestStreak)
    }

    @Test fun nothingToCountOnFirstDay() {
        val fresh = Habit("a", "Leer", today)
        val s = AppData(habits = listOf(fresh)).habitStats(fresh, today)
        assertNull(s.totalPercent)
        assertEquals(0, s.currentStreak)
    }

    @Test fun monthStartsOnFirst() {
        // El 1 de diciembre solo cuenta diciembre para el mes.
        val d = data("1111111").withMark("a", LocalDate.of(2026, 12, 1), Mark.FAILED)
        val s = d.habitStats(habit, LocalDate.of(2026, 12, 1))
        assertEquals(0, s.monthPercent)
        assertEquals(78, s.totalPercent) // 7 de 9
    }

    @Test fun completionAndPerfectDays() {
        val d = data("1210000")
        assertEquals(1f, d.dayCompletion(start, today))
        assertEquals(0f, d.dayCompletion(start.plusDays(1), today))
        assertNull(d.dayCompletion(today.plusDays(1), today))
        assertEquals(2, d.perfectDays(start, today))
    }
}
