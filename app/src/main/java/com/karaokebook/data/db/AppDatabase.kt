package com.karaokebook.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Song::class, SongFts::class, Favorite::class, WishItem::class, CatalogMeta::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun catalogMetaDao(): CatalogMetaDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun wishItemDao(): WishItemDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "karaoke.db").build()
    }
}
