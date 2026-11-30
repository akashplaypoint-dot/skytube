package com.edureminder.skytube

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.edureminder.skytube.core.common.IptvChannel
import com.edureminder.skytube.core.common.IptvPlaylistParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

private const val DEFAULT_PLAYLIST_URL = "https://github.com/abusaeeidx/Mrgify-BDIX-IPTV/raw/main/playlist.m3u"

internal data class LiveTvState(
    val channels: List<IptvChannel> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val loadedUrl: String? = null,
)

internal class LiveTvViewModel : ViewModel() {
    private val client = OkHttpClient()
    private val _state = MutableStateFlow(LiveTvState())
    val state: StateFlow<LiveTvState> = _state.asStateFlow()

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
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Could not load playlist.")
            }
        }
    }
}

@Composable
internal fun LiveTvScreen(
    onBack: () -> Unit,
    onPlay: (channels: List<IptvChannel>, index: Int) -> Unit,
    vm: LiveTvViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var playlistUrl by remember { mutableStateOf(DEFAULT_PLAYLIST_URL) }
    var playlistDraft by remember { mutableStateOf(DEFAULT_PLAYLIST_URL) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("All") }
    var selectedIndex by remember { mutableIntStateOf(0) }

    val groups = remember(state.channels) { listOf("All") + state.channels.map { it.group }.distinct().sorted() }
    val visible = remember(state.channels, search, selectedGroup) {
        state.channels.filter { channel ->
            (selectedGroup == "All" || channel.group == selectedGroup) &&
                (search.isBlank() || channel.name.contains(search, true) || channel.group.contains(search, true))
        }
    }
    val safeIndex = selectedIndex.coerceIn(0, (visible.size - 1).coerceAtLeast(0))
    val selected = visible.getOrNull(safeIndex)

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
            Text("Live TV", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (state.loadedUrl != null) {
                OutlinedButton(onClick = { vm.load(playlistUrl) }, enabled = !state.loading) { Text("Refresh") }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Playlist", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (state.loadedUrl != null) Text("${state.channels.size} channels", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    state.loadedUrl ?: "No playlist loaded yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Button(
                    onClick = {
                        playlistDraft = playlistUrl
                        showPlaylistDialog = true
                    },
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.loadedUrl == null) "Add playlist" else "Add or replace playlist") }
            }
        }

        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (state.channels.isNotEmpty()) {
            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it
                    selectedIndex = 0
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search channels") },
            )
            LazyRow(contentPadding = PaddingValues(vertical = 2.dp)) {
                items(groups) { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = {
                            selectedGroup = group
                            selectedIndex = 0
                        },
                        label = { Text(group, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
        }

        if (selected != null) {
            ChannelBrowserCard(
                channel = selected,
                position = safeIndex + 1,
                total = visible.size,
                onPrevious = { selectedIndex = (safeIndex - 1).coerceAtLeast(0) },
                onNext = { selectedIndex = (safeIndex + 1).coerceAtMost(visible.lastIndex) },
                onPlay = { onPlay(visible, safeIndex) },
                canGoPrevious = safeIndex > 0,
                canGoNext = safeIndex < visible.lastIndex,
            )
        } else if (state.channels.isNotEmpty()) {
            Text("No matching channels.", modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center)
        } else {
            Spacer(Modifier.weight(1f))
            Text(
                "Add a playlist to browse live channels one by one.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
        }
    }

    if (showPlaylistDialog) {
        val validUrl = playlistDraft.trim().startsWith("http://") || playlistDraft.trim().startsWith("https://")
        AlertDialog(
            onDismissRequest = { if (!state.loading) showPlaylistDialog = false },
            title = { Text("Add playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste an M3U or M3U8 playlist URL. A new playlist will replace the current channel list.")
                    OutlinedTextField(
                        value = playlistDraft,
                        onValueChange = { playlistDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Playlist URL") },
                        placeholder = { Text("https://example.com/playlist.m3u") },
                        isError = playlistDraft.isNotBlank() && !validUrl,
                        supportingText = if (playlistDraft.isNotBlank() && !validUrl) {
                            { Text("URL must start with http:// or https://") }
                        } else null,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        playlistUrl = playlistDraft.trim()
                        selectedIndex = 0
                        showPlaylistDialog = false
                        vm.load(playlistUrl)
                    },
                    enabled = validUrl && !state.loading,
                ) {
                    if (state.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Load playlist")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }, enabled = !state.loading) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ChannelBrowserCard(
    channel: IptvChannel,
    position: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlay: () -> Unit,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("CHANNEL $position / $total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            if (channel.logo != null) {
                AsyncImage(
                    model = channel.logo,
                    contentDescription = channel.name,
                    modifier = Modifier.size(128.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier.size(128.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Text("TV", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer) }
            }
            Text(channel.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(channel.group, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onPlay, modifier = Modifier.fillMaxWidth()) { Text("Play channel") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = onPrevious, enabled = canGoPrevious) { Text("‹ Previous") }
                OutlinedButton(onClick = onNext, enabled = canGoNext) { Text("Next ›") }
            }
        }
    }
}
