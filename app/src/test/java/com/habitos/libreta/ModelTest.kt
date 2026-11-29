package com.habitos.libreta

import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.Mark
import com.habitos.libreta.data.next
import com.habitos.libreta.data.weekStartOf
import com.habitos.libreta.data.weekTitle
import com.habitos.libreta.reminder.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ModelTest {
    private val monday = LocalDate.of(2026, 11, 23)

    @Test fun weekStartsOnMonday() {
        assertEquals(monday, weekStartOf(LocalDate.of(2026, 11, 29))) // domingo
        assertEquals(monday, weekStartOf(monday))
        assertEquals(LocalDate.of(2026, 11, 30), weekStartOf(LocalDate.of(2026, 12, 2)))
    }

    @Test fun titles() {
        assertEquals("Semana del 23 al 29 de noviembre", weekTitle(monday))
        assertEquals("Del 30 de noviembre al 6 de diciembre", weekTitle(LocalDate.of(2026, 11, 30)))
        assertEquals("Del 28 de diciembre 2026 al 3 de enero 2027", weekTitle(LocalDate.of(2026, 12, 28)))
    }

    @Test fun tapCycle() {
        assertEquals(Mark.DONE, null.next())
        assertEquals(Mark.FAILED, Mark.DONE.next())
        assertNull(Mark.FAILED.next())
    }

    @Test fun perfectDayNeedsEveryHabitDone() {
        val a = Habit("a", "Leer", monday)
        val b = Habit("b", "Deporte", monday)
        var d = AppData(habits = listOf(a, b))
        val tue = monday.plusDays(1)
        assertFalse(d.isPerfectDay(tue))
        d = d.withMark("a", tue, Mark.DONE)
        assertFalse(d.isPerfectDay(tue))
        assertTrue(d.hasPending(tue))
        d = d.withMark("b", tue, Mark.DONE)
        assertTrue(d.isPerfectDay(tue))
        assertFalse(d.hasPending(tue))
        d = d.withMark("b", tue, Mark.FAILED)
        assertFalse(d.isPerfectDay(tue))
        d = d.withMark("b", tue, null).withMark("a", tue, null)
        assertTrue(d.marks.isEmpty())
    }

    @Test fun habitVisibility() {
        val h = Habit("a", "Leer", created = LocalDate.of(2026, 11, 26), archived = LocalDate.of(2026, 12, 9))
        assertFalse(h.isVisibleIn(LocalDate.of(2026, 11, 16)))
        assertTrue(h.isVisibleIn(monday)) // se creó a mitad de esa semana
        assertTrue(h.isVisibleIn(LocalDate.of(2026, 11, 30)))
        assertFalse(h.isVisibleIn(LocalDate.of(2026, 12, 7))) // semana en que se archivó
    }

    @Test fun deletingHabitDropsItsMarks() {
        val d = AppData(habits = listOf(Habit("a", "Leer", monday), Habit("b", "Deporte", monday)))
            .withMark("a", monday, Mark.DONE).withMark("b", monday, Mark.DONE)
            .withoutHabit("a")
        assertEquals(mapOf("b" to Mark.DONE), d.marks[monday])
        assertTrue(d.isPerfectDay(monday))
    }

    @Test fun reminderTime() {
        val t = LocalTime.of(21, 30)
        assertEquals(LocalDateTime.of(2026, 11, 29, 21, 30), Reminder.nextTrigger(LocalDateTime.of(2026, 11, 29, 20, 0), t))
        assertEquals(LocalDateTime.of(2026, 11, 30, 21, 30), Reminder.nextTrigger(LocalDateTime.of(2026, 11, 29, 21, 30), t))
    }
}
