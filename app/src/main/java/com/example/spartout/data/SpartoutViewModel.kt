package com.example.spartout.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.spartout.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class SpartoutViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SpartoutDatabase(application)
    private val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    init {
        reload()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun saveExercise(
        id: Long?,
        name: String,
        type: MeasureType,
        color: Long,
        dailyGoal: Int?,
        archived: Boolean = false,
    ) = write { db.saveExercise(id, name.trim(), type, color, dailyGoal, archived) }

    fun setArchived(exercise: Exercise, archived: Boolean) = write {
        db.saveExercise(
            exercise.id, exercise.name, exercise.type, exercise.color, exercise.dailyGoal, archived
        )
    }

    fun deleteExercise(id: Long) = write { db.deleteExercise(id) }

    fun addSet(exerciseId: Long, value: Int) = write {
        db.addSet(exerciseId, value, System.currentTimeMillis(), LocalDate.now())
    }

    fun updateSet(id: Long, value: Int) = write { db.updateSetValue(id, value) }

    fun deleteSet(id: Long) = write { db.deleteSet(id) }

    fun saveNote(day: LocalDate, note: String) = write { db.saveNote(day, note) }

    private fun write(block: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { block() }
            reload()
        }
    }

    private fun reload() {
        viewModelScope.launch {
            _data.value = withContext(Dispatchers.IO) {
                AppData(db.loadExercises(), db.loadSets(), db.loadNotes())
            }
            _loaded.value = true
        }
    }

    override fun onCleared() {
        db.close()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
    }
}
