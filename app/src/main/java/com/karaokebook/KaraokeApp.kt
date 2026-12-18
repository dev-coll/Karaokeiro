package com.karaokebook

import android.app.Application
import com.karaokebook.data.FavoritesRepository
import com.karaokebook.data.SongRepository
import com.karaokebook.data.WishListRepository
import com.karaokebook.data.catalog.CatalogLoader
import com.karaokebook.data.db.AppDatabase

/** Simple manual dependency container; can be swapped for Hilt later if the app grows. */
class AppContainer(app: Application) {
    val database: AppDatabase by lazy { AppDatabase.create(app) }
    val catalogLoader by lazy { CatalogLoader(database, readCsv = {
            app.assets.open(CatalogLoader.ASSET_NAME).use { it.readBytes() }
        }) }
    val songs by lazy { SongRepository(database) }
    val favorites by lazy { FavoritesRepository(database) }
    val wishList by lazy { WishListRepository(database) }
}

class KaraokeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
