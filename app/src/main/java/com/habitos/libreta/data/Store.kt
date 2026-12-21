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
import kotlinx.coroutines.withContext
import com.habitos.libreta.widget.HabitWidget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Lo que hay que contar al usuario cuando el archivo de datos apareció dañado. */
sealed interface DataNotice {
    /** Se abrió el respaldo guardado el día [day]. */
    data class Recovered(val day: LocalDate) : DataNotice

    /** No había respaldo: la libreta empieza en blanco y el archivo dañado se conserva aparte. */
    data object Lost : DataNotice
}

/** La copia la guardó una versión más nueva de la app, que puede tener datos que esta no entiende. */
class NewerCopyException : Exception()

/**
 * Todos los datos viven en un único JSON en la memoria interna de la app.
 * Son pocos (hábitos × días), así que se reescribe entero en cada cambio.
 *
 * Junto a él hay un respaldo que se renueva una vez al día, por si el archivo se daña, y, tras
 * recuperar una copia, lo que había antes, por si hay que deshacerlo.
 */
class Store internal constructor(private val dir: File, private val onChanged: suspend () -> Unit) {

    private val file = File(dir, FILE_NAME)
    private val backup = File(dir, BACKUP_NAME)
    private val beforeImport = File(dir, BEFORE_IMPORT_NAME)
    private val noticeFile = File(dir, NOTICE_NAME)

    private val _notice = MutableStateFlow<DataNotice?>(null)
    /** Aviso pendiente de datos dañados; sigue ahí hasta [dismissNotice], aunque la app se cierre. */
    val notice: StateFlow<DataNotice?> = _notice.asStateFlow()

    private val _saveFailed = MutableStateFlow(false)
    /** El último intento de guardar falló (casi siempre, móvil sin espacio). Se reintenta solo. */
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    /** Lo último que se recuperó de una copia, para saber si se ha apuntado algo después. */
    private var lastImported: AppData? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pendingWrites = Channel<Unit>(Channel.CONFLATED)

    private val writeLock = Mutex()

    init {
        scope.launch {
            for (unused in pendingWrites) {
                var wait = 2_000L
                while (!writeNow()) {
                    delay(wait)
                    wait = (wait * 2).coerceAtMost(15_000L)
                }
            }
        }
        // Los datos vienen del respaldo: se vuelve a crear el archivo principal.
        if (!file.exists() && _data.value != AppData()) pendingWrites.trySend(Unit)
        // Avisa (al widget) cuando cambian los datos, agrupando los cambios seguidos.
        scope.launch {
            data.drop(1).collectLatest {
                delay(250)
                runCatching { onChanged() }
            }
        }
    }

    /**
     * Escribe ya el archivo y dice si se pudo. El widget lo usa para no perder un toque si Android
     * cierra la app.
     */
    suspend fun writeNow(): Boolean = writeLock.withLock {
        runCatching { renewBackup() }
        try {
            writeAtomically(file, toJson(_data.value).toString())
            _saveFailed.value = false
            true
        } catch (_: IOException) {
            _saveFailed.value = true
            false
        }
    }

    /** Una vez al día, antes de escribir encima, guarda como respaldo el archivo actual si está sano. */
    private fun renewBackup() {
        if (!file.exists() || (backup.exists() && dayOf(backup) == LocalDate.now())) return
        val text = file.readText()
        fromJson(JSONObject(text))
        writeAtomically(backup, text)
    }

    private fun load(): AppData {
        if (noticeFile.exists()) _notice.value = readNotice()
        if (file.exists()) {
            parse(file)?.let { return it }
            // Se aparta el archivo dañado en vez de perderlo al escribir encima.
            val aside = File(dir, "$DAMAGED_PREFIX${System.currentTimeMillis()}")
            if (!file.renameTo(aside)) runCatching { file.copyTo(aside, overwrite = true) }
            val saved = parse(backup)
            _notice.value = if (saved != null) DataNotice.Recovered(dayOf(backup)) else DataNotice.Lost
            runCatching { noticeFile.writeText(if (saved != null) dayOf(backup).toString() else "") }
            return saved ?: AppData()
        }
        return parse(backup) ?: AppData()
    }

    private fun readNotice(): DataNotice =
        runCatching { DataNotice.Recovered(LocalDate.parse(noticeFile.readText())) }.getOrDefault(DataNotice.Lost)

    fun dismissNotice() {
        _notice.value = null
        noticeFile.delete()
    }

    /** El último archivo dañado que se apartó, para poder guardarlo fuera. */
    fun damagedFile(): File? = dir.listFiles { f -> f.name.startsWith(DAMAGED_PREFIX) }?.maxByOrNull { it.name }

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

