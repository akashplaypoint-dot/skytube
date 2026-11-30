package com.edureminder.skytube.feature.player

import com.edureminder.skytube.core.designsystem.icon.QtIcons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import com.edureminder.skytube.core.designsystem.QtIconButton
import com.edureminder.skytube.core.designsystem.pressable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.edureminder.skytube.core.common.Format
import com.edureminder.skytube.core.media.PlayerController
import com.edureminder.skytube.core.playerui.FullscreenEffect
import com.edureminder.skytube.core.playerui.SeekBar
import com.edureminder.skytube.core.playerui.SpeedButton
import com.edureminder.skytube.core.playerui.VideoPlayerBox
import com.edureminder.skytube.core.playerui.AutoPipEffect
import com.edureminder.skytube.core.playerui.LocalPipMode
import org.koin.compose.koinInject

@Composable
fun PlayerScreen(onBack: () -> Unit, onPip: () -> Unit = {}) {
    val controller = koinInject<PlayerController>()
    val state by controller.state.collectAsStateWithLifecycle()
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    LaunchedEffect(state.current) { if (state.current == null) onBack() }
    val inPip = LocalPipMode.current
    FullscreenEffect(fullscreen && !inPip)
    BackHandler(fullscreen) { fullscreen = false }
    AutoPipEffect(controller, state)
    // Back just leaves; only the picture-in-picture button sends the video to the floating window.
    fun leave(toPip: Boolean = false) {
        if (toPip) { onPip(); return }
        onBack()
    }
    BackHandler(!fullscreen) { leave() }
    val current = state.current ?: return

    if (current.id.startsWith("iptv:")) {
        LiveTvPlayerScreen(controller, state, onBack)
        return
    }

    if (fullscreen || inPip) {
        VideoPlayerBox(controller, state, Modifier.fillMaxSize(), fullscreen = true, onToggleFullscreen = { fullscreen = false },
            overlayControls = !inPip, onPip = { leave(toPip = true) })
        return
    }
    val showVideo = current.isVideo && !state.audioOnly
    val brand = com.edureminder.skytube.core.designsystem.LocalQtExtras.current.brand
    val brandStart = com.edureminder.skytube.core.designsystem.LocalQtExtras.current.brandStart

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            QtIconButton(QtIcons.ExpandMore, "Collapse", { leave() })
            Text(if (state.queue.size > 1) "${state.index + 1} / ${state.queue.size}" else "", Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            if (showVideo) {
                VideoPlayerBox(
                    controller, state,
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .aspectRatio(if (state.videoWidth > 0 && state.videoHeight > 0) (state.videoWidth.toFloat() / state.videoHeight).coerceIn(0.5f, 2f) else 16f / 9f),
                    onToggleFullscreen = { fullscreen = true },
                    overlayControls = false,
                )
            } else {
                Box(
                    Modifier.fillMaxWidth(0.82f).aspectRatio(1f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(QtIcons.MusicNote, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
                    if (current.artwork != null) AsyncImage(current.artwork, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Text(
            current.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
        SeekBar(state, controller, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp)) {
            Text(Format.durationMs(state.positionMs), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Text(Format.durationMs(state.durationMs), style = MaterialTheme.typography.labelSmall)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                SpeedButton(state.speed) { controller.setSpeed(it) }
            }
            QtIconButton(QtIcons.SkipPrevious, "Previous", controller::previous, size = 56.dp, iconSize = 34.dp)
            Box(
                Modifier.size(76.dp).shadow(16.dp, CircleShape, ambientColor = brandStart.copy(alpha = .5f), spotColor = brandStart.copy(alpha = .5f))
                    .clip(CircleShape).background(brand).pressable(scaleDown = 0.9f, haptic = true, onClick = controller::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (state.isPlaying) QtIcons.Pause else QtIcons.Play, "Play/Pause",
                    tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(40.dp))
            }
            QtIconButton(QtIcons.SkipNext, "Next", controller::next, size = 56.dp, iconSize = 34.dp)
            if (current.isVideo) QtIconButton(QtIcons.Fullscreen, "Fullscreen", { if (state.audioOnly) controller.setAudioOnly(false); fullscreen = true },
                container = MaterialTheme.colorScheme.surfaceContainerHigh)
            else QtIconButton(
                if (state.repeatMode == Player.REPEAT_MODE_ONE) QtIcons.RepeatOne else QtIcons.Repeat, "Repeat",
                {
                    controller.setRepeat(when (state.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF })
                },
                tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).pressable(scaleDown = 0.97f, onClick = { showQueue = true }).padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(QtIcons.PlaylistPlay, null, tint = MaterialTheme.colorScheme.primary)
                Text(if (current.isVideo) "All videos" else "All music", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 10.dp))
                if (state.queue.size > 1) Text("  ${state.queue.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            QtIconButton(QtIcons.Shuffle, "Shuffle", { controller.setShuffle(!state.shuffle) },
                tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            if (current.isVideo) Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (state.audioOnly) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary)
                    .pressable(scaleDown = 0.94f, haptic = true, onClick = { controller.setAudioOnly(!state.audioOnly) }).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val c = if (state.audioOnly) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                Icon(if (state.audioOnly) QtIcons.Videocam else QtIcons.Headphones, null, tint = c, modifier = Modifier.size(18.dp))
                Text(if (state.audioOnly) "Watch" else "Listen", color = c, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showQueue) ModalBottomSheet(onDismissRequest = { showQueue = false }) {
        LazyColumn(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            itemsIndexed(state.queue) { i, item ->
                Row(
                    Modifier.fillMaxWidth().clickable { controller.skipTo(i); showQueue = false }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(width = 88.dp, height = 50.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        if (item.artwork != null) AsyncImage(item.artwork, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Text(
                        item.title, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                        color = if (i == state.index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (i == state.index) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Dedicated IPTV player chrome: the same ExoPlayer underneath, with live-TV controls and telemetry. */
@Composable
private fun LiveTvPlayerScreen(controller: PlayerController, state: com.edureminder.skytube.core.media.PlaybackState, onBack: () -> Unit) {
    val current = state.current ?: return
    var favorite by rememberSaveable(current.id) { mutableStateOf(false) }
    val dark = Color(0xFF0B0E14)
    val surface = Color(0xFF151A24)
    val accent = Color(0xFF4D9BFF)
    val live = Color(0xFFE3263F)

    Column(Modifier.fillMaxSize().background(dark).navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            QtIconButton(QtIcons.ArrowBack, "Back", onBack, tint = Color.White)
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text("Live TV", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("STREAM ${state.index + 1} / ${state.queue.size.coerceAtLeast(1)}", color = Color(0xFF8B97A8), style = MaterialTheme.typography.labelSmall)
            }
            QtIconButton(if (favorite) QtIcons.Favorite else QtIcons.FavoriteBorder, "Favorite", { favorite = !favorite }, tint = if (favorite) live else Color.White)
            QtIconButton(QtIcons.Fullscreen, "Fullscreen", { controller.setAudioOnly(false) }, tint = Color.White)
        }

        Box(Modifier.fillMaxWidth().background(Color.Black)) {
            VideoPlayerBox(
                controller, state, Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                overlayControls = false, onToggleFullscreen = { controller.setAudioOnly(false) },
            )
            Row(
                Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(6.dp)).background(live).padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                Text(if (state.isBuffering) " BUFFERING…" else " LIVE", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                when {
                    state.error != null -> "ERROR · RETRYING…"
                    state.videoWidth > 0 -> "${state.videoWidth}×${state.videoHeight}"
                    else -> "AUTO"
                },
                color = Color.White, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = .72f)).padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        if (current.artwork != null) AsyncImage(current.artwork, current.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(5.dp))
                        else Text(current.title.take(2).uppercase(), color = Color(0xFF1B2430), fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(current.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(current.artist.ifBlank { "LIVE TV · BANGLADESHI" }, color = Color(0xFF8B97A8), style = MaterialTheme.typography.bodySmall)
                    }
                    QtIconButton(if (state.isPlaying) QtIcons.Pause else QtIcons.Play, "Play/Pause", controller::togglePlay, tint = Color.White, container = accent, size = 46.dp)
                }
            }
            item {
                Text("STREAM SOURCES", color = Color(0xFF8B97A8), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(state.queue) { index, item ->
                        Row(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(if (index == state.index) accent else surface)
                                .pressable(scaleDown = .94f, onClick = { controller.skipTo(index) }).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("STREAM ${index + 1}", color = if (index == state.index) Color.White else Color(0xFFC9D2DF), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            if (index == state.index) Text("  ${item.title}", color = Color.White.copy(alpha = .8f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveTvNavButton("PREVIOUS", enabled = state.index > 0, onClick = controller::previous, modifier = Modifier.weight(1f))
                    LiveTvNavButton("NEXT", enabled = state.index < state.queue.lastIndex, onClick = controller::next, modifier = Modifier.weight(1f))
                }
            }
            item {
                Text("STREAM TELEMETRY", color = Color(0xFF8B97A8), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveTvMetric("Resolution", if (state.videoWidth > 0) "${state.videoWidth}×${state.videoHeight}" else "Auto", Modifier.weight(1f))
                        LiveTvMetric("Bitrate", "Live", Modifier.weight(1f))
                        LiveTvMetric("Video codec", "AVC", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveTvMetric("Audio track", "AAC", Modifier.weight(1f))
                        LiveTvMetric("Decoder", "Hardware", Modifier.weight(1f))
                        LiveTvMetric("Buffer", "${(state.bufferedMs / 1000).coerceAtLeast(0)}s", Modifier.weight(1f))
                    }
                }
            }
            item {
                Text("RELATED CHANNELS", color = Color(0xFF8B97A8), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp))
            }
            itemsIndexed(state.queue) { index, item ->
                if (index != state.index) {
                    Row(Modifier.fillMaxWidth().pressable(scaleDown = .98f, onClick = { controller.skipTo(index) }).padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                            if (item.artwork != null) AsyncImage(item.artwork, item.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(5.dp))
                            else Text(item.title.take(2).uppercase(), color = Color(0xFF1B2430), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(item.artist.ifBlank { "BANGLADESHI" }, color = Color(0xFF8B97A8), style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(QtIcons.ChevronRight, null, tint = Color(0xFF8B97A8), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTvNavButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF151A24)).pressable(enabled = enabled, scaleDown = .96f, onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
    ) { Text(text, color = if (enabled) Color.White else Color(0xFF566172), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
}

@Composable
private fun LiveTvMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF151A24)).padding(10.dp)) {
        Text(label, color = Color(0xFF7F8B9B), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Color.White, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Floating card shown above the bottom navigation while something is playing. */
@Composable
fun MiniPlayer(onExpand: () -> Unit, modifier: Modifier = Modifier) {
    val controller = koinInject<PlayerController>()
    val state by controller.state.collectAsStateWithLifecycle()
    val current = state.current ?: return
    val brand = com.edureminder.skytube.core.designsystem.LocalQtExtras.current.brand
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.padding(horizontal = 14.dp).padding(top = 6.dp).fillMaxWidth()
            .shadow(5.dp, shape, ambientColor = Color.Black.copy(.4f), spotColor = Color.Black.copy(.4f))
            .clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .pressable(scaleDown = 0.98f, onClick = onExpand),
    ) {
        Row(Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 64.dp, height = 40.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
                Icon(QtIcons.MusicNote, null, tint = Color.White)
                if (current.artwork != null) AsyncImage(current.artwork, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(current.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (current.artist.isNotBlank()) Text(current.artist, maxLines = 1, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            QtIconButton(
                if (state.isPlaying) QtIcons.Pause else QtIcons.Play, "Play/Pause", controller::togglePlay,
                tint = MaterialTheme.colorScheme.onPrimary, container = MaterialTheme.colorScheme.primary, size = 40.dp, iconSize = 22.dp,
            )
            QtIconButton(QtIcons.Close, "Close", controller::stop, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f)
                .height(3.dp).background(brand))
        }
    }
}
