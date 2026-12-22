package com.habitos.libreta.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.Mark
import com.habitos.libreta.data.Store
import com.habitos.libreta.data.weekDays
import com.habitos.libreta.data.WeekVerdict
import com.habitos.libreta.data.isWeekClosed
import com.habitos.libreta.data.weekStartOf
import com.habitos.libreta.data.weekVerdict
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Semanas hacia atrás que se pueden recorrer deslizando (unos 20 años). */
private const val WEEKS_BACK = 1040

@Composable
fun WeekScreen(
    store: Store,
    data: AppData,
    today: LocalDate,
    initialWeek: LocalDate,
    onWeekShown: (LocalDate) -> Unit,
    onOpenStats: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val currentWeek = weekStartOf(today)
    val startPage = (WEEKS_BACK - ChronoUnit.WEEKS.between(weekStartOf(initialWeek), currentWeek).toInt())
        .coerceIn(0, WEEKS_BACK)
    val pager = rememberPagerState(initialPage = startPage) { WEEKS_BACK + 1 }
    val scope = rememberCoroutineScope()
    fun weekAt(page: Int): LocalDate = currentWeek.minusWeeks((WEEKS_BACK - page).toLong())
    val shownWeek = weekAt(pager.currentPage)
    LaunchedEffect(shownWeek) { onWeekShown(shownWeek) }
    val s = LocalStrings.current

    GridPaper(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxWidth().height(16.dp)) { drawSpiral() }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    enabled = pager.currentPage > 0,
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, s.previousWeek) }
                IconButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    enabled = pager.currentPage < WEEKS_BACK,
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, s.nextWeek) }
                Spacer(Modifier.weight(1f))
                LanguageButton()
                IconButton(onClick = onOpenStats) { Icon(StatsIcon, s.stats) }
                IconButton(onClick = onOpenHabits) { Icon(Icons.Filled.Edit, s.myHabits) }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, s.settings) }
            }
            Text(
                s.weekTitle(shownWeek),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).semantics { heading() },
            )
            if (pager.currentPage < WEEKS_BACK) {
                TextButton(
                    onClick = { scope.launch { pager.animateScrollToPage(WEEKS_BACK) } },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Text(s.backToThisWeek, color = Ink.red) }
            }

            HorizontalPager(pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                WeekPage(
                    store = store,
                    data = data,
                    weekStart = weekAt(page),
                    today = today,
                    isCurrentWeek = page == WEEKS_BACK,
                    onOpenHabits = onOpenHabits,
                )
            }
        }
    }
}

@Composable
private fun WeekPage(
    store: Store,
    data: AppData,
    weekStart: LocalDate,
    today: LocalDate,
    isCurrentWeek: Boolean,
    onOpenHabits: () -> Unit,
) {
    val habits = data.habitsFor(weekStart)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        val scroll = rememberScrollState()
        val pageModifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp)

        when {
            habits.isEmpty() && isCurrentWeek && data.activeHabits.isEmpty() ->
                Column(pageModifier) { EmptyState(store, onOpenHabits) }
            habits.isEmpty() ->
                Column(pageModifier) {
                    Text(
                        LocalStrings.current.noHabitsThatWeek,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink.pencil,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            wide ->
                Row(pageModifier, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Column(Modifier.weight(1.5f)) {
                        HabitTable(store, data, habits, weekStart, today)
                        WeekSummary(data, habits, weekStart, today)
                    }
                    Column(Modifier.weight(1f)) { WeekNote(store, data, weekStart) }
                }
            else ->
                Column(pageModifier) {
                    HabitTable(store, data, habits, weekStart, today)
                    WeekSummary(data, habits, weekStart, today)
                    Spacer(Modifier.height(16.dp))
                    WeekNote(store, data, weekStart)
                    Spacer(Modifier.height(32.dp))
                }
        }
    }
}

