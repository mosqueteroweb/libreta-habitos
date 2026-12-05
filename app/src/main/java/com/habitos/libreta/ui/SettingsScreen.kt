package com.habitos.libreta.ui

import android.Manifest
import android.os.Build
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitos.libreta.BuildConfig
import com.habitos.libreta.data.Store
import com.habitos.libreta.reminder.Reminder
import com.habitos.libreta.reminder.ReminderSettings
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

    fun update(s: ReminderSettings) {
        reminder = s
        Reminder.save(context, s)
    }
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) update(reminder.copy(enabled = true))
        else toast("Sin permiso de notificaciones no se puede avisar. Puedes darlo en los ajustes de Android.")
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(store.exportJson().toByteArray()) }
        }.onSuccess { toast("Copia guardada") }.onFailure { toast("No se pudo guardar la copia") }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
            .onSuccess { pendingImport = it }
            .onFailure { toast("No se pudo leer el archivo") }
    }

    GridPaper(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ScreenHeader("Ajustes", onBack)
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 8.dp)) {
                Section("Letra")
                Text("Tipo", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontChoice.entries.forEach { font ->
                        FilterChip(
                            selected = look.font == font,
                            onClick = { AppearanceStore.save(context, look.copy(font = font)) },
                            // Cada opción se muestra con su propia letra para poder compararlas.
                            label = {
                                Text(
                                    font.label,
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
                Text("Tamaño", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.entries.forEach { size ->
                        FilterChip(
                            selected = look.textSize == size,
                            onClick = { AppearanceStore.save(context, look.copy(textSize = size)) },
                            label = { Text(size.label, style = MaterialTheme.typography.titleMedium) },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Letra en negrita", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = look.bold, onCheckedChange = { AppearanceStore.save(context, look.copy(bold = it)) })
                }

                Section("Papel")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Papel nocturno", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Más apagado cuando el móvil está en modo oscuro.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink.pencil,
                        )
                    }
                    Switch(checked = look.nightPaper, onCheckedChange = { AppearanceStore.save(context, look.copy(nightPaper = it)) })
                }

                Section("Recordatorio")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Avisarme cada día", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Solo si queda algún hábito del día sin marcar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink.pencil,
                        )
                    }
                    Switch(
                        checked = reminder.enabled,
                        onCheckedChange = { on ->
                            when {
                                !on -> update(reminder.copy(enabled = false))
                                Reminder.canNotify(context) -> update(reminder.copy(enabled = true))
                                Build.VERSION.SDK_INT >= 33 -> askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                }
                OutlinedButton(onClick = { pickingTime = true }, enabled = reminder.enabled, modifier = Modifier.padding(top = 8.dp)) {
                    Text("A las %02d:%02d".format(reminder.hour, reminder.minute))
                }

                Section("Copia de seguridad")
                Text(
                    "Los datos solo están en este móvil. Guarda una copia de vez en cuando.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                FlowRow(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { exporter.launch("habitos-${LocalDate.now()}.json") }) { Text("Guardar copia") }
                    OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) {
                        Text("Recuperar copia")
                    }
                }

                Section("Autoría")
                Text(
                    "Libreta de hábitos ${BuildConfig.VERSION_NAME} · Mosqueteroweb · Código libre (GPLv3)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.pencil,
                )
                OutlinedButton(onClick = { showAuthorship = true }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Autoría y licencias")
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
            title = { Text("Hora del aviso") },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    update(reminder.copy(hour = state.hour, minute = state.minute))
                    pickingTime = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancelar") } },
        )
    }
    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("¿Recuperar esta copia?") },
            text = { Text("Sustituye todos los hábitos, marcas y notas actuales por los de la copia.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    runCatching { store.importJson(text) }
                        .onSuccess { toast("Copia recuperada") }
                        .onFailure { toast("Ese archivo no es una copia de Hábitos") }
                }) { Text("Recuperar", color = Ink.red) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancelar") } },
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
