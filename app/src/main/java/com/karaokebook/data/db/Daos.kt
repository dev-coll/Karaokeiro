package com.karaokebook.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    /** Insert-or-update. Never REPLACE: that would delete rows and cascade to favorites/wish items. */
    @Upsert
    suspend fun upsertAll(songs: List<Song>)

    @Query("SELECT number FROM songs")
    suspend fun allNumbers(): List<Int>

    @Query("DELETE FROM songs WHERE number IN (:numbers)")
    suspend fun deleteByNumbers(numbers: List<Int>)

    @Query("SELECT * FROM songs ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Song>>

    /** [ftsQuery] is an FTS4 MATCH expression, e.g. `"evid*"`. */
    @Query(
        """
        SELECT songs.* FROM songs
        JOIN songs_fts ON songs.rowid = songs_fts.rowid
        WHERE songs_fts MATCH :ftsQuery
        ORDER BY songs.name COLLATE NOCASE
        """,
    )
    fun searchText(ftsQuery: String): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE CAST(number AS TEXT) LIKE :prefix || '%' ORDER BY number")
    fun searchByNumberPrefix(prefix: String): Flow<List<Song>>
}

@Dao
interface CatalogMetaDao {
    @Query("SELECT * FROM catalog_meta WHERE id = 0")
    suspend fun get(): CatalogMeta?

    @Upsert
    suspend fun upsert(meta: CatalogMeta)
}

@Dao
interface FavoriteDao {
    @Query(
        """
        SELECT songs.* FROM favorites
        JOIN songs ON songs.number = favorites.songNumber
        ORDER BY favorites.createdAt DESC
        """,
    )
    fun observeFavoriteSongs(): Flow<List<Song>>

    @Query("SELECT songNumber FROM favorites")
    fun observeFavoriteNumbers(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE songNumber = :songNumber")
    suspend fun remove(songNumber: Int)
}

data class WishItemWithSong(
    @Embedded val item: WishItem,
    @Relation(parentColumn = "songNumber", entityColumn = "number")
    val song: Song,
)

@Dao
interface WishItemDao {
    @Transaction
    @Query("SELECT * FROM wish_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WishItemWithSong>>

    /** Most recent entry for a song, used to warn before adding a duplicate. */
    @Query("SELECT * FROM wish_items WHERE songNumber = :songNumber ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestForSong(songNumber: Int): WishItem?

    @Insert
    suspend fun insert(item: WishItem): Long

    @Query("UPDATE wish_items SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: Long, status: WishStatus, now: Long)

    @Query("DELETE FROM wish_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM wish_items WHERE status = 'SANG'")
    suspend fun clearSang()
}
