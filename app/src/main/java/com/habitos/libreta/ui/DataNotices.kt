package com.habitos.libreta.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habitos.libreta.data.DataNotice
import com.habitos.libreta.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Franja de aviso mientras no se puede guardar. Se va sola en cuanto se consigue. */
@Composable
fun SaveWarning() {
    Text(
        LocalStrings.current.saveFailed,
        style = MaterialTheme.typography.bodyMedium,
        color = Ink.black,
        modifier = Modifier
            .fillMaxWidth()
            .background(Ink.markerOrange)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Explica qué ha pasado cuando el archivo de datos apareció dañado. */
@Composable
fun DataNoticeDialog(store: Store, notice: DataNotice) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
                        store.damagedFile()!!.inputStream().use { it.copyTo(out) }
                    }
                }.isSuccess
            }
            Toast.makeText(context, if (saved) s.copySaved else s.copyNotSaved, Toast.LENGTH_LONG).show()
        }
    }
    AlertDialog(
        // Solo se cierra con el botón, para que no desaparezca sin leerlo.
        onDismissRequest = {},
        title = { Text(s.damagedTitle) },
        text = {
            Text(
                when (notice) {
                    is DataNotice.Recovered -> s.damagedRecovered(notice.day)
                    DataNotice.Lost -> s.damagedLost
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = { TextButton(onClick = store::dismissNotice) { Text(s.understood) } },
        dismissButton = if (notice == DataNotice.Lost) {
            { TextButton(onClick = { saver.launch("habitos-danado.json") }) { Text(s.saveDamaged) } }
        } else {
            null
        },
    )
}
