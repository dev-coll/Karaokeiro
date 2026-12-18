package com.karaokebook.ui.songs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karaokebook.data.SongRepository
import com.karaokebook.data.db.Song

/** Week 1: plain list to prove the catalog loads. Search and actions come in week 2. */
@Composable
fun SongsScreen(songRepository: SongRepository, modifier: Modifier = Modifier) {
    val songsFlow = remember(songRepository) { songRepository.observeAll() }
    val songs by songsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    LazyColumn(modifier) {
        items(songs, key = { it.number }) { song ->
            SongRow(song)
            HorizontalDivider()
        }
    }
}

@Composable
fun SongRow(song: Song, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier.fillMaxWidth(),
        leadingContent = {
            Text(song.number.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        supportingContent = {
            Column {
                Text(song.author.ifBlank { "Unknown artist" })
                if (song.beginning.isNotBlank()) {
                    Text(
                        "“${song.beginning}”",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1,
                    )
                }
            }
        },
    ) {
        Text(song.name)
    }
}
