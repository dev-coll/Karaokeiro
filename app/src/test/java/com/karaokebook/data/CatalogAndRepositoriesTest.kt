package com.karaokebook.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.karaokebook.data.catalog.CatalogLoader
import com.karaokebook.data.db.AppDatabase
import com.karaokebook.data.db.WishStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CatalogAndRepositoriesTest {

    private lateinit var db: AppDatabase
    private var csv = ""
    private lateinit var loader: CatalogLoader
    private lateinit var songs: SongRepository
    private lateinit var favorites: FavoritesRepository
    private lateinit var wishList: WishListRepository

    private val header = "number,name,author,beginning"
    private val v1 = """
        $header
        1001,Evidências,Chitãozinho & Xororó,Quando eu digo que deixei de te amar
        1002,Detalhes,Roberto Carlos,Não adianta nem tentar me esquecer
        2050,"Hello, Goodbye",The Beatles,You say yes I say no
    """.trimIndent()

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        loader = CatalogLoader(db, readCsv = { csv.toByteArray() })
        songs = SongRepository(db)
        favorites = FavoritesRepository(db)
        wishList = WishListRepository(db)
    }

    @After fun tearDown() = db.close()

    @Test fun `first launch loads every song`() = runTest {
        csv = v1
        assertEquals(CatalogLoader.State.Ready(3), loader.ensureLoaded())
        assertEquals(listOf("Detalhes", "Evidências", "Hello, Goodbye"), songs.observeAll().first().map { it.name })
    }

    @Test fun `same csv is not reloaded`() = runTest {
        csv = v1
        loader.ensureLoaded()
        val loadedAt = db.catalogMetaDao().get()!!.loadedAt
        assertEquals(CatalogLoader.State.Ready(3), loader.ensureLoaded())
        assertEquals(loadedAt, db.catalogMetaDao().get()!!.loadedAt)
    }

    @Test fun `updated csv keeps favorites and wish items, removes dropped songs`() = runTest {
        csv = v1
        loader.ensureLoaded()
        favorites.add(1001)
        favorites.add(2050)
        wishList.add(1001)
        wishList.add(2050)

        // 1001 renamed, 2050 removed, 3000 added
        csv = "$header\n1001,Evidências (Ao Vivo),Chitãozinho & Xororó,Quando eu digo\n1002,Detalhes,Roberto Carlos,\n3000,New Song,New Artist,\n"
        assertEquals(CatalogLoader.State.Ready(3), loader.ensureLoaded())

        assertEquals(listOf(1001), favorites.observeFavoriteSongs().first().map { it.number })
        val wish = wishList.observeAll().first()
        assertEquals(listOf(1001), wish.map { it.song.number })
        assertEquals("Evidências (Ao Vivo)", wish.single().song.name)
    }

    @Test fun `invalid csv fails and keeps the previous catalog`() = runTest {
        csv = v1
        loader.ensureLoaded()
        csv = "number,name,beginning\n1,A,B\n"
        val state = assertIs<CatalogLoader.State.Failed>(loader.ensureLoaded())
        assertTrue("number,name,author,beginning" in state.message)
        assertEquals(3, songs.observeAll().first().size)
    }

    @Test fun `search by number prefix`() = runTest {
        csv = v1
        loader.ensureLoaded()
        assertEquals(listOf(1001, 1002), songs.search("100").first().map { it.number })
        assertEquals(listOf(2050), songs.search("2050").first().map { it.number })
    }

    @Test fun `search text matches name, author and beginning, ignoring accents and case`() = runTest {
        csv = v1
        loader.ensureLoaded()
        assertEquals(listOf(1001), songs.search("evidencias").first().map { it.number })
        assertEquals(listOf(1002), songs.search("roberto carl").first().map { it.number })
        assertEquals(listOf(1002), songs.search("nao adianta").first().map { it.number })
        assertEquals(listOf(2050), songs.search("BEATLES").first().map { it.number })
        assertEquals(emptyList(), songs.search("zzz").first())
    }

    @Test fun `search survives quotes and symbols in the query`() = runTest {
        csv = v1
        loader.ensureLoaded()
        assertEquals(listOf(2050), songs.search("\"hello").first().map { it.number })
        songs.search("& * - :").first() // must not throw
    }

    @Test fun `wish list allows duplicates and any status change`() = runTest {
        csv = v1
        loader.ensureLoaded()
        assertNull(wishList.existingEntry(1002))
        val first = wishList.add(1002)
        assertNotNull(wishList.existingEntry(1002))
        wishList.add(1002)
        assertEquals(2, wishList.observeAll().first().size)

        wishList.setStatus(first, WishStatus.SANG)
        wishList.setStatus(first, WishStatus.CANDIDATE) // going back is allowed
        wishList.setStatus(first, WishStatus.SANG)
        wishList.clearSang()
        assertEquals(listOf(WishStatus.CANDIDATE), wishList.observeAll().first().map { it.item.status })
    }

    @Test fun `delete and undo restores the same wish item`() = runTest {
        csv = v1
        loader.ensureLoaded()
        val id = wishList.add(1001)
        wishList.setStatus(id, WishStatus.PENDING)
        val item = wishList.observeAll().first().single().item
        wishList.delete(id)
        assertTrue(wishList.observeAll().first().isEmpty())
        wishList.restore(item)
        assertEquals(item, wishList.observeAll().first().single().item)
    }

    @Test fun `favorites are independent from the wish list`() = runTest {
        csv = v1
        loader.ensureLoaded()
        favorites.add(1001)
        favorites.add(1001) // idempotent
        assertEquals(setOf(1001), favorites.observeFavoriteNumbers().first())
        assertTrue(wishList.observeAll().first().isEmpty())
        favorites.remove(1001)
        assertTrue(favorites.observeFavoriteNumbers().first().isEmpty())
    }
}
