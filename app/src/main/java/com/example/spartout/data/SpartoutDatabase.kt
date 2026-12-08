package com.example.spartout.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/** On-device SQLite storage. Nothing ever leaves the phone. */
class SpartoutDatabase(context: Context) :
    SQLiteOpenHelper(context, "spartout.db", null, VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE exercises (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                color INTEGER NOT NULL,
                daily_goal INTEGER,
                archived INTEGER NOT NULL DEFAULT 0
            )
            """
        )
        db.execSQL(
            """
            CREATE TABLE sets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                exercise_id INTEGER NOT NULL REFERENCES exercises(id) ON DELETE CASCADE,
                value INTEGER NOT NULL,
                timestamp INTEGER NOT NULL,
                day INTEGER NOT NULL
            )
            """
        )
        db.execSQL("CREATE INDEX idx_sets_day ON sets(day)")
        db.execSQL("CREATE INDEX idx_sets_exercise ON sets(exercise_id)")
        db.execSQL("CREATE TABLE day_notes (day INTEGER PRIMARY KEY, note TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // First version; future migrations go here. Never drop user data.
    }

    fun loadExercises(): List<Exercise> = readableDatabase.query(
        "exercises", null, null, null, null, null, "name COLLATE NOCASE"
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(
                    Exercise(
                        id = c.getLong(0),
                        name = c.getString(1),
                        type = MeasureType.valueOf(c.getString(2)),
                        color = c.getLong(3),
                        dailyGoal = if (c.isNull(4)) null else c.getInt(4),
                        archived = c.getInt(5) != 0,
                    )
                )
            }
        }
    }

    fun loadSets(): List<WorkoutSet> = readableDatabase.query(
        "sets", arrayOf("id", "exercise_id", "value", "timestamp", "day"),
        null, null, null, null, "timestamp"
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(
                    WorkoutSet(
                        id = c.getLong(0),
                        exerciseId = c.getLong(1),
                        value = c.getInt(2),
                        timestamp = c.getLong(3),
                        day = LocalDate.ofEpochDay(c.getLong(4)),
                    )
                )
            }
        }
    }

    fun loadNotes(): Map<LocalDate, String> =
        readableDatabase.query("day_notes", null, null, null, null, null, null).use { c ->
            buildMap {
                while (c.moveToNext()) put(LocalDate.ofEpochDay(c.getLong(0)), c.getString(1))
            }
        }

    fun saveExercise(
        id: Long?,
        name: String,
        type: MeasureType,
        color: Long,
        dailyGoal: Int?,
        archived: Boolean,
    ) {
        val values = ContentValues().apply {
            put("name", name)
            put("type", type.name)
            put("color", color)
            if (dailyGoal == null) putNull("daily_goal") else put("daily_goal", dailyGoal)
            put("archived", if (archived) 1 else 0)
        }
        if (id == null) {
            writableDatabase.insert("exercises", null, values)
        } else {
            writableDatabase.update("exercises", values, "id = ?", arrayOf(id.toString()))
        }
    }

    fun deleteExercise(id: Long) {
        writableDatabase.delete("exercises", "id = ?", arrayOf(id.toString()))
    }

    fun addSet(exerciseId: Long, value: Int, timestamp: Long, day: LocalDate) {
        val values = ContentValues().apply {
            put("exercise_id", exerciseId)
            put("value", value)
            put("timestamp", timestamp)
            put("day", day.toEpochDay())
        }
        writableDatabase.insert("sets", null, values)
    }

    fun updateSetValue(id: Long, value: Int) {
        val values = ContentValues().apply { put("value", value) }
        writableDatabase.update("sets", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteSet(id: Long) {
        writableDatabase.delete("sets", "id = ?", arrayOf(id.toString()))
    }

    fun saveNote(day: LocalDate, note: String) {
        if (note.isBlank()) {
            writableDatabase.delete("day_notes", "day = ?", arrayOf(day.toEpochDay().toString()))
        } else {
            val values = ContentValues().apply {
                put("day", day.toEpochDay())
                put("note", note.trim())
            }
            writableDatabase.insertWithOnConflict(
                "day_notes", null, values, SQLiteDatabase.CONFLICT_REPLACE
            )
        }
    }

    private companion object {
        const val VERSION = 1
    }
}
