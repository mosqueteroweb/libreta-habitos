package com.habitos.libreta.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.habitos.libreta.widget.HabitWidget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

/**
 * Todos los datos viven en un único JSON en la memoria interna de la app.
 * Son pocos (hábitos × días), así que se reescribe entero en cada cambio.
 */
class Store private constructor(private val file: File, private val onChanged: suspend () -> Unit) {

    private val _data = MutableStateFlow(read(file))
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingWrites = Channel<Unit>(Channel.CONFLATED)

    private val writeLock = Mutex()

    init {
        scope.launch {
            for (unused in pendingWrites) writeNow()
        }
        // Avisa (al widget) cuando cambian los datos, agrupando los cambios seguidos.
        scope.launch {
            data.drop(1).collectLatest {
                delay(250)
                runCatching { onChanged() }
            }
        }
    }

    /** Escribe ya el archivo. El widget lo usa para no perder un toque si Android cierra la app. */
    suspend fun writeNow() = writeLock.withLock {
        writeAtomically(file, toJson(_data.value).toString())
    }

    private fun change(transform: (AppData) -> AppData) {
        _data.update(transform)
        pendingWrites.trySend(Unit)
    }

    fun cycleMark(habitId: String, day: LocalDate) = change { d ->
        d.withMark(habitId, day, d.markOf(habitId, day).next())
    }

    fun setNote(weekStart: LocalDate, text: String) = change { it.withNote(weekStart, text) }

    fun addHabit(name: String, today: LocalDate = LocalDate.now()) = change { d ->
        d.copy(habits = d.habits + Habit(UUID.randomUUID().toString(), name.trim(), today))
    }

    fun renameHabit(id: String, name: String) = change { d ->
        d.copy(habits = d.habits.map { if (it.id == id) it.copy(name = name.trim()) else it })
    }

    fun archiveHabit(id: String, today: LocalDate = LocalDate.now()) = change { d ->
        d.copy(habits = d.habits.map { if (it.id == id) it.copy(archived = today) else it })
    }

    fun restoreHabit(id: String) = change { d ->
        d.copy(habits = d.habits.map { if (it.id == id) it.copy(archived = null) else it })
    }

    fun deleteHabit(id: String) = change { it.withoutHabit(id) }

    /** Mueve un hábito activo una posición arriba (-1) o abajo (+1) entre los activos. */
    fun moveHabit(id: String, delta: Int) = change { d ->
        val active = d.activeHabits.toMutableList()
        val from = active.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in active.indices) return@change d
        active.add(to, active.removeAt(from))
        d.copy(habits = active + d.archivedHabits)
    }

    fun exportJson(): String = toJson(_data.value).toString(2)

    /** Sustituye todos los datos. Lanza una excepción si el texto no es una copia válida. */
    fun importJson(text: String) {
        val imported = fromJson(JSONObject(text))
        change { imported }
    }

    companion object {
        private const val FILE_NAME = "habitos.json"
        private const val FORMAT = "habitos-libreta"

        @Volatile private var instance: Store? = null

        fun get(context: Context): Store = instance ?: synchronized(this) {
            val app = context.applicationContext
            instance ?: Store(File(app.filesDir, FILE_NAME)) { HabitWidget.refresh(app) }.also { instance = it }
        }

        private fun read(file: File): AppData {
            if (!file.exists()) return AppData()
            return runCatching { fromJson(JSONObject(file.readText())) }.getOrElse {
                // Se guarda el archivo dañado aparte en vez de perderlo al escribir encima.
                file.copyTo(File(file.parentFile, "$FILE_NAME.danado-${System.currentTimeMillis()}"), overwrite = true)
                AppData()
            }
        }

        private fun writeAtomically(file: File, text: String) {
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(file)) {
                file.writeText(text)
                tmp.delete()
            }
        }

        fun toJson(d: AppData): JSONObject = JSONObject().apply {
            put("formato", FORMAT)
            put("version", 1)
            put("habitos", JSONArray().apply {
                d.habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("nombre", h.name)
                        put("creado", h.created.toString())
                        h.archived?.let { put("archivado", it.toString()) }
                    })
                }
            })
            put("marcas", JSONObject().apply {
                d.marks.toSortedMap().forEach { (day, m) ->
                    put(day.toString(), JSONObject().apply { m.forEach { (id, mark) -> put(id, mark.code) } })
                }
            })
            put("notas", JSONObject().apply {
                d.notes.toSortedMap().forEach { (week, text) -> put(week.toString(), text) }
            })
        }

        fun fromJson(o: JSONObject): AppData {
            require(o.optString("formato") == FORMAT) { "No es una copia de Hábitos" }
            val habitsJson = o.getJSONArray("habitos")
            val habits = (0 until habitsJson.length()).map { i ->
                val h = habitsJson.getJSONObject(i)
                Habit(
                    id = h.getString("id"),
                    name = h.getString("nombre"),
                    created = LocalDate.parse(h.getString("creado")),
                    archived = h.optString("archivado").takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
                )
            }
            val ids = habits.map { it.id }.toSet()
            val marksJson = o.optJSONObject("marcas") ?: JSONObject()
            val marks = marksJson.keys().asSequence().associate { key ->
                val dayJson = marksJson.getJSONObject(key)
                LocalDate.parse(key) to dayJson.keys().asSequence()
                    .filter { it in ids }
                    .mapNotNull { id -> Mark.fromCode(dayJson.getString(id))?.let { id to it } }
                    .toMap()
            }.filterValues { it.isNotEmpty() }
            val notesJson = o.optJSONObject("notas") ?: JSONObject()
            val notes = notesJson.keys().asSequence().associate { LocalDate.parse(it) to notesJson.getString(it) }
            return AppData(habits, marks, notes)
        }
    }
}
