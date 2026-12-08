package com.example.spartout.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.spartout.data.AppData
import com.example.spartout.data.SpartoutViewModel
import com.example.spartout.ui.components.ExerciseEditorDialog
import com.example.spartout.ui.components.LogSetSheet
import com.example.spartout.ui.screens.DayDetailScreen
import com.example.spartout.ui.screens.ExercisesScreen
import com.example.spartout.ui.screens.HistoryScreen
import com.example.spartout.ui.screens.ProgressScreen
import com.example.spartout.ui.screens.SettingsScreen
import com.example.spartout.ui.screens.TodayScreen
import com.example.spartout.ui.theme.ExerciseColors
import com.example.spartout.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Screens, stored as strings so the back stack survives rotation. */
private sealed interface Route {
    data object Today : Route
    data object History : Route
    data object Exercises : Route
    data object Settings : Route
    data class Day(val day: LocalDate) : Route
    data class Progress(val exerciseId: Long) : Route

    fun encode(): String = when (this) {
        Today -> "today"
        History -> "history"
        Exercises -> "exercises"
        Settings -> "settings"
        is Day -> "day:${day.toEpochDay()}"
        is Progress -> "progress:$exerciseId"
    }

    companion object {
        fun decode(s: String): Route = when {
            s.startsWith("day:") -> Day(LocalDate.ofEpochDay(s.removePrefix("day:").toLong()))
            s.startsWith("progress:") -> Progress(s.removePrefix("progress:").toLong())
            s == "history" -> History
            s == "exercises" -> Exercises
            s == "settings" -> Settings
            else -> Today
        }
    }
}

private data class Tab(val route: Route, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Route.Today, "Today", Icons.Filled.Home),
    Tab(Route.History, "History", Icons.Filled.DateRange),
    Tab(Route.Exercises, "Exercises", Icons.AutoMirrored.Filled.List),
    Tab(Route.Settings, "Settings", Icons.Filled.Settings),
)

/** Sentinel for "creating a new exercise" in the editor state. */
private const val NEW_EXERCISE = -1L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpartoutApp(
    viewModel: SpartoutViewModel,
    data: AppData,
    themeMode: ThemeMode,
) {
    var stack by rememberSaveable { mutableStateOf(listOf("today")) }
    val route = Route.decode(stack.last())
    fun push(r: Route) { stack = stack + r.encode() }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun selectTab(r: Route) { stack = listOf(r.encode()) }

    // Re-check the date every minute so "today" rolls over at midnight
    val today by produceState(LocalDate.now()) {
        while (true) {
            delay(60_000)
            value = LocalDate.now()
        }
    }

    var logSheetFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var showLogSheet by rememberSaveable { mutableStateOf(false) }
    var editorFor by rememberSaveable { mutableStateOf<Long?>(null) }

    val activeExercises = data.exercises.filter { !it.archived }
    fun openLog(exerciseId: Long?) {
        if (activeExercises.isEmpty()) {
            editorFor = NEW_EXERCISE
        } else {
            logSheetFor = exerciseId
            showLogSheet = true
        }
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    // A deleted exercise's progress screen has nothing to show
    if (route is Route.Progress && data.exercisesById[route.exerciseId] == null && data.exercises.isNotEmpty()) {
        LaunchedEffect(route) { pop() }
    }

    val isTab = tabs.any { it.route == route }

    Scaffold(
        topBar = {
            if (!isTab) {
                TopAppBar(
                    title = {
                        Text(
                            when (route) {
                                is Route.Day -> when (route.day) {
                                    today -> "Today"
                                    today.minusDays(1) -> "Yesterday"
                                    else -> route.day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
                                }
                                is Route.Progress -> data.exercisesById[route.exerciseId]?.name.orEmpty()
                                else -> ""
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            }
        },
        bottomBar = {
            if (isTab) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { selectTab(tab.route) },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            when (route) {
                Route.Today -> if (activeExercises.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        onClick = { openLog(null) },
                        icon = { Icon(Icons.Filled.Add, null) },
                        text = { Text("Log a set", fontWeight = FontWeight.Bold) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Route.Exercises -> ExtendedFloatingActionButton(
                    onClick = { editorFor = NEW_EXERCISE },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text("New exercise", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
                else -> Unit
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            when (route) {
                Route.Today -> TodayScreen(
                    data = data,
                    today = today,
                    contentPadding = padding,
                    onLog = ::openLog,
                    onCreateExercise = { editorFor = NEW_EXERCISE },
                )
                Route.History -> HistoryScreen(
                    data = data,
                    today = today,
                    contentPadding = padding,
                    onOpenDay = { push(Route.Day(it)) },
                )
                Route.Exercises -> ExercisesScreen(
                    data = data,
                    contentPadding = padding,
                    onOpen = { push(Route.Progress(it.id)) },
                    onCreate = { editorFor = NEW_EXERCISE },
                )
                Route.Settings -> SettingsScreen(
                    themeMode = themeMode,
                    contentPadding = padding,
                    onThemeMode = viewModel::setThemeMode,
                )
                is Route.Day -> DayDetailScreen(
                    data = data,
                    day = route.day,
                    contentPadding = padding,
                    onUpdateSet = viewModel::updateSet,
                    onDeleteSet = viewModel::deleteSet,
                    onSaveNote = { viewModel.saveNote(route.day, it) },
                )
                is Route.Progress -> data.exercisesById[route.exerciseId]?.let { exercise ->
                    ProgressScreen(
                        data = data,
                        exercise = exercise,
                        today = today,
                        contentPadding = padding,
                        onEdit = { editorFor = exercise.id },
                        onArchive = { viewModel.setArchived(exercise, it) },
                        onDelete = {
                            pop()
                            viewModel.deleteExercise(exercise.id)
                        },
                    )
                } ?: Box(Modifier.padding(padding))
            }
        }
    }

    if (showLogSheet && activeExercises.isNotEmpty()) {
        LogSetSheet(
            exercises = activeExercises,
            initialExerciseId = logSheetFor,
            onDismiss = { showLogSheet = false },
            onSave = { id, value ->
                viewModel.addSet(id, value)
                showLogSheet = false
            },
        )
    }

    editorFor?.let { target ->
        val existing = data.exercisesById[target]
        ExerciseEditorDialog(
            existing = existing,
            takenNames = data.exercises.filter { it.id != existing?.id }.map { it.name.lowercase() }.toSet(),
            defaultColor = ExerciseColors[data.exercises.size % ExerciseColors.size],
            onDismiss = { editorFor = null },
            onSave = { name, type, color, goal ->
                viewModel.saveExercise(existing?.id, name, type, color, goal, existing?.archived ?: false)
                editorFor = null
            },
        )
    }
}
