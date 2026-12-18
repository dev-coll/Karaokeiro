package com.karaokebook.data.catalog

import androidx.room.withTransaction
import com.karaokebook.csv.SongCsvParser
import com.karaokebook.data.db.AppDatabase
import com.karaokebook.data.db.CatalogMeta
import com.karaokebook.data.db.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Loads the bundled `assets/songs.csv` into the database.
 *
 * - First launch: imports every song.
 * - App update with a changed CSV (different SHA-256): updates songs by number, so favorites and
 *   wish items survive. Songs whose number is no longer in the CSV are removed, together with
 *   their favorites and wish items (FK cascade).
 * - Same CSV as last time: does nothing.
 *
 * The CSV is already checked at build time (`validateSongsCsv`), so [State.Failed] should never
 * happen in a released app; it is a safety net instead of a crash.
 */
class CatalogLoader(
    private val db: AppDatabase,
    /** Returns the raw bytes of songs.csv. In the app: the bundled asset. In tests: any text. */
    private val readCsv: () -> ByteArray,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    sealed interface State {
        data object Loading : State
        data class Ready(val songCount: Int) : State
        data class Failed(val message: String) : State
    }

    suspend fun ensureLoaded(): State = withContext(Dispatchers.IO) {
        val bytes = try {
            readCsv()
        } catch (e: java.io.IOException) {
            return@withContext State.Failed("$ASSET_NAME is missing from the app.")
        }
        val hash = sha256(bytes)

        val current = db.catalogMetaDao().get()
        if (current?.csvHash == hash) return@withContext State.Ready(current.songCount)

        when (val result = SongCsvParser.parse(bytes.toString(Charsets.UTF_8))) {
            is SongCsvParser.Result.Invalid ->
                State.Failed(SongCsvParser.formatErrors(ASSET_NAME, result.errors, maxShown = 3))

            is SongCsvParser.Result.Valid -> {
                val songs = result.songs.map { Song(it.number, it.name, it.author, it.beginning) }
                db.withTransaction {
                    val songDao = db.songDao()
                    val newNumbers = songs.mapTo(HashSet()) { it.number }
                    val removed = songDao.allNumbers().filterNot { it in newNumbers }
                    // Stay under SQLite's 999 bind-variable limit on older Android versions.
                    removed.chunked(500).forEach { songDao.deleteByNumbers(it) }
                    songs.chunked(500).forEach { songDao.upsertAll(it) }
                    db.catalogMetaDao().upsert(CatalogMeta(csvHash = hash, songCount = songs.size, loadedAt = clock()))
                }
                State.Ready(songs.size)
            }
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        const val ASSET_NAME = "songs.csv"
    }
}