    fun restoreHabit(id: String, today: LocalDate = LocalDate.now()) = change { d ->
        d.copy(habits = d.habits.map { if (it.id == id) it.restored(today) else it })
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

    /**
     * Sustituye todos los datos y guarda aparte los que había. Lanza una excepción, sin cambiar nada,
     * si el texto no es una copia válida o si no se pudieron guardar los de antes.
     */
    suspend fun importJson(text: String) = withContext(Dispatchers.IO) {
        val imported = fromCopy(text)
        val current = _data.value
        // Dos copias seguidas sin apuntar nada entre medias: lo de antes sigue siendo lo primero.
        val untouched = current == lastImported && canUndoImport()
        if (current != AppData() && !untouched) writeAtomically(beforeImport, toJson(current).toString())
        change { imported }
        lastImported = imported
    }

    /** Lo que había antes de la última copia recuperada se guarda [UNDO_DAYS] días. */
    fun canUndoImport(): Boolean =
        beforeImport.exists() && dayOf(beforeImport) >= LocalDate.now().minusDays(UNDO_DAYS)

    /** Vuelve a los datos de antes de recuperar la última copia. Dice si se pudo. */
    suspend fun undoImport(): Boolean = withContext(Dispatchers.IO) {
        val previous = parse(beforeImport) ?: return@withContext false
        change { previous }
        lastImported = null
        // Solo se borra cuando ya está a salvo en el archivo principal.
        if (writeNow()) beforeImport.delete()
        true
    }

    companion object {
        private const val FILE_NAME = "habitos.json"
        private const val BACKUP_NAME = "habitos.respaldo.json"
        private const val BEFORE_IMPORT_NAME = "habitos.antes-de-recuperar.json"
        private const val NOTICE_NAME = "habitos.aviso"
        private const val DAMAGED_PREFIX = "$FILE_NAME.danado-"
        private const val FORMAT = "habitos-libreta"
        private const val VERSION = 1
        const val UNDO_DAYS = 7L

        /** Tamaño máximo de una copia: sobra para muchas décadas de hábitos. */
        const val MAX_COPY_BYTES = 10 * 1024 * 1024

        @Volatile private var instance: Store? = null

        fun get(context: Context): Store = instance ?: synchronized(this) {
            val app = context.applicationContext
            instance ?: Store(app.filesDir) { HabitWidget.refresh(app) }.also { instance = it }
        }

        private fun parse(file: File): AppData? =
            if (file.exists()) runCatching { fromJson(JSONObject(file.readText())) }.getOrNull() else null

        private fun dayOf(file: File): LocalDate =
            Instant.ofEpochMilli(file.lastModified()).atZone(ZoneId.systemDefault()).toLocalDate()

        /** O queda el texto nuevo entero o, si algo falla (IOException), el archivo de antes intacto. */
        private fun writeAtomically(file: File, text: String) {
            val tmp = File(file.parentFile, "${file.name}.tmp")
            try {
                FileOutputStream(tmp).use {
                    it.write(text.toByteArray())
                    it.fd.sync()
                }
                if (!tmp.renameTo(file)) throw IOException("No se pudo sustituir ${file.name}")
            } catch (e: IOException) {
                tmp.delete()
                throw e
            }
        }

        /** Lee una copia elegida por el usuario, que puede venir de cualquier sitio. */
        private fun fromCopy(text: String): AppData {
            val o = JSONObject(text)
            require(o.optString("formato") == FORMAT) { "No es una copia de Hábitos" }
            if (o.optInt("version", VERSION) > VERSION) throw NewerCopyException()
            val d = fromJson(o)
            // Una fecha absurda haría que Estadísticas recorriera miles de años día a día.
            require(d.habits.all { it.created.year in 1970..2200 }) { "Fecha imposible" }
            return d.copy(habits = d.habits.map { it.copy(name = it.name.take(MAX_HABIT_NAME)) })
        }

        fun toJson(d: AppData): JSONObject = JSONObject().apply {
            put("formato", FORMAT)
            put("version", VERSION)
            put("habitos", JSONArray().apply {
                d.habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("nombre", h.name)
                        put("creado", h.created.toString())
                        h.archived?.let { put("archivado", it.toString()) }
                        if (h.pauses.isNotEmpty()) put("pausas", JSONArray().apply {
                            h.pauses.forEach { p ->
                                put(JSONObject().put("desde", p.from.toString()).put("hasta", p.to.toString()))
                            }
                        })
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
                    pauses = h.optJSONArray("pausas")?.let { a ->
                        (0 until a.length()).map { n ->
                            val p = a.getJSONObject(n)
                            Pause(LocalDate.parse(p.getString("desde")), LocalDate.parse(p.getString("hasta")))
                        }
                    }.orEmpty(),
                )
            }.distinctBy { it.id }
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