@Composable
private fun HabitTable(
    store: Store,
    data: AppData,
    habits: List<Habit>,
    weekStart: LocalDate,
    today: LocalDate,
) {
    val days = weekDays(weekStart)
    val s = LocalStrings.current
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val nameW = (maxWidth * 0.32f).coerceIn(92.dp, 240.dp)
        val cellW = (maxWidth - nameW) / 7
        val k = LocalTextScale.current
        val headerH = with(LocalDensity.current) { scaledSp(58f).toDp() } + 8.dp
        val rowH = cellW.coerceIn(48.dp * k, 72.dp * k)
        val tableH = headerH + rowH * habits.size
        val density = LocalDensity.current
        val perfect = days.map { data.isPerfectDay(it) }
        val seedBase = weekStart.toEpochDay().toInt()
        // Cuánto está pintada cada columna de amarillo: al completar el día se pinta de arriba abajo.
        val paint = remember(weekStart) { days.indices.map { Animatable(if (perfect[it]) 1f else 0f) } }
        days.indices.forEach { i ->
            LaunchedEffect(weekStart, perfect[i]) {
                val anim = paint[i]
                when {
                    !perfect[i] -> anim.snapTo(0f)
                    anim.value < 1f -> {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        anim.animateTo(1f, tween(durationMillis = 550))
                    }
                }
            }
        }

        // Al cerrar la semana (última casilla del domingo) se subrayan los nombres, uno tras otro.
        val closed = data.isWeekClosed(weekStart, today)
        val underline = remember(weekStart, habits.size) { habits.map { Animatable(if (closed) 1f else 0f) } }
        LaunchedEffect(weekStart, closed, habits.size) {
            if (!closed) {
                underline.forEach { it.snapTo(0f) }
                return@LaunchedEffect
            }
            underline.forEachIndexed { i, anim ->
                if (anim.value < 1f) launch {
                    delay(250L + 140L * i)
                    anim.animateTo(1f, tween(durationMillis = 420))
                }
            }
        }

        Box(
            Modifier
                .width(maxWidth)
                .height(tableH)
                .drawBehind {
                    with(density) {
                        val n = nameW.toPx()
                        val c = cellW.toPx()
                        val h = headerH.toPx()
                        val r = rowH.toPx()
                        paint.forEachIndexed { i, anim ->
                            val p = anim.value
                            if (p > 0f) {
                                val bottom = 4f + (size.height - 6f) * p
                                highlighter(n + c * i + c * 0.1f, 4f, n + c * (i + 1) - c * 0.1f, bottom, seedBase + i)
                            }
                        }
                        for (i in 0..6) {
                            val x = n + c * i
                            inkLine(Offset(x, 2f), Offset(x, size.height - 2f), seedBase * 31 + i)
                        }
                        for (row in 0 until habits.size) {
                            val y = h + r * row
                            inkLine(Offset(0f, y), Offset(size.width, y), seedBase * 17 + row)
                        }
                    }
                },
        ) {
            // Cabecera
            Text(
                s.habit,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(nameW).height(headerH).padding(start = 4.dp, top = 12.dp),
            )
            days.forEachIndexed { i, day ->
                DayHeader(
                    day = day,
                    isToday = day == today,
                    isFuture = day > today,
                    modifier = Modifier.offset(x = nameW + cellW * i).width(cellW).height(headerH),
                )
            }
            // Filas
            habits.forEachIndexed { row, habit ->
                val y = headerH + rowH * row
                HabitName(
                    name = habit.name,
                    verdict = if (closed) data.weekVerdict(habit, weekStart) else null,
                    done = data.doneCount(habit.id, weekStart),
                    progress = underline[row].value,
                    seed = seedBase * 7 + row,
                    modifier = Modifier.offset(y = y).width(nameW).height(rowH),
                )
                days.forEachIndexed { i, day ->
                    val mark = data.markOf(habit.id, day)
                    MarkCell(
                        mark = mark,
                        seed = (day.toEpochDay() * 131 + habit.id.hashCode()).toInt(),
                        enabled = day <= today,
                        description = s.cell(habit.name, day, mark),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            store.cycleMark(habit.id, day)
                        },
                        modifier = Modifier.offset(x = nameW + cellW * i, y = y).width(cellW).height(rowH),
                    )
                }
            }
        }
    }
}

/**
 * Nombre del hábito en la libreta. Con la semana cerrada, si toca, lleva debajo de las palabras
 * (solo de las palabras, línea a línea) un trazo de rotulador verde o naranja.
 */
