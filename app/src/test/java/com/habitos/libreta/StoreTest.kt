package com.habitos.libreta

import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.DataNotice
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.Mark
import com.habitos.libreta.data.NewerCopyException
import com.habitos.libreta.data.Pause
import com.habitos.libreta.data.Store
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.LocalDate

class StoreTest {
    @get:Rule val folder = TemporaryFolder()
    private val monday = LocalDate.of(2026, 11, 23)
    private val dir: File get() = folder.root
    private val main get() = File(dir, "habitos.json")
    private val backup get() = File(dir, "habitos.respaldo.json")

    private fun open() = Store(dir) {}
    private fun sample(name: String = "Leer") = AppData(
        habits = listOf(Habit("a", name, monday, pauses = listOf(Pause(monday.plusDays(8), monday.plusDays(20))))),
        marks = mapOf(monday to mapOf("a" to Mark.DONE)),
        notes = mapOf(monday to "Bien"),
    )
    private fun json(d: AppData) = Store.toJson(d).toString()
    private fun copy(habit: String, version: Int = 1) =
        """{"formato":"habitos-libreta","version":$version,"habitos":[$habit]}"""

    @Test fun roundTripKeepsEverything() {
        assertEquals(sample(), Store.fromJson(JSONObject(json(sample()))))
    }

    @Test fun readsFilesFromOlderVersions() {
        main.writeText(copy("""{"id":"a","nombre":"Leer","creado":"2026-11-23"}"""))
        assertEquals(listOf(Habit("a", "Leer", monday)), open().data.value.habits)
    }

    @Test fun failedWriteWarnsAndRecovers() = runBlocking {
        val blocker = File(dir, "habitos.json.tmp/x").apply { mkdirs() }
        main.writeText(json(sample()))
        val store = open()
        store.setNote(monday, "Nueva")
        assertFalse(store.writeNow())
        assertTrue(store.saveFailed.value)
        assertEquals(sample(), Store.fromJson(JSONObject(main.readText()))) // lo de antes sigue intacto
        blocker.delete(); File(dir, "habitos.json.tmp").delete()
        assertTrue(store.writeNow())
        assertFalse(store.saveFailed.value)
        assertEquals("Nueva", open().data.value.notes[monday])
    }

    @Test fun damagedFileOpensTheBackup() = runBlocking {
        main.writeText(json(sample()))
        open().run { setNote(monday, "Más nueva"); writeNow() }
        assertTrue(backup.exists())
        main.writeText(main.readText().take(40))

        val store = open()
        assertEquals(sample(), store.data.value)
        assertEquals(DataNotice.Recovered(LocalDate.now()), store.notice.value)
        assertNotNull(store.damagedFile())
        store.writeNow()
        // El aviso espera a que se lea, aunque la app se cierre entre medias.
        val again = open()
        assertEquals(DataNotice.Recovered(LocalDate.now()), again.notice.value)
        again.dismissNotice()
        assertNull(open().notice.value)
    }

    @Test fun damagedFileWithoutBackupSaysSo() {
        main.writeText("{roto")
        val store = open()
        assertEquals(AppData(), store.data.value)
        assertEquals(DataNotice.Lost, store.notice.value)
        assertEquals("{roto", store.damagedFile()!!.readText())
    }

    @Test fun importCanBeUndone() = runBlocking {
        main.writeText(json(sample()))
        val store = open()
        assertFalse(store.canUndoImport())
        store.importJson(json(sample("Equivocada")))
        store.importJson(json(sample("Buena"))) // segunda copia sin tocar nada: se guarda lo primero
        assertEquals("Buena", store.data.value.habits.single().name)
        assertTrue(store.canUndoImport())
        assertTrue(store.undoImport())
        assertEquals(sample(), store.data.value)
        assertFalse(store.canUndoImport())
    }

    @Test fun badCopiesChangeNothing() = runBlocking {
        main.writeText(json(sample()))
        val store = open()
        suspend fun rejected(text: String): Throwable? = runCatching { store.importJson(text) }.exceptionOrNull()
        val ok = """{"id":"a","nombre":"Leer","creado":"2026-11-23"}"""
        assertNotNull(rejected("hola"))
        assertNotNull(rejected("""{"formato":"otra"}"""))
        assertNotNull(rejected(copy(ok.replace("2026-11-23", "-999999-01-01"))))
        assertTrue(rejected(copy(ok, version = 2)) is NewerCopyException)
        File(dir, "habitos.antes-de-recuperar.json.tmp/x").mkdirs()
        assertTrue(rejected(copy(ok)) is IOException) // sin poder guardar lo de antes, no se sustituye
        assertEquals(sample(), store.data.value)
    }

    @Test fun copyWithRepeatedHabitsOrHugeNames() = runBlocking {
        val store = open()
        val h = """{"id":"a","nombre":"${"x".repeat(500)}","creado":"2026-11-23"}"""
        store.importJson(copy("$h,$h"))
        assertEquals(40, store.data.value.habits.single().name.length)
    }
}
