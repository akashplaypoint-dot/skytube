package com.edureminder.skytube.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.edureminder.skytube.core.data.GamesRepository
import com.edureminder.skytube.core.designsystem.LocalQtExtras
import com.edureminder.skytube.core.designsystem.QtTopBar
import com.edureminder.skytube.core.designsystem.icon.QtIcons
import com.edureminder.skytube.core.designsystem.pressable
import com.edureminder.skytube.core.model.PromoGame
import com.edureminder.skytube.core.ui.EmptyBox
import org.koin.compose.viewmodel.koinViewModel

class GamesViewModel(private val repo: GamesRepository) : ViewModel() {
    val games = repo.games
    init { repo.refreshIfDue() }
}

// The shelves intentionally have room for larger remote-configured catalogues.
private const val WIN_CASH_COUNT = 6
private const val HOT_GAMES_COUNT = 10
private const val TOP_CHARTS_COUNT = 12

/** Opens the game's store page (Android: the Play Store app when there is one; it shows "Open" when it's installed). */
@Composable
internal expect fun rememberGameOpener(): (PromoGame) -> Unit

/** The home screen's games row: tiles like the media rows around it, the game's logo with its name and genre. */
@Composable
internal fun GamesRow(games: List<PromoGame>) {
    val openGame = rememberGameOpener()
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(games, key = { it.id }) { g -> GameTile(g) { openGame(g) } }
    }
}

@Composable
private fun GameTile(game: PromoGame, onClick: () -> Unit) {
    Column(Modifier.width(160.dp).pressable(scaleDown = 0.96f, role = null, onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Icon(QtIcons.Apps, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
            AsyncImage(game.iconUrl, game.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.35f)))))
            PlayChip(Modifier.align(Alignment.BottomStart).padding(8.dp), small = true)
        }
        Text(game.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
        Text(listOf(game.genre, "Free").filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

/** "Play" pill in the brand gradient. */
@Composable
private fun PlayChip(modifier: Modifier = Modifier, small: Boolean = false) {
    Row(
        modifier.clip(CircleShape).background(LocalQtExtras.current.brand)
            .padding(horizontal = if (small) 10.dp else 16.dp, vertical = if (small) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(QtIcons.Play, null, tint = Color.White, modifier = Modifier.size(if (small) 14.dp else 18.dp))
        Text("Play", color = Color.White, style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
    }
}

/** See all: every game as a big card (screenshot banner, logo, name, tagline). */
@Composable
fun GamesScreen(onBack: () -> Unit) {
    val vm = koinViewModel<GamesViewModel>()
    val section by vm.games.collectAsStateWithLifecycle()
    val openGame = rememberGameOpener()
    val games = section.games
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        QtTopBar("Game Center", onBack, subtitle = "Play, discover and install")
        if (games.isEmpty()) EmptyBox("No games yet", "New games show up here", icon = QtIcons.Apps)
        else {
            Spacer(Modifier.height(8.dp))
            GameCenterSection("Win Cash", games.take(WIN_CASH_COUNT), openGame, install = true)
            GameCenterSection(
                "Hot Games",
                games.drop(WIN_CASH_COUNT).take(HOT_GAMES_COUNT).ifEmpty { games.take(HOT_GAMES_COUNT) },
                openGame,
            )
            TopChartsSection(games.drop(WIN_CASH_COUNT + HOT_GAMES_COUNT).ifEmpty { games }, openGame)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GameCenterSection(
    title: String,
    games: List<PromoGame>,
    openGame: (PromoGame) -> Unit,
    install: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        Text("More ›", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.pressable(scaleDown = 0.94f, onClick = { games.firstOrNull()?.let(openGame) }).padding(8.dp))
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(games, key = { "center-${title}-${it.id}" }) { game ->
            GameCenterTile(game, onClick = { openGame(game) }, action = if (install) "Install" else "Play")
        }
    }
}

@Composable
private fun GameCenterTile(game: PromoGame, onClick: () -> Unit, action: String) {
    Column(
        Modifier.width(158.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pressable(scaleDown = 0.97f, role = null, onClick = onClick).padding(10.dp),
    ) {
        AsyncImage(game.iconUrl, game.name, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest))
        Text(game.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp))
        Box(
            Modifier.fillMaxWidth().padding(top = 9.dp).clip(CircleShape).background(LocalQtExtras.current.brand).padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(action, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun TopChartsSection(games: List<PromoGame>, openGame: (PromoGame) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 24.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Top Charts", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        Text("More ›", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(8.dp))
    }
    Column(
        Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        games.take(TOP_CHARTS_COUNT).forEach { game ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(game.iconUrl, game.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(game.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(game.tagline.ifBlank { game.genre.ifBlank { "Featured game" } }, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                }
                Box(Modifier.clip(CircleShape).background(LocalQtExtras.current.brand).pressable(scaleDown = 0.94f, onClick = { openGame(game) })
                    .padding(horizontal = 18.dp, vertical = 9.dp)) { Text("Play", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun GameCard(game: PromoGame, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .pressable(scaleDown = 0.98f, role = null, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            AsyncImage(game.bannerUrl ?: game.iconUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                game.iconUrl, game.name, contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(game.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (game.tagline.isNotBlank()) Text(game.tagline, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (game.genre.isNotBlank()) Text(game.genre, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
            }
            PlayChip()
        }
    }
}
