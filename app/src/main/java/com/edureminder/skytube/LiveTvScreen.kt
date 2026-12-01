package com.edureminder.skytube

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.edureminder.skytube.core.common.IptvChannel
import com.edureminder.skytube.core.common.IptvPlaylistParser
import com.edureminder.skytube.core.designsystem.QtIconButton
import com.edureminder.skytube.core.designsystem.icon.QtIcons
import com.edureminder.skytube.core.designsystem.pressable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

private const val DEFAULT_PLAYLIST_URL = "https://github.com/abusaeeidx/Mrgify-BDIX-IPTV/raw/main/playlist.m3u"
private val liveBackground = Color(0xFF0B0E14)
private val liveSurface = Color(0xFF151A24)
private val liveBorder = Color(0xFF252D3A)
private val liveBlue = Color(0xFF4D9BFF)
private val liveRed = Color(0xFFE3263F)

internal data class LiveTvPlaylist(
    val name: String,
    val url: String,
)

internal data class LiveTvState(
    val channels: List<IptvChannel> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val loadedUrl: String? = null,
    val favoriteUrls: Set<String> = emptySet(),
    val recentUrls: List<String> = emptyList(),
    val savedPlaylists: List<LiveTvPlaylist> = emptyList(),
)

internal class LiveTvViewModel(application: Application) : AndroidViewModel(application) {
    private val client = OkHttpClient()
    private val prefs = application.getSharedPreferences("live_tv", 0)
    private val savedPlaylists = loadSavedPlaylists()
    private val _state = MutableStateFlow(
        LiveTvState(
            loadedUrl = prefs.getString("active_url", DEFAULT_PLAYLIST_URL),
            favoriteUrls = prefs.getStringSet("favorites", emptySet()).orEmpty(),
            recentUrls = prefs.getString("recent", "").orEmpty().split('|').filter { it.isNotBlank() },
            savedPlaylists = savedPlaylists,
        ),
    )
    val state: StateFlow<LiveTvState> = _state.asStateFlow()

    fun toggleFavorite(channel: IptvChannel) {
        val favorites = _state.value.favoriteUrls.toMutableSet()
        if (!favorites.add(channel.url)) favorites.remove(channel.url)
        prefs.edit().putStringSet("favorites", favorites).apply()
        _state.value = _state.value.copy(favoriteUrls = favorites)
    }

    fun markRecent(channel: IptvChannel) {
        val recent = buildList {
            add(channel.url)
            addAll(_state.value.recentUrls.filterNot { it == channel.url })
        }.take(10)
        prefs.edit().putString("recent", recent.joinToString("|")).apply()
        _state.value = _state.value.copy(recentUrls = recent)
    }

    fun savePlaylist(name: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val cleanName = name.trim().ifBlank { "Playlist ${_state.value.savedPlaylists.size + 1}" }
        val updated = buildList {
            add(LiveTvPlaylist(cleanName, cleanUrl))
            addAll(_state.value.savedPlaylists.filterNot { it.url == cleanUrl })
        }.take(20)
        persistSavedPlaylists(updated)
        _state.value = _state.value.copy(savedPlaylists = updated)
    }

    fun deletePlaylist(playlist: LiveTvPlaylist) {
        val updated = _state.value.savedPlaylists.filterNot { it.url == playlist.url }
        persistSavedPlaylists(updated)
        _state.value = _state.value.copy(savedPlaylists = updated)
    }

    fun load(url: String) {
        val source = url.trim()
        if (source.isBlank()) {
            _state.value = _state.value.copy(error = "Paste an M3U playlist URL first.")
            return
        }
        if (!source.startsWith("http://") && !source.startsWith("https://")) {
            _state.value = _state.value.copy(error = "Playlist URL must start with http:// or https://")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit().putString("active_url", source).apply()
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching {
                val request = Request.Builder().url(source).header("User-Agent", "SkyTube Live TV").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    IptvPlaylistParser.parse(response.body.string())
                }
            }.onSuccess { channels ->
                _state.value = LiveTvState(
                    channels = channels,
                    loadedUrl = source,
                    error = if (channels.isEmpty()) "No channels found in this playlist." else null,
                    favoriteUrls = _state.value.favoriteUrls,
                    recentUrls = _state.value.recentUrls,
                    savedPlaylists = _state.value.savedPlaylists,
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Could not load playlist.")
            }
        }
    }

