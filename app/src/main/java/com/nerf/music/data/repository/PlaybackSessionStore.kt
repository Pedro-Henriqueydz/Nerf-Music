package com.nerf.music.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.nerf.music.data.model.Track
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedPlaybackSession(
    val queue: List<Track>,
    val currentIndex: Int,
    val positionMs: Long,
    val sourceTitle: String? = null,
    val savedAtMs: Long
)

/**
 * Persiste a última fila e posição de reprodução para permitir "Continuar ouvindo"
 * mesmo após fechar o aplicativo, de forma análoga ao YouTube Music.
 */
class PlaybackSessionStore(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    companion object {
        private const val TAG = "PlaybackSessionStore"
        private const val PREFS_NAME = "nerf_playback_session_prefs"
        private const val KEY_SESSION_JSON = "last_playback_session_json"
        internal const val MAX_PERSISTED_QUEUE_SIZE = 40
        internal const val SESSION_TTL_MS = 14L * 24L * 60L * 60L * 1000L // 14 dias

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        /**
         * Recorta a fila para no máximo [maxSize] faixas mantendo [currentIndex] centralizado,
         * e retorna o par (filaRecortada, novoIndice).
         */
        internal fun windowQueue(
            queue: List<Track>,
            currentIndex: Int,
            maxSize: Int = MAX_PERSISTED_QUEUE_SIZE
        ): Pair<List<Track>, Int> {
            if (queue.isEmpty()) return emptyList<Track>() to -1
            val safeIndex = currentIndex.coerceIn(0, queue.lastIndex)
            if (queue.size <= maxSize) return queue to safeIndex

            val half = maxSize / 2
            var start = (safeIndex - half).coerceAtLeast(0)
            var end = start + maxSize
            if (end > queue.size) {
                end = queue.size
                start = (end - maxSize).coerceAtLeast(0)
            }
            return queue.subList(start, end) to (safeIndex - start)
        }
    }

    fun save(session: SavedPlaybackSession) {
        if (session.queue.isEmpty()) {
            clear()
            return
        }
        val (windowedQueue, windowedIndex) = windowQueue(session.queue, session.currentIndex)
        if (windowedQueue.isEmpty() || windowedIndex !in windowedQueue.indices) {
            clear()
            return
        }
        val payload = session.copy(
            queue = windowedQueue,
            currentIndex = windowedIndex,
            positionMs = session.positionMs.coerceAtLeast(0L)
        )
        try {
            prefs.edit()
                .putString(KEY_SESSION_JSON, json.encodeToString(payload))
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao salvar sessão de reprodução: ${e.message}")
        }
    }

    fun load(nowMs: Long = System.currentTimeMillis()): SavedPlaybackSession? {
        val raw = prefs.getString(KEY_SESSION_JSON, null) ?: return null
        if (raw.isBlank()) return null
        return try {
            val session = json.decodeFromString<SavedPlaybackSession>(raw)
            if (session.queue.isEmpty() || session.currentIndex !in session.queue.indices) {
                return null
            }
            if (session.savedAtMs <= 0L || (nowMs - session.savedAtMs) > SESSION_TTL_MS) {
                clear()
                return null
            }
            session.copy(positionMs = session.positionMs.coerceAtLeast(0L))
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao restaurar sessão de reprodução: ${e.message}")
            null
        }
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSION_JSON).apply()
    }
}
