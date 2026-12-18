package com.karaokebook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.karaokebook.data.catalog.CatalogLoader
import com.karaokebook.ui.favorites.FavoritesScreen
import com.karaokebook.ui.songs.SongsScreen
import com.karaokebook.ui.theme.KaraokeTheme
import com.karaokebook.ui.wishlist.WishListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KaraokeApp).container
        setContent {
            KaraokeTheme {
                val vm: MainViewModel = viewModel(
                    factory = viewModelFactory { initializer { MainViewModel(container.catalogLoader) } },
                )
                val state by vm.catalogState.collectAsStateWithLifecycle()
                when (val s = state) {
                    CatalogLoader.State.Loading -> CenteredBox { CircularProgressIndicator() }
                    is CatalogLoader.State.Failed -> CenteredBox {
                        Text(
                            "Song catalog could not be loaded.\n\n${s.message}",
                            modifier = Modifier.padding(24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    is CatalogLoader.State.Ready -> HomeScreen(container)
                }
            }
        }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    SONGS("Songs", Icons.AutoMirrored.Filled.List),
    FAVORITES("Favorites", Icons.Filled.Favorite),
    WISH_LIST("Wish list", Icons.Filled.Star),
}

@Composable
private fun HomeScreen(container: AppContainer) {
    var tab by rememberSaveable { mutableStateOf(Tab.SONGS) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(it.icon, contentDescription = null) },
                        label = { Text(it.label) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.SONGS -> SongsScreen(container.songs, modifier)
            Tab.FAVORITES -> FavoritesScreen(modifier)
            Tab.WISH_LIST -> WishListScreen(modifier)
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
