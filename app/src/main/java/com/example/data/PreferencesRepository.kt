package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fury_clash_prefs")

data class PlayerStats(
    val soundEnabled: Boolean = true,
    val difficulty: Difficulty = Difficulty.FIGHTER,
    val bestCombo: Int = 0,
    val totalWins: Int = 0,
    val winStreak: Int = 0,
)

class PreferencesRepository(private val context: Context) {
    private val keySoundEnabled = booleanPreferencesKey("sound_enabled")
    private val keyDifficulty = stringPreferencesKey("difficulty")
    private val keyBestCombo = intPreferencesKey("best_combo")
    private val keyTotalWins = intPreferencesKey("total_wins")
    private val keyWinStreak = intPreferencesKey("win_streak")

    val statsFlow: Flow<PlayerStats> = context.dataStore.data.map { prefs ->
        val diffName = prefs[keyDifficulty] ?: Difficulty.FIGHTER.name
        val diff = runCatching { Difficulty.valueOf(diffName) }.getOrDefault(Difficulty.FIGHTER)
        PlayerStats(
            soundEnabled = prefs[keySoundEnabled] ?: true,
            difficulty = diff,
            bestCombo = prefs[keyBestCombo] ?: 0,
            totalWins = prefs[keyTotalWins] ?: 0,
            winStreak = prefs[keyWinStreak] ?: 0,
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keySoundEnabled] = enabled }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.dataStore.edit { it[keyDifficulty] = difficulty.name }
    }

    suspend fun recordBestCombo(combo: Int) {
        if (combo <= 0) return
        context.dataStore.edit { prefs ->
            val current = prefs[keyBestCombo] ?: 0
            if (combo > current) {
                prefs[keyBestCombo] = combo
            }
        }
    }

    suspend fun recordMatchResult(playerWon: Boolean) {
        context.dataStore.edit { prefs ->
            if (playerWon) {
                prefs[keyTotalWins] = (prefs[keyTotalWins] ?: 0) + 1
                prefs[keyWinStreak] = (prefs[keyWinStreak] ?: 0) + 1
            } else {
                prefs[keyWinStreak] = 0
            }
        }
    }
}
