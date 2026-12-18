package com.karaokebook.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/** A song from the bundled catalog. Read-only for users; `number` is the karaoke number. */
@Entity(tableName = "songs")
data class Song(
    @PrimaryKey val number: Int,
    val name: String,
    /** Empty when unknown. */
    val author: String,
    /** First words of the lyrics; may be empty. */
    val beginning: String,
)

/** Full-text index over [Song], kept in sync by Room triggers. unicode61 ignores accents. */
@Fts4(contentEntity = Song::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "songs_fts")
data class SongFts(
    val name: String,
    val author: String,
    val beginning: String,
)

@Entity(
    tableName = "favorites",
    foreignKeys = [
        ForeignKey(
            entity = Song::class,
            parentColumns = ["number"],
            childColumns = ["songNumber"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class Favorite(
    @PrimaryKey val songNumber: Int,
    val createdAt: Long,
)

enum class WishStatus { CANDIDATE, PENDING, SANG }

/** A wish list entry. The same song may appear more than once. */
@Entity(
    tableName = "wish_items",
    foreignKeys = [
        ForeignKey(
            entity = Song::class,
            parentColumns = ["number"],
            childColumns = ["songNumber"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songNumber")],
)
data class WishItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songNumber: Int,
    val status: WishStatus = WishStatus.CANDIDATE,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Remembers which version of songs.csv is loaded, so it is only reloaded when the file changes. */
@Entity(tableName = "catalog_meta")
data class CatalogMeta(
    @PrimaryKey val id: Int = 0,
    val csvHash: String,
    val songCount: Int,
    val loadedAt: Long,
)
