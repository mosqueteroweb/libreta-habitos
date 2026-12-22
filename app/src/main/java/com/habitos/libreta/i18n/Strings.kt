package com.habitos.libreta.i18n

import com.habitos.libreta.data.Mark
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Idiomas de la app. Se elige con la bandera de la barra de arriba o en Ajustes. */
enum class Language(val flag: String, val label: String, val locale: Locale) {
    ES("🇪🇸", "Español", Locale.forLanguageTag("es-ES")),
    EN("🇬🇧", "English", Locale.forLanguageTag("en-GB"));

    val other: Language get() = if (this == ES) EN else ES

    companion object {
        /** Sin elección guardada: español si el móvil está en español, si no inglés. */
        fun fromSystem(): Language = if (Locale.getDefault().language == "es") ES else EN
    }
}

/**
 * Todos los textos de la app. Cada uno se escribe una sola vez, con su versión en español y en inglés
 * juntas, para que al cambiar o añadir uno no se olvide la traducción.
 */
class Strings private constructor(val language: Language) {
    private fun t(es: String, en: String) = if (language == Language.ES) es else en
    private val es get() = language == Language.ES

    val appName = t("Libreta de hábitos", "Habit Notebook")

    // Fechas
    private val months = if (es) listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    ) else listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val shortMonths = if (es) listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
    else listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun month(day: LocalDate) = months[day.monthValue - 1]
    fun shortMonth(day: LocalDate) = shortMonths[day.monthValue - 1]

    /** «23 nov» / «23 Nov». */
    fun shortDate(day: LocalDate) = "${day.dayOfMonth} ${shortMonth(day)}"

    /** L M X J V S D / M T W T F S S */
    fun dayLetter(day: LocalDate): String = t("LMXJVSD", "MTWTFSS")[day.dayOfWeek.value - 1].toString()

    fun dayName(day: LocalDate): String = day.dayOfWeek.getDisplayName(TextStyle.FULL, language.locale)

    /** «Semana del 23 al 29 de noviembre» / «Week of 23–29 November». */
    fun weekTitle(weekStart: LocalDate): String {
        val end = weekStart.plusDays(6)
        val s = weekStart.dayOfMonth
        val e = end.dayOfMonth
        return if (es) when {
            weekStart.year != end.year -> "Del $s de ${month(weekStart)} ${weekStart.year} al $e de ${month(end)} ${end.year}"
            weekStart.month != end.month -> "Del $s de ${month(weekStart)} al $e de ${month(end)}"
            else -> "Semana del $s al $e de ${month(end)}"
        } else when {
            weekStart.year != end.year -> "$s ${month(weekStart)} ${weekStart.year} – $e ${month(end)} ${end.year}"
            weekStart.month != end.month -> "$s ${month(weekStart)} – $e ${month(end)}"
            else -> "Week of $s–$e ${month(end)}"
        }
    }

    /** Título corto para el widget: «Semana del 23 nov al 29 nov» / «Week 23 Nov – 29 Nov». */
    fun shortWeekTitle(weekStart: LocalDate): String {
        val end = weekStart.plusDays(6)
        return t("Semana del ${shortDate(weekStart)} al ${shortDate(end)}", "Week ${shortDate(weekStart)} – ${shortDate(end)}")
    }

    fun days(n: Int) = if (es) (if (n == 1) "1 día" else "$n días") else (if (n == 1) "1 day" else "$n days")
    fun perfectDays(n: Int) =
        if (es) (if (n == 1) "1 día perfecto" else "$n días perfectos") else (if (n == 1) "1 perfect day" else "$n perfect days")

    fun markState(mark: Mark?) = when (mark) {
        Mark.DONE -> t("hecho", "done")
        Mark.FAILED -> t("no hecho", "not done")
        null -> t("sin marcar", "not marked")
    }

    /** Descripción de una casilla para el lector de pantalla. */
    fun cell(habit: String, day: LocalDate, mark: Mark?) = "$habit, ${dayName(day)} ${day.dayOfMonth}: ${markState(mark)}"

    // Comunes
    val cancel = t("Cancelar", "Cancel")
    val save = t("Guardar", "Save")
    val delete = t("Borrar", "Delete")
    val backToWeek = t("Volver a la semana", "Back to the week")
    val switchLanguage = t("Idioma: español. Cambiar a inglés", "Language: English. Switch to Spanish")

    // Semana
    val previousWeek = t("Semana anterior", "Previous week")
    val nextWeek = t("Semana siguiente", "Next week")
    val stats = t("Estadísticas", "Statistics")
    val myHabits = t("Mis hábitos", "My habits")
    val settings = t("Ajustes", "Settings")
    val backToThisWeek = t("Volver a esta semana →", "Back to this week →")
    val noHabitsThatWeek = t("Esta semana no apuntaste ningún hábito.", "You didn't track any habits this week.")
    val habit = t("Hábito", "Habit")
    /** Para el lector de pantalla, cuando el nombre lleva el subrayado del balance semanal. */
    fun weekResult(name: String, done: Int) = t("$name: $done de 7 días hechos esta semana", "$name: done on $done of 7 days this week")
    val legendGood = t("5 días o más", "5 days or more")
    val legendLow = t("3 o menos", "3 or fewer")
    val weekNote = t("Nota de la semana", "Note of the week")
    val weekNoteHint = t("¿Cómo ha ido la semana?", "How did the week go?")
    val emptyTitle = t("Tu libreta está en blanco", "Your notebook is blank")
    val emptyBody = t(
        "Apunta los hábitos que quieres seguir cada día. Toca uno para empezar:",
        "Write down the habits you want to keep every day. Tap one to start:",
    )
    val suggestions = if (es) listOf("Madrugar", "Leer", "Deporte", "Planificar") else listOf("Wake up early", "Read", "Exercise", "Plan the day")
    val writeAnother = t("Escribir otro hábito →", "Write another habit →")

    // Estadísticas
    val nothingToCount = t("Aún no hay hábitos que contar.", "No habits to count yet.")
    fun perfectThisMonth(n: Int) = if (es) when (n) {
        0 -> "Este mes aún no hay días perfectos"
        1 -> "Este mes llevas 1 día perfecto"
        else -> "Este mes llevas $n días perfectos"
    } else when (n) {
        0 -> "No perfect days yet this month"
        1 -> "1 perfect day so far this month"
        else -> "$n perfect days so far this month"
    }
    val byHabit = t("Por hábito", "By habit")
    val recentWeeks = t("Últimas semanas", "Recent weeks")
    val recentWeeksHelp = t(
        "Amarillo: día perfecto. Más verde, más hábitos cumplidos. Toca una semana para abrirla.",
        "Yellow: perfect day. The greener, the more habits done. Tap a week to open it.",
    )
    val notes = t("Notas", "Notes")
    val notesHelp = t("Toca una para abrir su semana.", "Tap one to open its week.")
    fun streaks(current: Int, best: Int) = t("Racha: ${days(current)} · Mejor: ${days(best)}", "Streak: ${days(current)} · Best: ${days(best)}")
    val thisMonth = t("Este mes", "This month")
    val sinceStart = t("Desde el principio", "Since the start")
    fun historyWeek(weekStart: LocalDate, perfect: Int) =
        t("Semana del ${weekStart.dayOfMonth} de ${shortMonth(weekStart)}", "Week of ${shortDate(weekStart)}") + ": " + perfectDays(perfect)

    // Mis hábitos
    val noneYet = t("Todavía no hay ninguno.", "None yet.")
    val archived = t("Archivados", "Archived")
    val archivedHelp = t(
        "No salen en las semanas nuevas; las semanas pasadas los conservan.",
        "They don't appear in new weeks; past weeks keep them.",
    )
    val restore = t("Recuperar", "Restore")
    fun deleteTitle(name: String) = t("¿Borrar «$name»?", "Delete “$name”?")
    val deleteBody = t(
        "Se borran también todas sus marcas de todas las semanas y no se puede deshacer. Si solo quieres dejar de verlo, archívalo.",
        "All its marks in every week are deleted too, and this can't be undone. If you just want to stop seeing it, archive it.",
    )
    val newHabit = t("Nuevo hábito", "New habit")
    val addHabit = t("Añadir hábito", "Add habit")
    fun moveUp(name: String) = t("Subir $name", "Move $name up")
    fun moveDown(name: String) = t("Bajar $name", "Move $name down")
    fun moreOptions(name: String) = t("Más opciones de $name", "More options for $name")
    val rename = t("Cambiar nombre", "Rename")
    val archive = t("Archivar", "Archive")

    // Ajustes
    val text = t("Letra", "Text")
    val typeface = t("Tipo", "Typeface")
    val size = t("Tamaño", "Size")
    val boldText = t("Letra en negrita", "Bold text")
    val sizeNormal = t("Normal", "Normal")
    val sizeLarge = t("Grande", "Large")
    val sizeXLarge = t("Muy grande", "Extra large")
    val fontHandwritten = t("Manuscrita", "Handwritten")
    val fontLegible = t("Muy legible", "Very legible")
    val fontSystem = t("Del móvil", "Phone's own")
    val languageSection = t("Idioma", "Language")
    val paper = t("Papel", "Paper")
    val nightPaper = t("Papel nocturno", "Night paper")
    val nightPaperHelp = t("Más apagado cuando el móvil está en modo oscuro.", "Dimmer when the phone is in dark mode.")
    val reminder = t("Recordatorio", "Reminder")
    val remindDaily = t("Avisarme cada día", "Remind me every day")
    val remindHelp = t("Solo si queda algún hábito del día sin marcar.", "Only if a habit of the day is still unmarked.")
    fun atTime(hour: Int, minute: Int) = t("A las %02d:%02d", "At %02d:%02d").format(hour, minute)
    val noPermission = t(
        "Sin permiso de notificaciones no se puede avisar. Puedes darlo en los ajustes de Android.",
        "Without notification permission there's no reminder. You can grant it in Android's settings.",
    )
    val backup = t("Copia de seguridad", "Backup")
    val backupHelp = t(
        "Los datos solo están en este móvil. Guarda una copia de vez en cuando.",
        "Your data is only on this phone. Save a copy now and then.",
    )
    val saveCopy = t("Guardar copia", "Save copy")
    val restoreCopy = t("Recuperar copia", "Restore copy")
    val copySaved = t("Copia guardada", "Copy saved")
    val copyNotSaved = t("No se pudo guardar la copia", "Couldn't save the copy")
    val cantReadFile = t("No se pudo leer el archivo", "Couldn't read the file")
    val reminderTime = t("Hora del aviso", "Reminder time")
    val restoreTitle = t("¿Recuperar esta copia?", "Restore this copy?")
    val restoreBody = t(
        "Sustituye todos los hábitos, marcas y notas actuales por los de la copia.",
        "Replaces all current habits, marks and notes with those in the copy.",
    )
    val copyRestored = t("Copia recuperada", "Copy restored")
    val notACopy = t("Ese archivo no es una copia de Hábitos", "That file isn't a Habit Notebook copy")

    val restoreFailed = t(
        "No se pudo recuperar la copia: no hay sitio para guardar lo que tienes ahora. No se ha cambiado nada.",
        "Couldn't restore the copy: there's no room to keep what you have now. Nothing has changed.",
    )
    val newerCopy = t(
        "Esa copia es de una versión más nueva de la app. Actualiza la app y vuelve a probar.",
        "That copy is from a newer version of the app. Update the app and try again.",
    )
    val undoRestore = t("Volver a lo de antes", "Go back to before")
    val undoTitle = t("¿Volver a lo que había antes?", "Go back to what you had before?")
    val undoBody = t(
        "Vuelven los hábitos, marcas y notas de antes de recuperar la copia. Lo que hayas apuntado después se pierde.",
        "Your habits, marks and notes from before restoring the copy come back. Anything written since then is lost.",
    )
    val undo = t("Volver", "Go back")
    val undone = t("Ha vuelto lo que había antes", "Your previous data is back")
    val undoFailed = t("No se pudo volver a lo de antes", "Couldn't go back")
    val reminderBlocked = t(
        "El aviso está parado: Android no deja que la app muestre notificaciones.",
        "The reminder is paused: Android isn't letting the app show notifications.",
    )
    val openAndroidSettings = t("Abrir ajustes de Android", "Open Android settings")

    // Problemas con los datos
    val saveFailed = t(
        "No se ha podido guardar. Libera espacio en el móvil y no cierres la app: se vuelve a intentar sola.",
        "Couldn't save. Free up space on the phone and keep the app open: it will try again by itself.",
    )
    val damagedTitle = t("El archivo de datos estaba dañado", "The data file was damaged")
    fun damagedRecovered(day: LocalDate) = t(
        "Se ha abierto el respaldo del ${day.dayOfMonth} de ${month(day)}. Revisa los últimos días: puede faltar algo de lo más reciente.",
        "The backup from ${day.dayOfMonth} ${month(day)} has been opened. Check the last few days: something recent may be missing.",
    )
    val damagedLost = t(
        "No había respaldo y la libreta empieza en blanco. Si tienes una copia guardada, recupérala en Ajustes. " +
            "El archivo dañado se conserva: puedes guardarlo por si se puede arreglar.",
        "There was no backup, so the notebook starts blank. If you have a saved copy, restore it in Settings. " +
            "The damaged file is kept: you can save it in case it can be repaired.",
    )
    val saveDamaged = t("Guardar archivo dañado", "Save damaged file")
    val understood = t("Entendido", "Got it")

    // Autoría
    val authorship = t("Autoría", "About")
    fun authorshipLine(version: String) =
        t("$appName $version · Mosqueteroweb · Código libre (GPLv3)", "$appName $version · Mosqueteroweb · Free software (GPLv3)")
    val authorshipButton = t("Autoría y licencias", "About and licences")
    val close = t("Cerrar", "Close")
    val freeSoftware = t("Aplicación de código libre · GNU GPLv3", "Free software · GNU GPLv3")
    val sourceAndContact = t("Código fuente y contacto", "Source code and contact")
    val updates = t("Actualizaciones", "Updates")
    val updatesHelp = t(
        "Descarga ahí el APK de la última versión e instálalo encima, o añade el repositorio F-Droid de Mosqueteroweb " +
            "para recibirlas solas: se conservan los hábitos, las semanas y los ajustes. Solo se pierden si desinstalas la app.",
        "Download the latest APK there and install it over this one, or add Mosqueteroweb's F-Droid repository " +
            "to get them automatically: your habits, weeks and settings are kept. They're only lost if you uninstall the app.",
    )
    val libraries = t("Bibliotecas y licencias", "Libraries and licences")
    val librariesHelp = t(
        "Los avisos y textos completos siguientes se incluyen en la aplicación y pueden consultarse sin conexión.",
        "The following notices and full texts are included in the app and can be read offline.",
    )
    val loadingLicences = t("Cargando licencias…", "Loading licences…")
    fun showLicence(title: String) = t("Ver $title", "Show $title")
    fun hideLicence(title: String) = t("Ocultar $title", "Hide $title")
    val noBrowser = t("No hay ningún navegador para abrir el enlace.", "There's no browser to open the link.")

    // Aviso diario
    val reminderChannel = t("Recordatorio diario", "Daily reminder")
    val reminderTitle = t("¿Has marcado tus hábitos de hoy?", "Have you marked today's habits?")
    val reminderText = t("Abre la libreta y apunta el día.", "Open the notebook and fill in the day.")

    // Widget
    val widgetTitle = t("Hábitos", "Habits")
    val widgetEmpty = t("Toca para apuntar el primero", "Tap to add the first one")
    fun todayDone(done: Int, total: Int) = t("Hoy, $done de $total hábitos hechos", "Today, $done of $total habits done")
    fun today(day: LocalDate) = t("Hoy, ${dayName(day)} ${day.dayOfMonth}", "Today, ${dayName(day)} ${day.dayOfMonth}")
    val tapToChange = t("Toca para cambiar", "Tap to change")

    companion object {
        private val ES = Strings(Language.ES)
        private val EN = Strings(Language.EN)
        fun of(language: Language): Strings = if (language == Language.ES) ES else EN
    }
}
