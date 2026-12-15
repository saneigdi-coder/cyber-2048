package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AnimationSpeed
import com.example.game.GameSettings
import com.example.game.GameSnapshot
import com.example.game.TileSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cyber2048DataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cyber_2048_prefs"
)

data class PersistedGameSession(
    val current: GameSnapshot,
    val undoStack: List<GameSnapshot>,
)

data class PersistedAppState(
    val bestScore: Int,
    val settings: GameSettings,
    val session: PersistedGameSession?,
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val SAVED_SESSION = stringPreferencesKey("saved_session_v1")
    }

    val stateFlow: Flow<PersistedAppState> = context.cyber2048DataStore.data.map { prefs ->
        val bestScore = prefs[Keys.BEST_SCORE] ?: 0
        val soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        val vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true
        val speedName = prefs[Keys.ANIMATION_SPEED] ?: AnimationSpeed.STANDARD.name
        val animationSpeed = AnimationSpeed.entries.firstOrNull { it.name == speedName }
            ?: AnimationSpeed.STANDARD
        val session = prefs[Keys.SAVED_SESSION]?.let(::decodeSession)

        PersistedAppState(
            bestScore = bestScore,
            settings = GameSettings(
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                animationSpeed = animationSpeed,
            ),
            session = session,
        )
    }

    suspend fun loadInitialState(): PersistedAppState = stateFlow.first()

    suspend fun saveGameState(
        bestScore: Int,
        session: PersistedGameSession,
    ) {
        context.cyber2048DataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_SCORE] ?: 0
            if (bestScore > currentBest) {
                prefs[Keys.BEST_SCORE] = bestScore
            }
            prefs[Keys.SAVED_SESSION] = encodeSession(session)
        }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.cyber2048DataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.ANIMATION_SPEED] = settings.animationSpeed.name
        }
    }

    companion object {
        // Pure Kotlin compact serialization: current_snapshot\nundo_1\nundo_2...
        // Snapshot format: score|hasWon|keepPlaying|id:value:row:col,id:value:row:col...
        internal fun encodeSession(session: PersistedGameSession): String {
            return buildString {
                append(encodeSnapshot(session.current))
                session.undoStack.forEach { snap ->
                    append('\n')
                    append(encodeSnapshot(snap))
                }
            }
        }

        internal fun decodeSession(raw: String): PersistedGameSession? {
            return runCatching {
                if (raw.isBlank()) return null
                val lines = raw.split('\n').filter { it.isNotBlank() }
                if (lines.isEmpty()) return null
                val current = decodeSnapshot(lines.first()) ?: return null
                if (current.tiles.isEmpty()) return null
                val undoList = lines.drop(1).mapNotNull(::decodeSnapshot)
                PersistedGameSession(current = current, undoStack = undoList)
            }.getOrNull()
        }

        private fun encodeSnapshot(snapshot: GameSnapshot): String {
            val tilesPart = snapshot.tiles.joinToString(",") { t ->
                "${t.id}:${t.value}:${t.row}:${t.col}"
            }
            return "${snapshot.score}|${snapshot.hasWon}|${snapshot.keepPlayingAfterWin}|$tilesPart"
        }

        private fun decodeSnapshot(line: String): GameSnapshot? {
            val parts = line.split('|')
            if (parts.size != 4) return null
            val score = parts[0].toIntOrNull() ?: return null
            val hasWon = parts[1].toBooleanStrictOrNull() ?: return null
            val keepPlaying = parts[2].toBooleanStrictOrNull() ?: return null
            val tilesRaw = parts[3]
            if (tilesRaw.isBlank()) return null

            val tiles = tilesRaw.split(',').mapNotNull { entry ->
                val fields = entry.split(':')
                if (fields.size != 4) return@mapNotNull null
                val id = fields[0].toLongOrNull() ?: return@mapNotNull null
                val value = fields[1].toIntOrNull() ?: return@mapNotNull null
                val row = fields[2].toIntOrNull() ?: return@mapNotNull null
                val col = fields[3].toIntOrNull() ?: return@mapNotNull null
                if (row !in 0..3 || col !in 0..3 || value <= 0) return@mapNotNull null
                TileSnapshot(id = id, value = value, row = row, col = col)
            }
            if (tiles.isEmpty()) return null

            return GameSnapshot(
                tiles = tiles,
                score = score,
                hasWon = hasWon,
                keepPlayingAfterWin = keepPlaying,
            )
        }
    }
}
