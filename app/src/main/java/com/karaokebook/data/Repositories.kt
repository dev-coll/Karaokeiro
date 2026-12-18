package com.karaokebook.data

import com.karaokebook.data.db.AppDatabase
import com.karaokebook.data.db.Favorite
import com.karaokebook.data.db.Song
import com.karaokebook.data.db.WishItem
import com.karaokebook.data.db.WishItemWithSong
import com.karaokebook.data.db.WishStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SongRepository(private val db: AppDatabase) {

    fun observeAll(): Flow<List<Song>> = db.songDao().observeAll()

    /**
     * Digits only → number prefix search ("12" finds 12, 120, 1234...).
     * Anything else → full-text search over name, author and beginning, ignoring accents.
     */
    fun search(query: String): Flow<List<Song>> {
        val q = query.trim()
        return when {
            q.isEmpty() -> observeAll()
            q.all(Char::isDigit) -> db.songDao().searchByNumberPrefix(q)
            else -> db.songDao().searchText(toFtsQuery(q))
        }
    }

    companion object {
        /** "roberto carl" → `"roberto*" "carl*"` : every word must match the start of a word. */
        internal fun toFtsQuery(input: String): String =
            input.split(Regex("\\s+"))
                .map { it.replace("\"", "") }
                .filter { it.isNotEmpty() }
                .joinToString(" ") { "\"$it*\"" }
    }
}

class FavoritesRepository(private val db: AppDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    fun observeFavoriteSongs(): Flow<List<Song>> = db.favoriteDao().observeFavoriteSongs()
    fun observeFavoriteNumbers(): Flow<Set<Int>> = db.favoriteDao().observeFavoriteNumbers().map { it.toSet() }
    suspend fun add(songNumber: Int) = db.favoriteDao().add(Favorite(songNumber, clock()))
    suspend fun remove(songNumber: Int) = db.favoriteDao().remove(songNumber)
}

class WishListRepository(private val db: AppDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    fun observeAll(): Flow<List<WishItemWithSong>> = db.wishItemDao().observeAll()

    /** Non-null if the song is already on the list: the UI shows a warning before adding again. */
    suspend fun existingEntry(songNumber: Int): WishItem? = db.wishItemDao().latestForSong(songNumber)

    suspend fun add(songNumber: Int): Long {
        val now = clock()
        return db.wishItemDao().insert(WishItem(songNumber = songNumber, createdAt = now, updatedAt = now))
    }

    /** Any status can move to any other status. */
    suspend fun setStatus(id: Long, status: WishStatus) = db.wishItemDao().updateStatus(id, status, clock())

    suspend fun delete(id: Long) = db.wishItemDao().delete(id)

    /** Puts back an item removed with [delete] (for Undo). */
    suspend fun restore(item: WishItem) = db.wishItemDao().insert(item)

    suspend fun clearSang() = db.wishItemDao().clearSang()
}
