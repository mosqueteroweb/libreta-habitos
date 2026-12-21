package com.habitos.libreta

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.habitos.libreta.data.Store
import com.habitos.libreta.reminder.Reminder
import com.habitos.libreta.ui.AppearanceStore
import com.habitos.libreta.ui.DataNoticeDialog
import com.habitos.libreta.ui.GridPaper
import com.habitos.libreta.ui.HabitsScreen
import com.habitos.libreta.ui.NotebookTheme
import com.habitos.libreta.ui.SaveWarning
import com.habitos.libreta.ui.SettingsScreen
import com.habitos.libreta.ui.StatsScreen
import com.habitos.libreta.ui.WeekScreen
import java.time.LocalDate

private enum class Screen { Week, Stats, Habits, Settings }

class MainActivity : ComponentActivity() {
    /** La fecha de hoy: se renueva al volver a la app y a medianoche. */
    private var today by mutableStateOf(LocalDate.now())

    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { today = LocalDate.now() }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, dateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        today = LocalDate.now()
    }

    override fun onStop() {
        unregisterReceiver(dateReceiver)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // El papel siempre es claro: iconos de las barras del sistema siempre oscuros, también en modo oscuro.
        val clear = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(clear, clear),
            navigationBarStyle = SystemBarStyle.light(clear, clear),
        )
        Reminder.schedule(this)
        val store = Store.get(this)
        val appearance = AppearanceStore.get(this)
        setContent {
            val look by appearance.collectAsState()
            NotebookTheme(look) {
                val data by store.data.collectAsState()
                var screen by rememberSaveable { mutableStateOf(Screen.Week) }
                // La semana que se estaba viendo, para volver a ella al salir de otra pantalla.
                var viewedWeek by rememberSaveable { mutableStateOf(today) }
                BackHandler(enabled = screen != Screen.Week) { screen = Screen.Week }

                GridPaper(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        val saveFailed by store.saveFailed.collectAsState()
                        if (saveFailed) SaveWarning()
                        when (screen) {
                            Screen.Week -> WeekScreen(
                                store, data, today,
                                initialWeek = viewedWeek,
                                onWeekShown = { viewedWeek = it },
                                onOpenStats = { screen = Screen.Stats },
                                onOpenHabits = { screen = Screen.Habits },
                                onOpenSettings = { screen = Screen.Settings },
                            )
                            Screen.Stats -> StatsScreen(
                                data, today,
                                onOpenWeek = {
                                    viewedWeek = it
                                    screen = Screen.Week
                                },
                            ) { screen = Screen.Week }
                            Screen.Habits -> HabitsScreen(store, data) { screen = Screen.Week }
                            Screen.Settings -> SettingsScreen(store) { screen = Screen.Week }
                        }
                    }
                }
                val notice by store.notice.collectAsState()
                notice?.let { DataNoticeDialog(store, it) }
            }
        }
    }
}
