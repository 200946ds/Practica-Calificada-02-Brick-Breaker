package com.example.brickbreaker.utils

import android.content.Context
import android.content.SharedPreferences

data class ScoreRecord(
    val score: Int,
    val timestampMillis: Long
)

object HighScoreBoard {

    const val DEFAULT_MAX_ENTRIES = 10

    fun insertRecord(
        existing: List<ScoreRecord>,
        newScore: Int,
        timestampMillis: Long,
        maxEntries: Int = DEFAULT_MAX_ENTRIES
    ): List<ScoreRecord> {
        if (newScore <= 0) {
            return existing
                .sortedWith(compareByDescending<ScoreRecord> { it.score }.thenByDescending { it.timestampMillis })
                .take(maxEntries)
        }
        return (existing + ScoreRecord(newScore, timestampMillis))
            .sortedWith(compareByDescending<ScoreRecord> { it.score }.thenByDescending { it.timestampMillis })
            .take(maxEntries)
    }

    fun serialize(records: List<ScoreRecord>): String {
        return records.joinToString(";") { "${it.score}|${it.timestampMillis}" }
    }

    fun deserialize(raw: String?): List<ScoreRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.trim().split("|")
                val score = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                if (score <= 0) return@mapNotNull null
                val timestamp = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                ScoreRecord(score = score, timestampMillis = timestamp)
            }
            .sortedWith(compareByDescending<ScoreRecord> { it.score }.thenByDescending { it.timestampMillis })
    }
}

class GamePreferences(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isMusicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_MUSIC_ENABLED, value).apply()
        }

    var isSfxEnabled: Boolean
        get() = prefs.getBoolean(KEY_SFX_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SFX_ENABLED, value).apply()
        }

    fun getHighScoreRecords(): List<ScoreRecord> {
        return HighScoreBoard.deserialize(prefs.getString(KEY_HIGH_SCORES, null))
    }

    fun getHighScores(): List<Int> {
        return getHighScoreRecords().map { it.score }
    }

    fun saveScore(score: Int, timestampMillis: Long = System.currentTimeMillis()): List<ScoreRecord> {
        val updated = HighScoreBoard.insertRecord(
            existing = getHighScoreRecords(),
            newScore = score,
            timestampMillis = timestampMillis,
            maxEntries = HighScoreBoard.DEFAULT_MAX_ENTRIES
        )
        prefs.edit()
            .putString(KEY_HIGH_SCORES, HighScoreBoard.serialize(updated))
            .apply()
        return updated
    }

    companion object {
        private const val PREFS_NAME = "brick_breaker_prefs"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_SFX_ENABLED = "sfx_enabled"
        private const val KEY_HIGH_SCORES = "high_score_records"
    }
}
