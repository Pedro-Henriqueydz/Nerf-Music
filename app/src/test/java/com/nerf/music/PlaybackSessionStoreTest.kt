package com.nerf.music

import android.content.SharedPreferences
import com.nerf.music.data.model.Track
import com.nerf.music.data.repository.PlaybackSessionStore
import com.nerf.music.data.repository.SavedPlaybackSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSessionStoreTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            override fun putString(key: String?, value: String?) = apply { if (key != null) map[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = this
            override fun putInt(key: String?, value: Int) = apply { if (key != null) map[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) map[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) map[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) map[key] = value }
            override fun remove(key: String?) = apply { map.remove(key) }
            override fun clear() = apply { map.clear() }
            override fun commit(): Boolean = true
            override fun apply() {}
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }

    private fun track(i: Int) = Track(id = "t$i", title = "Song $i", artist = "Artist $i")

    @Test
    fun savesAndRestoresSessionCleanly() {
        val store = PlaybackSessionStore(InMemorySharedPreferences())
        val now = 1_700_000_000_000L
        val session = SavedPlaybackSession(
            queue = (1..5).map(::track),
            currentIndex = 2,
            positionMs = 45_000L,
            sourceTitle = "Seu Supermix",
            savedAtMs = now
        )

        store.save(session)
        val restored = store.load(nowMs = now + 60_000L)

        assertNotNull(restored)
        assertEquals(5, restored!!.queue.size)
        assertEquals(2, restored.currentIndex)
        assertEquals("t3", restored.queue[restored.currentIndex].id)
        assertEquals(45_000L, restored.positionMs)
        assertEquals("Seu Supermix", restored.sourceTitle)
    }

    @Test
    fun capsLargeQueueToFortyTracksKeepingCurrentTrackCentered() {
        val store = PlaybackSessionStore(InMemorySharedPreferences())
        val now = 1_700_000_000_000L
        val queue = (0 until 100).map(::track)

        store.save(
            SavedPlaybackSession(
                queue = queue,
                currentIndex = 65,
                positionMs = 12_000L,
                sourceTitle = "Big Queue",
                savedAtMs = now
            )
        )

        val restored = store.load(nowMs = now + 1_000L)
        assertNotNull(restored)
        assertEquals(40, restored!!.queue.size)
        assertEquals("t65", restored.queue[restored.currentIndex].id)
    }

    @Test
    fun expiresSessionOlderThanFourteenDays() {
        val store = PlaybackSessionStore(InMemorySharedPreferences())
        val savedAt = 1_700_000_000_000L

        store.save(
            SavedPlaybackSession(
                queue = listOf(track(1)),
                currentIndex = 0,
                positionMs = 5_000L,
                sourceTitle = "Old",
                savedAtMs = savedAt
            )
        )

        val expired = store.load(nowMs = savedAt + PlaybackSessionStore.SESSION_TTL_MS + 1L)
        assertNull(expired)
    }
}
