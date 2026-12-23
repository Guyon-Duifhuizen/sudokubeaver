package com.sudokubeaver.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sudokubeaver.domain.model.AppSettings
import com.sudokubeaver.domain.model.SavedGame
import com.sudokubeaver.domain.model.Technique
import com.sudokubeaver.domain.model.TechniqueStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.sudokuDataStore: DataStore<Preferences> by preferencesDataStore(name = "sudokubeaver_store")

class SudokuRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SAVED_GAMES = stringPreferencesKey("saved_games_v1")
        val PRACTICE_STATS = stringPreferencesKey("practice_stats_v1")
        val SETTINGS = stringPreferencesKey("app_settings_v1")
    }

    val savedGames: Flow<List<SavedGame>> = context.sudokuDataStore.data.map { prefs ->
        val raw = prefs[Keys.SAVED_GAMES] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<SavedGame>>(raw) }.getOrDefault(emptyList())
            .sortedByDescending { it.lastPlayedEpochMs }
    }

    val practiceStats: Flow<Map<Technique, TechniqueStats>> = context.sudokuDataStore.data.map { prefs ->
        val raw = prefs[Keys.PRACTICE_STATS]
        val list = if (raw != null) {
            runCatching { json.decodeFromString<List<TechniqueStats>>(raw) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val byTech = list.associateBy { it.technique }
        Technique.ALL_IN_ORDER.associateWith { tech ->
            byTech[tech] ?: TechniqueStats(technique = tech)
        }
    }

    val settings: Flow<AppSettings> = context.sudokuDataStore.data.map { prefs ->
        val raw = prefs[Keys.SETTINGS] ?: return@map AppSettings()
        runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    suspend fun upsertGame(game: SavedGame) {
        context.sudokuDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_GAMES]
                ?.let { runCatching { json.decodeFromString<List<SavedGame>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val idx = current.indexOfFirst { it.id == game.id }
            if (idx >= 0) current[idx] = game else current.add(0, game)
            // Keep up to 24 saved games to keep storage lean
            val trimmed = current.sortedByDescending { it.lastPlayedEpochMs }.take(24)
            prefs[Keys.SAVED_GAMES] = json.encodeToString(trimmed)
        }
    }

    suspend fun deleteGame(gameId: String) {
        context.sudokuDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_GAMES]
                ?.let { runCatching { json.decodeFromString<List<SavedGame>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.id == gameId }
            prefs[Keys.SAVED_GAMES] = json.encodeToString(current)
        }
    }

    suspend fun recordDrillResult(technique: Technique, success: Boolean) {
        context.sudokuDataStore.edit { prefs ->
            val current = prefs[Keys.PRACTICE_STATS]
                ?.let { runCatching { json.decodeFromString<List<TechniqueStats>>(it) }.getOrNull() }
                .orEmpty()
                .associateBy { it.technique }
                .toMutableMap()

            val prev = current[technique] ?: TechniqueStats(technique = technique)
            val nextStreak = if (success) prev.currentStreak + 1 else 0
            val updated = prev.copy(
                attempts = prev.attempts + 1,
                successes = prev.successes + if (success) 1 else 0,
                currentStreak = nextStreak,
                bestStreak = maxOf(prev.bestStreak, nextStreak),
                lastPracticedEpochMs = System.currentTimeMillis()
            )
            current[technique] = updated
            prefs[Keys.PRACTICE_STATS] = json.encodeToString(current.values.toList())
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.sudokuDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]
                ?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() }
                ?: AppSettings()
            prefs[Keys.SETTINGS] = json.encodeToString(transform(current))
        }
    }

    companion object {
        /**
         * Spaced-review recommender: prioritizes practiced techniques with low accuracy or
         * stale review dates, or introduces the next unpracticed technique in progression order.
         */
        fun recommendNextTechnique(statsMap: Map<Technique, TechniqueStats>, nowMs: Long = System.currentTimeMillis()): Technique {
            val all = Technique.ALL_IN_ORDER
            val practiced = all.mapNotNull { statsMap[it] }.filter { it.attempts > 0 }
            // Check if any practiced technique needs spaced review (low accuracy or overdue)
            val due = practiced.maxByOrNull { s ->
                val hoursSince = ((nowMs - s.lastPracticedEpochMs).coerceAtLeast(0L) / 3_600_000f)
                val decayPenalty = (hoursSince / 24f).coerceAtMost(3f) * 0.35f
                val weaknessPenalty = (1f - s.accuracy) * 1.2f
                val streakPenalty = if (s.currentStreak == 0) 0.5f else 0f
                decayPenalty + weaknessPenalty + streakPenalty
            }
            if (due != null && (due.accuracy < 0.8f || (nowMs - due.lastPracticedEpochMs) > 48L * 3_600_000L)) {
                return due.technique
            }
            // Otherwise introduce the next unpracticed technique in learning order (starting from Pointing for intermediate or Full House if brand new)
            val firstUnpracticed = all.firstOrNull { (statsMap[it]?.attempts ?: 0) == 0 }
            return firstUnpracticed ?: due?.technique ?: Technique.POINTING_PAIR_TRIPLE
        }
    }
}