@Composable
private fun HabitName(name: String, verdict: WeekVerdict?, done: Int, progress: Float, seed: Int, modifier: Modifier) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val s = LocalStrings.current
    BasicText(
        name,
        // Interlineado justo: las dos líneas caben con la letra más grande y queda sitio para el recuadro.
        style = TextStyle(
            fontFamily = LocalAppFont.current,
            color = Ink.blue,
            fontWeight = FontWeight.Bold,
            lineHeight = 1.08.em,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
        ),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = scaledSp(15f), maxFontSize = scaledSp(26f)),
        onTextLayout = { layout = it },
        modifier = modifier
            .padding(start = 4.dp, end = 6.dp)
            // Se dibuja sobre la celda entera (no solo sobre el texto) para que el recuadro no pise la tabla.
            .drawBehind {
                val l = layout ?: return@drawBehind
                val lines = 0 until l.lineCount
                // El texto va centrado en la celda.
                val dy = (size.height - l.size.height) / 2
                val inset = 2.dp.toPx()
                when (verdict) {
                    // 5 días o más: recuadro verde alrededor de todas las palabras.
                    WeekVerdict.GOOD -> {
                        val h = l.getLineBottom(0) - l.getLineTop(0)
                        handBox(
                            left = (lines.minOf { l.getLineLeft(it) } - 5.dp.toPx()).coerceAtLeast(-inset),
                            // Las líneas tienen mucho aire: se ciñe a las letras, no a la caja de la línea,
                            // y nunca llega a las líneas de la tabla.
                            top = (dy + l.getLineBaseline(0) - h * 0.72f).coerceAtLeast(inset),
                            right = (lines.maxOf { l.getLineRight(it) } + 5.dp.toPx()).coerceAtMost(size.width + inset),
                            bottom = (dy + l.getLineBaseline(l.lineCount - 1) + h * 0.24f).coerceAtMost(size.height - inset),
                            seed = seed,
                            color = Ink.boxGreen,
                            progress = progress,
                        )
                    }
                    // 3 o menos: subrayado naranja discontinuo bajo cada línea.
                    WeekVerdict.LOW -> for (line in lines) {
                        val h = l.getLineBottom(line) - l.getLineTop(line)
                        // Justo bajo la línea base: pisa solo los rabitos de p, g o y, y el azul se lee bien.
                        dashedUnderline(
                            left = l.getLineLeft(line),
                            right = l.getLineRight(line),
                            y = dy + l.getLineBaseline(line) + h * 0.10f,
                            thickness = h * 0.16f,
                            seed = seed * 13 + line,
                            color = Ink.markerOrange,
                            progress = progress,
                        )
                    }
                    null -> Unit
                }
            }
            // Con recuadro, un poco de margen arriba y abajo para que quepa entre las letras y la tabla.
            .padding(vertical = if (verdict == WeekVerdict.GOOD) 2.dp else 0.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .semantics { if (verdict != null) contentDescription = s.weekResult(name, done) },
    )
}

@Composable
private fun DayHeader(day: LocalDate, isToday: Boolean, isFuture: Boolean, modifier: Modifier) {
    // Los días que faltan por llegar, a lápiz; los demás, a tinta.
    val ink = if (isFuture) Ink.pencil else Ink.blue
    val numberHeight = with(LocalDensity.current) { scaledSp(30f).toDp() }
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(LocalStrings.current.dayLetter(day), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ink)
        Box(
            Modifier
                .size(34.dp * LocalTextScale.current, numberHeight)
                .drawBehind { if (isToday) handCircle(day.toEpochDay().toInt()) },
            contentAlignment = Alignment.Center,
        ) {
            // Con la letra muy grande, el número se encoge lo justo para caber entero en su columna.
            BasicText(
                day.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) Ink.red else ink,
                    lineHeight = TextUnit.Unspecified,
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.titleMedium.fontSize),
            )
        }
    }
}

@Composable
private fun MarkCell(
    mark: Mark?,
    seed: Int,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val progress = remember { Animatable(1f) }
    var drawn by remember { mutableStateOf(mark) }
    LaunchedEffect(mark) {
        if (mark != drawn) {
            drawn = mark
            if (mark != null) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 260))
            }
        }
    }
    Canvas(
        modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(4.dp),
    ) {
        when (drawn) {
            Mark.DONE -> checkMark(seed, progress.value)
            Mark.FAILED -> crossMark(seed, progress.value)
            null -> Unit
        }
    }
}