    private fun loadSavedPlaylists(): List<LiveTvPlaylist> = prefs.getStringSet("playlists", emptySet()).orEmpty()
        .mapNotNull { entry ->
            val separator = entry.indexOf('\t')
            if (separator <= 0 || separator == entry.lastIndex) null
            else LiveTvPlaylist(entry.substring(0, separator), entry.substring(separator + 1))
        }
        .sortedBy { it.name.lowercase() }

    private fun persistSavedPlaylists(playlists: List<LiveTvPlaylist>) {
        prefs.edit().putStringSet("playlists", playlists.map { "${it.name}\t${it.url}" }.toSet()).apply()
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun LiveTvScreen(
    onBack: () -> Unit,
    onPlay: (channels: List<IptvChannel>, index: Int) -> Unit,
    vm: LiveTvViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var playlistUrl by remember { mutableStateOf(DEFAULT_PLAYLIST_URL) }
    var playlistDraft by remember { mutableStateOf(DEFAULT_PLAYLIST_URL) }
    var playlistNameDraft by remember { mutableStateOf("My playlist") }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        playlistUrl = state.loadedUrl ?: DEFAULT_PLAYLIST_URL
        vm.load(playlistUrl)
    }

    val filters = remember(state.channels) {
        listOf("ALL", "FAVORITES", "RECENT", "24/7 LIVE", "REQUEST") + state.channels
            .map { categoryOf(it.group) }
            .filter { it != "OTHER" }
            .distinct()
            .sorted()
    }
    val filtered = state.channels.filter { channel ->
        val category = categoryOf(channel.group)
        val matchesFilter = selectedFilter == "ALL" ||
            (selectedFilter == "FAVORITES" && channel.url in state.favoriteUrls) ||
            (selectedFilter == "RECENT" && channel.url in state.recentUrls) ||
            (selectedFilter == "24/7 LIVE" && channel.url.isNotBlank()) ||
            (selectedFilter == "REQUEST" && channel.group.contains("request", true)) ||
            category == selectedFilter
        val matchesSearch = search.isBlank() || channel.name.contains(search, true) || channel.group.contains(search, true)
        matchesFilter && matchesSearch
    }
    val visible = if (selectedFilter == "RECENT") {
        state.recentUrls.mapNotNull { url -> filtered.firstOrNull { it.url == url } }
    } else filtered

    Column(Modifier.fillMaxSize().background(liveBackground)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QtIconButton(QtIcons.ArrowBack, "Back", onBack, tint = Color.White)
            Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text("SkyTube", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text("LIVE NETWORK", color = Color(0xFF8A95A6), style = MaterialTheme.typography.labelSmall)
            }
            Box(contentAlignment = Alignment.TopEnd) {
                QtIconButton(QtIcons.Notifications, "Notifications", {}, tint = Color.White)
                Box(Modifier.padding(top = 8.dp, end = 8.dp).size(7.dp).clip(CircleShape).background(liveRed))
            }
            QtIconButton(QtIcons.Star, "Favorites", { selectedFilter = if (selectedFilter == "FAVORITES") "ALL" else "FAVORITES" }, tint = if (selectedFilter == "FAVORITES") Color(0xFFFFC857) else Color.White)
            QtIconButton(QtIcons.Refresh, "Refresh", { vm.load(playlistUrl) }, enabled = !state.loading, tint = Color.White)
            QtIconButton(QtIcons.Search, "Search", { showSearch = !showSearch }, tint = Color.White)
        }

        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1B2533)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("●", color = liveRed, fontWeight = FontWeight.Bold)
            Text("  Live channels updated from your playlist", color = Color(0xFFC7D0DD), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text("LIVE", color = Color(0xFFFF6B79), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }

        if (showSearch) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                label = { Text("Search channels", color = Color(0xFF9AA5B5)) },
            )
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    playlistDraft = playlistUrl
                    playlistNameDraft = state.savedPlaylists.firstOrNull { it.url == playlistUrl }?.name ?: "My playlist"
                    showPlaylistDialog = true
                },
                enabled = !state.loading,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) { Text(state.savedPlaylists.firstOrNull { it.url == playlistUrl }?.name ?: "Current source", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Spacer(Modifier.width(8.dp))
            Text("${state.channels.size} Channels", color = liveBlue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { showPicker = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)) { Text("Browse") }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filters, key = { it }) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        if (state.loading && state.channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = liveBlue) }
        } else if (state.error != null && state.channels.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(QtIcons.Error, null, tint = liveRed, modifier = Modifier.size(34.dp))
                Text(state.error.orEmpty(), color = Color(0xFFE4E8EF), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                Button(onClick = { vm.load(playlistUrl) }, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
            }
        } else if (visible.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No matching channels", color = Color(0xFF9AA5B5)) }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = { it.url }) { channel ->
                    ChannelGridCard(
                        channel = channel,
                        favorite = channel.url in state.favoriteUrls,
                        onFavorite = { vm.toggleFavorite(channel) },
                        onPlay = {
                            vm.markRecent(channel)
                            onPlay(visible, visible.indexOf(channel))
                        },
                    )
                }
            }
        }
    }

    if (showPlaylistDialog) {
        val validUrl = playlistDraft.trim().startsWith("http://") || playlistDraft.trim().startsWith("https://")
        AlertDialog(
            onDismissRequest = { if (!state.loading) showPlaylistDialog = false },
            title = { Text("Change source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste an M3U or M3U8 playlist URL.")
                    if (state.savedPlaylists.isNotEmpty()) {
                        Text("Saved playlists", style = MaterialTheme.typography.labelLarge)
                        LazyColumn(modifier = Modifier.heightIn(max = 150.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(state.savedPlaylists, key = { it.url }) { saved ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { playlistNameDraft = saved.name; playlistDraft = saved.url },
                                        modifier = Modifier.weight(1f),
                                    ) { Text(saved.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    IconButton(onClick = { vm.deletePlaylist(saved) }) {
                                        Icon(QtIcons.Delete, "Delete ${saved.name}")
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = playlistNameDraft,
                        onValueChange = { playlistNameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Playlist name") },
                    )
                    OutlinedTextField(
                        value = playlistDraft,
                        onValueChange = { playlistDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Playlist URL") },
                        isError = playlistDraft.isNotBlank() && !validUrl,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        playlistUrl = playlistDraft.trim()
                        vm.savePlaylist(playlistNameDraft, playlistUrl)
                        showPlaylistDialog = false
                        vm.load(playlistUrl)
                    },
                    enabled = validUrl && !state.loading,
                ) { if (state.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Load source") }
            },
            dismissButton = { TextButton(onClick = { showPlaylistDialog = false }, enabled = !state.loading) { Text("Cancel") } },
        )
    }

    if (showPicker) {
        ModalBottomSheet(onDismissRequest = { showPicker = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Choose a channel", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${visible.size} channels in this view", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA5B5))
                    }
                    TextButton(onClick = { showPicker = false }) { Text("Done") }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(118.dp),
                    modifier = Modifier.fillMaxWidth().height(480.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible, key = { it.url }) { channel ->
                        ChannelGridCard(
                            channel = channel,
                            favorite = channel.url in state.favoriteUrls,
                            onFavorite = { vm.toggleFavorite(channel) },
                            onPlay = {
                                showPicker = false
                                vm.markRecent(channel)
                                onPlay(visible, visible.indexOf(channel))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelGridCard(
    channel: IptvChannel,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onPlay: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(liveSurface)
            .pressable(scaleDown = 0.97f, onClick = onPlay).padding(7.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)) {
            Box(Modifier.align(Alignment.TopStart).padding(3.dp).size(25.dp).clip(CircleShape).background(Color(0xFFF1F4F8))) {
                IconButton(onClick = onFavorite, modifier = Modifier.size(25.dp)) {
                    Icon(if (favorite) QtIcons.Favorite else QtIcons.FavoriteBorder, "Favorite", tint = if (favorite) liveRed else Color(0xFF606B79), modifier = Modifier.size(15.dp))
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(5.dp).clip(RoundedCornerShape(5.dp)).background(liveRed).padding(horizontal = 5.dp, vertical = 2.dp)) {
                Text("LIVE", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            if (channel.logo != null) {
                AsyncImage(channel.logo, channel.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(18.dp))
            } else {
                Text(channel.name.take(2).uppercase(), color = Color(0xFF1B2430), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.Center))
            }
        }
        Text(channel.name, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp, top = 8.dp, end = 2.dp))
        Text(categoryOf(channel.group), color = Color(0xFF8A95A6), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp, start = 2.dp, bottom = 3.dp))
    }
}

private fun categoryOf(group: String): String {
    val value = group.trim().uppercase()
    return when {
        value.contains("BANGLA") || value.contains("BD") || value.contains("BANGLADESH") -> "BANGLADESHI"
        value.contains("MOVIE") || value.contains("CINEMA") -> "MOVIE"
        value.contains("NEWS") -> "NEWS"
        value.contains("KIDS") || value.contains("CHILD") -> "KIDS"
        value.contains("SPORT") -> "SPORTS"
        value.contains("RELIG") -> "RELIGIOUS"
        value.isBlank() -> "OTHER"
        else -> value.take(15)
    }
}
