package com.habitos.libreta.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitos.libreta.data.AppData
import com.habitos.libreta.data.Habit
import com.habitos.libreta.data.MAX_HABIT_NAME
import com.habitos.libreta.data.Store

@Composable
fun HabitsScreen(store: Store, data: AppData, onBack: () -> Unit) {
    var renaming by remember { mutableStateOf<Habit?>(null) }
    var deleting by remember { mutableStateOf<Habit?>(null) }
    val s = LocalStrings.current

    GridPaper(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ScreenHeader(s.myHabits, onBack)
            Column(Modifier.widthIn(max = 640.dp)) {
                NewHabitField(onAdd = store::addHabit)
                Spacer(Modifier.height(12.dp))

                if (data.activeHabits.isEmpty()) {
                    Text(s.noneYet, style = MaterialTheme.typography.titleMedium, color = Ink.pencil)
                }
                data.activeHabits.forEachIndexed { index, habit ->
                    HabitRow(
                        habit = habit,
                        canMoveUp = index > 0,
                        canMoveDown = index < data.activeHabits.lastIndex,
                        onUp = { store.moveHabit(habit.id, -1) },
                        onDown = { store.moveHabit(habit.id, +1) },
                        onRename = { renaming = habit },
                        onArchive = { store.archiveHabit(habit.id) },
                        onDelete = { deleting = habit },
                    )
                }

                if (data.archivedHabits.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        s.archived,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        s.archivedHelp,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink.pencil,
                    )
                    data.archivedHabits.forEach { habit ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink.pencil,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(onClick = { store.restoreHabit(habit.id) }) { Text(s.restore) }
                            TextButton(onClick = { deleting = habit }) { Text(s.delete, color = Ink.red) }
                        }
                    }
                }
            }
        }
    }

    renaming?.let { habit ->
        RenameDialog(
            habit = habit,
            onDismiss = { renaming = null },
            onConfirm = { name ->
                store.renameHabit(habit.id, name)
                renaming = null
            },
        )
    }
    deleting?.let { habit ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(s.deleteTitle(habit.name)) },
            text = {
                Text(
                    s.deleteBody,
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteHabit(habit.id)
                    deleting = null
                }) { Text(s.delete, color = Ink.red) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(s.cancel) } },
        )
    }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, LocalStrings.current.backToWeek) }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun NewHabitField(onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val s = LocalStrings.current
    val submit = {
        if (name.isNotBlank()) {
            onAdd(name)
            name = ""
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_HABIT_NAME) },
            label = { Text(s.newHabit) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        FilledIconButton(onClick = submit, enabled = name.isNotBlank()) { Icon(Icons.Filled.Add, s.addHabit) }
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val s = LocalStrings.current
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                habit.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onUp, enabled = canMoveUp) { Icon(Icons.Filled.KeyboardArrowUp, s.moveUp(habit.name)) }
            IconButton(onClick = onDown, enabled = canMoveDown) { Icon(Icons.Filled.KeyboardArrowDown, s.moveDown(habit.name)) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, s.moreOptions(habit.name)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(s.rename) }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text(s.archive) }, onClick = { menu = false; onArchive() })
                    DropdownMenuItem(text = { Text(s.delete, color = Ink.red) }, onClick = { menu = false; onDelete() })
                }
            }
        }
        HorizontalDivider(color = Ink.blue.copy(alpha = 0.3f))
    }
}

@Composable
private fun RenameDialog(habit: Habit, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(habit.name) }
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.rename) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_HABIT_NAME) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onConfirm(name) }),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(s.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
