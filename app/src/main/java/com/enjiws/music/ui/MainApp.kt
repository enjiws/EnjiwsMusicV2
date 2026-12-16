package com.enjiws.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.enjiws.music.data.UiBus
import com.enjiws.music.data.BrowseRegistry
import kotlinx.coroutines.launch

private data class TopDest(val route: String, val label: String, val icon: ImageVector)

private val topDests = listOf(
    TopDest("home", "Beranda", Icons.Rounded.Home),
    TopDest("search", "Cari", Icons.Rounded.Search),
    TopDest("library", "Perangkat", Icons.Rounded.LibraryMusic),
    TopDest("playlists", "Playlist", Icons.AutoMirrored.Rounded.PlaylistPlay)
)

@Composable
fun MainApp(onExport: () -> Unit, onImport: () -> Unit) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val topLevel = topDests.any { it.route == route }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        UiBus.messages.collect { msg ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
        }
    }

    fun go(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    TrackMenuHost {
        val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        Box(Modifier.fillMaxSize().then(if (darkTheme) Modifier.aurora() else Modifier.background(MaterialTheme.colorScheme.background))) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    Column {
                        MiniPlayer(onOpen = { showPlayer = true })
                        if (topLevel) {
                            Box(Modifier.navigationBarsPadding()) { PremiumNavBar(route) { go(it) } }
                        } else {
                            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                        }
                    }
                }
            ) { padding ->
                NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                    composable("home") {
                        HomeScreen(
                            onOpenSearch = { go("search") },
                            onOpenSettings = { nav.navigate("settings") },
                            onOpenPlaylist = { nav.navigate("playlist/$it") },
                            onOpenHistory = { nav.navigate("collection/${CollectionRegistry.put("history", "")}") },
                            onOpenArtist = { nav.navigate("artist/${BrowseRegistry.put(it)}") },
                            onOpenAlbum = { nav.navigate("album/${BrowseRegistry.put(it)}") },
                            onOpenMix = { nav.navigate("collection/${CollectionRegistry.put("mix", it.title)}") },
                            onOpenDiscover = { nav.navigate("collection/${CollectionRegistry.put("discover", "Daily Discover")}") }
                        )
                    }
                    composable("search") {
                        SearchScreen(
                            onOpenArtist = { nav.navigate("artist/${BrowseRegistry.put(it)}") },
                            onOpenAlbum = { nav.navigate("album/${BrowseRegistry.put(it)}") }
                        )
                    }
                    composable("album/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
                        val item = BrowseRegistry.get(entry.arguments?.getInt("id") ?: -1)
                        if (item == null) {
                            LaunchedEffect(Unit) { nav.popBackStack() }
                        } else {
                            AlbumScreen(item, onBack = { nav.popBackStack() })
                        }
                    }
                    composable("artist/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entry ->
                        val item = BrowseRegistry.get(entry.arguments?.getInt("id") ?: -1)
                        if (item == null) {
                            LaunchedEffect(Unit) { nav.popBackStack() }
                        } else {
                            ArtistScreen(
                                item, onBack = { nav.popBackStack() },
                                onOpenAlbum = { nav.navigate("album/${BrowseRegistry.put(it)}") }
                            )
                        }
                    }
                    composable("library") {
                        LibraryScreen(onOpenCollection = { k, n -> nav.navigate("collection/${CollectionRegistry.put(k, n)}") })
                    }
                    composable("playlists") { PlaylistsScreen(onOpenPlaylist = { nav.navigate("playlist/$it") }) }
                    composable("playlist/{id}") { entry ->
                        PlaylistDetailScreen(entry.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                    }
                    composable("collection/{cid}", arguments = listOf(navArgument("cid") { type = NavType.IntType })) { entry ->
                        val pair = CollectionRegistry.get(entry.arguments?.getInt("cid") ?: -1)
                        if (pair == null) {
                            LaunchedEffect(Unit) { nav.popBackStack() }
                        } else {
                            val (kind, name) = pair
                            val tracks = resolveCollection(kind, name)
                            CollectionScreen(
                                title = if (kind == "history") "Riwayat putar" else name,
                                subtitle = "${tracks.size} lagu", tracks = tracks, onBack = { nav.popBackStack() }
                            )
                        }
                    }
                    composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }, onExport = onExport, onImport = onImport) }
                }
            }

            AnimatedVisibility(
                visible = showPlayer,
                enter = slideInVertically { it }, exit = slideOutVertically { it }
            ) {
                PlayerScreen(onClose = { showPlayer = false }, onQueue = { showQueue = true })
            }
            if (showQueue) QueueSheet { showQueue = false }
            BackHandler(enabled = showPlayer) { showPlayer = false }
        }
    }
}

/** Bilah navigasi floating bergaya kaca: tab aktif berupa pill gradien aksen. */
@Composable
private fun PremiumNavBar(current: String?, onSelect: (String) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(24.dp, shape, ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f), spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f)
                    )
                )
            )
            .border(1.dp, GlassBorder, shape)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
        ) {
            topDests.forEach { d ->
                val selected = current == d.route
                val tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).padding(horizontal = 3.dp)
                        .then(
                            if (selected) Modifier.shadow(12.dp, RoundedCornerShape(20.dp),
                                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f))
                            else Modifier
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) accentGradient() else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                        .pressable { onSelect(d.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(d.icon, d.label, tint = tint, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(d.label, color = tint, style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
