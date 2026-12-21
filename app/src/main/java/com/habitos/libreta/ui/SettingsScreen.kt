package com.habitos.libreta.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitos.libreta.BuildConfig
import com.habitos.libreta.data.NewerCopyException
import com.habitos.libreta.data.Store
import com.habitos.libreta.i18n.Language
import com.habitos.libreta.reminder.Reminder
import com.habitos.libreta.reminder.ReminderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(store: Store, onBack: () -> Unit) {
    val context = LocalContext.current
    var reminder by remember { mutableStateOf(Reminder.settings(context)) }
    val look by AppearanceStore.get(context).collectAsState()
    var pickingTime by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var showAuthorship by remember { mutableStateOf(false) }
    var canUndo by remember { mutableStateOf(store.canUndoImport()) }
    var askUndo by remember { mutableStateOf(false) }
    val s = look.strings
    val scope = rememberCoroutineScope()

    // El permiso se puede quitar o dar en los ajustes de Android: se mira cada vez que se vuelve aquí.
    var canNotify by remember { mutableStateOf(Reminder.canNotify(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) canNotify = Reminder.canNotify(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun update(s: ReminderSettings) {
        reminder = s
        Reminder.save(context, s)
    }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canNotify = Reminder.canNotify(context)
        if (granted) update(reminder.copy(enabled = true))
        else toast(s.noPermission)
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(store.exportJson().toByteArray()) }
                }
            }.onSuccess { toast(s.copySaved) }.onFailure { toast(s.copyNotSaved) }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { readCopy(context, uri) } }
                .onSuccess { text -> if (text != null) pendingImport = text else toast(s.notACopy) }
                .onFailure { toast(s.cantReadFile) }
        }
    }

    GridPaper(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ScreenHeader(s.settings, onBack)
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 8.dp)) {
                Section(s.languageSection)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Language.entries.forEach { language ->
                        FilterChip(
                            selected = look.language == language,
                            onClick = { AppearanceStore.save(context, look.copy(language = language)) },
                            label = { Text("${language.flag} ${language.label}", style = MaterialTheme.typography.titleMedium) },
                        )
                    }
                }

                Section(s.text)
                Text(s.typeface, style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = look.font == font,
                            onClick = { AppearanceStore.save(context, look.copy(font = font)) },
                            // Cada opción se muestra con su propia letra para poder compararlas.
                            label = {
                                Text(
                                    font.label(s),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = font.family(),
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize *
                                            (font.sizeFactor / look.font.sizeFactor),
                                    ),
                                )
                            },
                        )
                    }
                }
                Text(s.size, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.entries.forEach { size ->
                        FilterChip(
                            selected = look.textSize == size,
                            onClick = { AppearanceStore.save(context, look.copy(textSize = size)) },
                            label = { Text(size.label(s), style = MaterialTheme.typography.titleMedium) },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.boldText, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = look.bold, onCheckedChange = { AppearanceStore.save(context, look.copy(bold = it)) })
                }

                Section(s.paper)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.nightPaper, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.nightPaperHelp,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink.pencil,
                        )
                    }
                    Switch(checked = look.nightPaper, onCheckedChange = { AppearanceStore.save(context, look.copy(nightPaper = it)) })
                }

                Section(s.reminder)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.remindDaily, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.remindHelp,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink.pencil,
                        )
                    }
                    Switch(
                        checked = reminder.enabled && canNotify,
                        onCheckedChange = { on ->
                            when {
                                !on -> update(reminder.copy(enabled = false))
                                Reminder.lacksPermission(context) -> askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else -> update(reminder.copy(enabled = true))
                            }
                        },
                    )
                }
                if (reminder.enabled && !canNotify) {
                    Text(
                        s.reminderBlocked,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink.black,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    OutlinedButton(onClick = { openNotificationSettings(context) }, modifier = Modifier.padding(top = 8.dp)) {
                        Text(s.openAndroidSettings)
                    }
                }
                OutlinedButton(onClick = { pickingTime = true }, enabled = reminder.enabled && canNotify, modifier = Modifier.padding(top = 8.dp)) {
                    Text(s.atTime(reminder.hour, reminder.minute))
                }

                Section(s.backup)
                Text(
                    s.backupHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { exporter.launch("habitos-${LocalDate.now()}.json") }) { Text(s.saveCopy) }
                    OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) {
                        Text(s.restoreCopy)
                    }
                    if (canUndo) OutlinedButton(onClick = { askUndo = true }) { Text(s.undoRestore) }
                }

                Section(s.authorship)
                Text(
                    s.authorshipLine(BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                OutlinedButton(onClick = { showAuthorship = true }, modifier = Modifier.padding(top = 8.dp)) {
                    Text(s.authorshipButton)
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showAuthorship) AuthorshipDialog(onDismiss = { showAuthorship = false })

    if (pickingTime) {
        val state = rememberTimePickerState(reminder.hour, reminder.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(s.reminderTime) },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    update(reminder.copy(hour = state.hour, minute = state.minute))
                    pickingTime = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text(s.cancel) } },
        )
    }
    if (askUndo) {
        AlertDialog(
            onDismissRequest = { askUndo = false },
            title = { Text(s.undoTitle) },
            text = { Text(s.undoBody, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    askUndo = false
                    scope.launch {
                        toast(if (store.undoImport()) s.undone else s.undoFailed)
                        canUndo = store.canUndoImport()
                    }
                }) { Text(s.undo, color = Ink.red) }
            },
            dismissButton = { TextButton(onClick = { askUndo = false }) { Text(s.cancel) } },
        )
    }
    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(s.restoreTitle) },
            text = { Text(s.restoreBody, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        runCatching { store.importJson(text) }
                            .onSuccess { toast(s.copyRestored) }
                            .onFailure {
                                toast(
                                    when (it) {
                                        is NewerCopyException -> s.newerCopy
                                        is IOException -> s.restoreFailed
                                        else -> s.notACopy
                                    },
                                )
                            }
                        canUndo = store.canUndoImport()
                    }
                }) { Text(s.restore, color = Ink.red) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(s.cancel) } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** Lee el archivo elegido, o null si es demasiado grande para ser una copia de la libreta. */
private fun readCopy(context: Context, uri: Uri): String? =
    context.contentResolver.openInputStream(uri)!!.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > Store.MAX_COPY_BYTES) return null
        }
        out.toByteArray().decodeToString()
    }

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    runCatching { context.startActivity(intent) }
}