@Composable
private fun WeekSummary(data: AppData, habits: List<Habit>, weekStart: LocalDate, today: LocalDate) {
    val s = LocalStrings.current
    val perfect = weekDays(weekStart).count { data.isPerfectDay(it) }
    if (perfect > 0) {
        Text(
            s.perfectDays(perfect),
            style = MaterialTheme.typography.titleMedium,
            color = Ink.pencil,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp),
        )
    }
    // Leyenda del balance, solo con la semana cerrada y si hay alguna marca que explicar.
    if (!data.isWeekClosed(weekStart, today)) return
    val verdicts = habits.mapNotNull { data.weekVerdict(it, weekStart) }.toSet()
    if (verdicts.isEmpty()) return
    FlowRow(
        Modifier.padding(top = 6.dp, start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (WeekVerdict.GOOD in verdicts) LegendItem(s.legendGood) {
            handBox(2.dp.toPx(), 2.dp.toPx(), size.width - 2.dp.toPx(), size.height - 2.dp.toPx(), 7, Ink.boxGreen, 1f)
        }
        if (WeekVerdict.LOW in verdicts) LegendItem(s.legendLow) {
            dashedUnderline(4.dp.toPx(), size.width - 4.dp.toPx(), size.height * 0.6f, size.height * 0.28f, 7, Ink.markerOrange, 1f)
        }
    }
}

@Composable
private fun LegendItem(text: String, sample: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    val k = LocalTextScale.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(30.dp * k, 20.dp * k)) { sample() }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Ink.pencil)
    }
}

@Composable
private fun WeekNote(store: Store, data: AppData, weekStart: LocalDate) {
    var text by remember(weekStart) { mutableStateOf(data.notes[weekStart].orEmpty()) }
    val s = LocalStrings.current
    val style = TextStyle(
        fontFamily = LocalAppFont.current, fontSize = scaledSp(26f), lineHeight = scaledSp(34f), color = Ink.black, fontWeight = LocalBodyWeight.current,
    )
    val lineHeightSp = scaledSp(34f)
    val lineHeight = with(LocalDensity.current) { lineHeightSp.toPx() }
    Column(Modifier.fillMaxWidth()) {
        Text(
            s.weekNote,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Ink.black,
            // Subrayado a mano, como en la libreta
            modifier = Modifier.padding(bottom = 6.dp).drawBehind {
                inkLine(
                    Offset(-2f, size.height + 1.dp.toPx()),
                    Offset(size.width + 4f, size.height - 1.dp.toPx()),
                    seed = weekStart.toEpochDay().toInt(),
                    color = Ink.black,
                    width = 2.2f,
                )
            },
        )
        BasicTextField(
            value = text,
            onValueChange = {
                text = it
                store.setNote(weekStart, it)
            },
            textStyle = style,
            cursorBrush = SolidColor(Ink.red),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp * 4 * LocalTextScale.current)
                .semantics { contentDescription = s.weekNote }
                .drawBehind {
                    var y = lineHeight
                    while (y <= size.height + 1f) {
                        drawLine(Ink.black.copy(alpha = 0.3f), Offset(0f, y - 4f), Offset(size.width, y - 4f), 1.dp.toPx())
                        y += lineHeight
                    }
                },
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) Text(s.weekNoteHint, style = style.copy(color = Ink.pencil))
                    inner()
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyState(store: Store, onOpenHabits: () -> Unit) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.emptyTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            s.emptyBody,
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.suggestions.forEach { name ->
                OutlinedButton(onClick = { store.addHabit(name) }) { Text("+ $name") }
            }
        }
        TextButton(onClick = onOpenHabits) { Text(s.writeAnother, color = Ink.red) }
    }
}

/** Bandera del idioma actual; al tocarla se cambia al otro (español ⇄ inglés). */
@Composable
private fun LanguageButton() {
    val context = LocalContext.current
    val look by AppearanceStore.get(context).collectAsState()
    IconButton(
        onClick = { AppearanceStore.save(context, look.copy(language = look.language.other)) },
        modifier = Modifier.semantics { contentDescription = look.strings.switchLanguage },
    ) {
        Text(look.language.flag, style = TextStyle(fontSize = 22.sp))
    }
}
