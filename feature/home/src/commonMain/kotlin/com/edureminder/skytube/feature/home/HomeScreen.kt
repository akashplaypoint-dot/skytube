package com.edureminder.skytube.feature.home

import com.edureminder.skytube.core.designsystem.LocalBottomBarHeight
import com.edureminder.skytube.core.designsystem.icon.QtIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.IntOffset
import com.edureminder.skytube.core.designsystem.IconTile
import com.edureminder.skytube.core.designsystem.QtIconButton
import com.edureminder.skytube.core.designsystem.pressable
import com.edureminder.skytube.core.ui.centeringPadding
import com.edureminder.skytube.core.ui.isMobilePlatform
import com.edureminder.skytube.core.ui.BrandTile
import com.edureminder.skytube.core.ui.FeedSkeleton
import com.edureminder.skytube.core.ui.TilesSkeleton
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import com.edureminder.skytube.core.designsystem.QtChip
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import com.edureminder.skytube.core.designsystem.shimmer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edureminder.skytube.core.common.Urls
import com.edureminder.skytube.core.designsystem.BrandTitle
import com.edureminder.skytube.core.designsystem.LocalQtExtras
import com.edureminder.skytube.core.designsystem.SectionHeader
import com.edureminder.skytube.core.downloadsheet.DownloadSheetController
import com.edureminder.skytube.core.model.ItemKind
import com.edureminder.skytube.core.model.MediaItem
import com.edureminder.skytube.core.ui.ErrorBox
import com.edureminder.skytube.core.ui.FooterLoading
import com.edureminder.skytube.core.ui.LoadingBox
import com.edureminder.skytube.core.ui.MediaTile
import com.edureminder.skytube.core.ui.OnNearEnd
import com.edureminder.skytube.core.ui.VideoFeedCard
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Callbacks the app supplies so this feature never depends on other features. */
class HomeActions(
    val openSearch: (String) -> Unit,
    val openUrl: (String) -> Unit,
    /** A link the user pasted/copied: go straight to downloading it. */
    val downloadUrl: (String) -> Unit,
    val openItem: (MediaItem) -> Unit,
    /** YouTube watch history. */
    val openWatchHistory: () -> Unit = {},
    /** Plays [songs] as music (audio, music player) starting at the given one. */
    val playMusic: (songs: List<MediaItem>, index: Int) -> Unit = { s, i -> openItem(s[i]) },
    val openChannel: (String) -> Unit,
    val openHowTo: (String) -> Unit,
    val openSites: () -> Unit,
    val openLibrary: () -> Unit = {},
    val openVault: () -> Unit = {},
    /** Opens the YouTube Shorts feed. */
    val openShorts: () -> Unit = {},
    val openLiveTv: () -> Unit = {},
    val openBulk: () -> Unit = {},
    val openSubscriptions: () -> Unit = {},
    val openPlaylists: (music: Boolean) -> Unit = {},
    val openLocalPlaylist: (Long) -> Unit = {},
)

// YouTube and Music remain available as pages, but are intentionally omitted from the top row.
private val pages = listOf("YouTube", "Search", "Music", "More")
private val tabs = listOf("Search", "More")

@Composable
fun HomeScreen(actions: HomeActions, modifier: Modifier = Modifier) {
    val vm = koinViewModel<HomeViewModel>()
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val sheet = koinInject<DownloadSheetController>()

    // Another screen asked for a tab (Sites → YouTube).
    val requested by com.edureminder.skytube.core.navigation.HomeTabs.request.collectAsStateWithLifecycle()
    LaunchedEffect(requested) {
        requested?.let { pager.scrollToPage(it); com.edureminder.skytube.core.navigation.HomeTabs.consumed() }
    }

    LaunchedEffect(pager.currentPage) {
        when (pager.currentPage) {
            0 -> vm.ensureFeed()
            // The Discover/Search page can still show its optional trending shelf.
            1 -> { if (vm.showTrending.value) vm.ensureFeed() }
        }
    }

    val pagePosition = pager.currentPage + pager.currentPageOffsetFraction
    val topRowPosition = when {
        pagePosition <= 1f -> 0f
        pagePosition >= 2f -> 1f
        else -> pagePosition - 1f
    }
    Column(modifier.fillMaxSize()) {
        com.edureminder.skytube.core.ui.MaxWidth(640.dp) {
            HomeTabs(
                position = topRowPosition,
                onSelect = { i -> scope.launch { pager.animateScrollToPage(if (i == 0) 1 else 3) } },
                onSearch = { actions.openSearch("") },
            )
        }
        SiteShortcutRow(onOpen = actions.openUrl)
        ApprovedHomeBanner()
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 0) { page ->
            when (page) {
                0 -> YouTubeTab(actions, onDownload = sheet::open, feedChips = { FeedChips(vm) }) { top -> FeedList(vm, actions, onDownload = sheet::open, top = top) }
                1 -> DiscoverTab(vm, actions, onDownload = sheet::open, onSeeTrending = { scope.launch { pager.animateScrollToPage(0) } }, onSeeMusic = { scope.launch { pager.animateScrollToPage(2) } })
                2 -> MusicHome(actions, onDownload = sheet::open)
                else -> MoreTab(actions)
            }
        }
    }
}

private data class HomeSiteShortcut(val name: String, val url: String)

/** Small, logo-only shortcuts stay under the home tabs while the feed remains the main focus. */
@Composable
private fun SiteShortcutRow(onOpen: (String) -> Unit) {
    val sites = listOf(
        HomeSiteShortcut("YouTube", com.edureminder.skytube.core.model.BUILT_IN_YOUTUBE_URL),
        HomeSiteShortcut("Facebook", "https://m.facebook.com/"),
        HomeSiteShortcut("Instagram", "https://www.instagram.com/"),
        HomeSiteShortcut("TikTok", "https://www.tiktok.com/"),
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        sites.forEach { site ->
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp))
                    .semantics { contentDescription = site.name }
                    .clickable(role = Role.Button, onClickLabel = "Open ${site.name}") { onOpen(site.url) },
                contentAlignment = Alignment.Center,
            ) {
                BrandTile(site.name, size = 34.dp, label = site.name)
            }
        }
    }
}

@Composable
private fun ApprovedHomeBanner() {
    if (!isMobilePlatform) return
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        val preferred = if (maxWidth >= 728.dp) AdsterraFormat.LEADERBOARD_728X90 else AdsterraFormat.MOBILE_BANNER_320X50
        val format = when {
            AdManager.isEnabled(preferred) -> preferred
            AdManager.isEnabled(AdsterraFormat.MOBILE_BANNER_320X50) -> AdsterraFormat.MOBILE_BANNER_320X50
            else -> null
        }
        if (format != null) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Ad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AdsterraAd(format, Modifier.width(format.width.dp).height(format.height.dp))
            }
        }
    }
}

/** Text tabs with a gradient pill indicator that glides between them while swiping. */
@Composable
private fun HomeTabs(position: Float, onSelect: (Int) -> Unit, onSearch: () -> Unit) {
    val brand = LocalQtExtras.current.brand
    var widths by remember { mutableStateOf(List(tabs.size) { 0 }) }
    var offsets by remember { mutableStateOf(List(tabs.size) { 0 }) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { i, title ->
                val active = kotlin.math.abs(position - i) < 0.5f
                Box(
                    Modifier.weight(1f).height(44.dp).onGloballyPositioned { c ->
                        widths = widths.toMutableList().also { it[i] = c.size.width }
                        offsets = offsets.toMutableList().also { it[i] = c.positionInParent().x.toInt() }
                    }.clip(RoundedCornerShape(14.dp)).pressable(scaleDown = 0.94f, onClick = { onSelect(i) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        title, style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            QtIconButton(
                icon = QtIcons.Search,
                contentDescription = "Search",
                onClick = onSearch,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        // Indicator interpolates between tab centres as the pager moves.
        val lo = position.toInt().coerceIn(0, tabs.lastIndex)
        val hi = (lo + 1).coerceAtMost(tabs.lastIndex)
        val f = position - lo
        val center = (offsets[lo] + widths[lo] / 2f) * (1 - f) + (offsets[hi] + widths[hi] / 2f) * f
        val pillW = with(density) { 22.dp.toPx() }
        Box(
            Modifier.align(Alignment.BottomStart).offset { IntOffset((center - pillW / 2).toInt(), 0) }
                .size(22.dp, 4.dp).clip(RoundedCornerShape(50)).background(brand),
        )
    }
}

@Composable
private fun DiscoverTab(
    vm: HomeViewModel,
    actions: HomeActions,
    onDownload: (MediaItem) -> Unit,
    onSeeTrending: () -> Unit,
    onSeeMusic: () -> Unit,
) {
    val readClipboard = com.edureminder.skytube.core.ui.rememberClipboardReader()
    val ex = LocalQtExtras.current
    val sheet = koinInject<DownloadSheetController>()
    val feed by vm.feed.collectAsStateWithLifecycle()
    val showTrending by vm.showTrending.collectAsStateWithLifecycle()
    var clip by remember { mutableStateOf<String?>(null) }
    // Android 10+ only lets an app read the clipboard while its window has focus, which comes after
    // ON_RESUME, so read it whenever focus arrives (coming back from another app included).
    val focused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    // Only links SkyTube can download are offered (a copied GitHub or news link isn't).
    LaunchedEffect(focused) { if (focused) clip = Urls.extractUrl(readClipboard())?.takeIf(vm::canDownload) }
    val list = rememberLazyListState()

    Box(Modifier.fillMaxSize()) {
        // Background glow scrolls away slower than the content (parallax), read in the draw phase only.
        Box(
            Modifier.align(Alignment.TopCenter).size(420.dp)
                .graphicsLayer {
                    val y = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 1000f
                    translationY = -y * 0.35f
                    alpha = (1f - y / 700f).coerceIn(0f, 1f)
                }
                .background(Brush.radialGradient(listOf(ex.brandStart.copy(alpha = if (ex.isDark) 0.22f else 0.15f), Color.Transparent))),
        )
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // Tablets and desktop windows: one comfortable column in the middle instead of edge-to-edge rows.
        val side = maxWidth.centeringPadding(720.dp)
        val wideTiles = maxWidth >= 640.dp
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(start = side, end = side, bottom = 28.dp + LocalBottomBarHeight.current)) {
            item(key = "hero") { Spacer(Modifier.height(12.dp)) }
            item(key = "search") {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        Modifier.fillMaxWidth().height(60.dp)
                            .shadow(4.dp, RoundedCornerShape(30.dp), ambientColor = ex.brandStart.copy(alpha = 0.4f), spotColor = ex.brandStart.copy(alpha = 0.4f))
                            .clip(RoundedCornerShape(30.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(30.dp))
                            .pressable(scaleDown = 0.98f, onClick = { actions.openSearch("") })
                            .padding(start = 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(QtIcons.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        Text("Search or paste link", Modifier.weight(1f).padding(horizontal = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                        Box(Modifier.size(48.dp).clip(CircleShape).background(ex.brand), contentAlignment = Alignment.Center) {
                            Icon(QtIcons.Download, "Download", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                        }
                    }
                    AnimatedVisibility(clip != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        val url = clip.orEmpty()
                        Row(
                            Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .pressable(scaleDown = 0.98f, onClick = { actions.downloadUrl(url) })
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BrandTile(url, size = 40.dp, label = Urls.host(url) ?: "L")
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text("Download copied link", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .75f))
                            }
                            // Its own button: the formats sheet for this link, right here (the card itself opens the page).
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(ex.brand)
                                    .pressable(scaleDown = 0.9f, onClick = {
                                        if (vm.opensInApp(url)) actions.downloadUrl(url) else sheet.open(Urls.normalize(url))
                                    }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(QtIcons.Download, "Download", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    QuickSites(actions, onYouTube = onSeeTrending, onShorts = actions.openShorts)
                    SponsoredAdCard(onClick = { actions.openUrl(ADSTERRA_SHORTS_LINK) }, modifier = Modifier.padding(top = 14.dp))
                }
            }
            if (showTrending && (feed.items.isNotEmpty() || feed.loading)) item(key = "trending") {
                DiscoverHeader("Recommended for you", QtIcons.TrendingUp, onSeeTrending)
                TrendingCarousel(feed.items.take(12), loading = feed.items.isEmpty(), onOpen = actions.openItem, onDownload = onDownload)
            }
        }
        }
    }
}

@Composable
private fun DiscoverHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onMore: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 26.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 8.dp))
        if (onMore != null) Row(
            Modifier.clip(RoundedCornerShape(50)).pressable(scaleDown = 0.94f, onClick = onMore).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("See all", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(QtIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

/** Big snapping cards; the thumbnail drifts against the card as it moves (parallax), computed in the draw phase. */
@Composable
private fun TrendingCarousel(items: List<MediaItem>, loading: Boolean, onOpen: (MediaItem) -> Unit, onDownload: (MediaItem) -> Unit) {
    val state = rememberLazyListState()
    val fling = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(state)
    LazyRow(state = state, flingBehavior = fling, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (loading) items(3) {
            Box(Modifier.width(290.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(24.dp)).shimmer())
        }
        itemsIndexed(items, key = { _, it -> it.url }) { index, item ->
            Box(
                Modifier.width(290.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .pressable(scaleDown = 0.97f, onClick = { onOpen(item) }),
            ) {
                coil3.compose.AsyncImage(
                    item.thumbnail, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val info = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (info != null) {
                            val center = info.offset + info.size / 2f
                            val viewport = state.layoutInfo.viewportEndOffset / 2f
                            val d = ((center - viewport) / viewport).coerceIn(-1f, 1f)
                            scaleX = 1.18f; scaleY = 1.18f
                            translationX = -d * size.width * 0.08f
                        }
                    },
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.85f)))))
                if (item.isLive || item.durationSec > 0) Text(
                    if (item.isLive) "LIVE" else com.edureminder.skytube.core.common.Format.duration(item.durationSec),
                    color = Color.White, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (item.isLive) Color(0xFFE5243B) else Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 3.dp),
                )
                Row(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(item.uploader, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp))
                    }
                    if (!item.isLive) Box(
                        Modifier.padding(start = 10.dp).size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))
                            .pressable(scaleDown = 0.85f, onClick = { onDownload(item) }),
                        contentAlignment = Alignment.Center,
                    ) { Icon(QtIcons.Download, "Download", tint = Color.White, modifier = Modifier.size(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color,
    modifier: Modifier, onClick: () -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.16f), MaterialTheme.colorScheme.surfaceContainerLow)))
            .border(1.dp, tint.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .pressable(scaleDown = 0.96f, onClick = onClick).padding(16.dp),
    ) {
        IconTile(icon, tint = tint, size = 42.dp)
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 14.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp))
    }
}

/**
 * Two columns of tiles that all take the height of the tallest one, so every card is the same size and no text
 * is cut (wrapping titles or a large system font just make all cards taller).
 */
@Composable
private fun EqualHeightGrid(modifier: Modifier, gap: androidx.compose.ui.unit.Dp = 12.dp, columns: Int = 2, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { measurables, constraints ->
        val space = gap.roundToPx()
        val cellWidth = (constraints.maxWidth - space * (columns - 1)) / columns
        val cellHeight = measurables.maxOfOrNull { it.maxIntrinsicHeight(cellWidth) } ?: 0
        val cells = measurables.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(cellWidth, cellHeight)) }
        val rows = (cells.size + columns - 1) / columns
        layout(constraints.maxWidth, (rows * cellHeight + (rows - 1) * space).coerceAtLeast(0)) {
            cells.forEachIndexed { i, cell -> cell.place((i % columns) * (cellWidth + space), (i / columns) * (cellHeight + space)) }
        }
    }
}

@Composable
private fun QuickSites(actions: HomeActions, onYouTube: () -> Unit, onShorts: () -> Unit) {
    val sites = listOf("YouTube" to "https://m.youtube.com/", "Instagram" to "https://www.instagram.com/",
        "Facebook" to "https://m.facebook.com/", "TikTok" to "https://www.tiktok.com/")
    Row(Modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).pressable(scaleDown = 0.9f, onClick = onShorts).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFFE62117)), contentAlignment = Alignment.Center) {
                Icon(QtIcons.PlayCircle, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Text("Shorts", style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.padding(top = 8.dp))
        }
        sites.forEach { (name, url) ->
            Column(
                // YouTube is the app's own YouTube tab; the others open their websites.
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .pressable(scaleDown = 0.9f, onClick = { if (name == "YouTube") onYouTube() else actions.openUrl(url) }).padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandTile(name, size = 52.dp)
                Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).pressable(scaleDown = 0.9f, onClick = actions.openSites).padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                Icon(QtIcons.Apps, null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("Sites", style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun FeedChips(vm: HomeViewModel) {
    val category by vm.category.collectAsStateWithLifecycle()
    // "For you" (made from what was watched here) or one subject, like YouTube's chips.
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(com.edureminder.skytube.core.data.FeedCategory.entries, key = { it.name }) { c ->
            QtChip(c.label, c == category, { vm.selectCategory(c) })
        }
    }
}

/** The feed under the YouTube tab's header, which covers its top [top]. */
@Composable
private fun FeedList(vm: HomeViewModel, actions: HomeActions, onDownload: (MediaItem) -> Unit, top: androidx.compose.ui.unit.Dp) {
    val ui by vm.feed.collectAsStateWithLifecycle()
    when {
        ui.loading && ui.items.isEmpty() -> Box(Modifier.padding(top = top)) { FeedSkeleton() }
        ui.error != null && ui.items.isEmpty() -> ErrorBox(ui.error!!, { vm.loadFeed(false) }, Modifier.fillMaxSize().padding(top = top))
        else -> {
            val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
            PullToRefreshBox(
                ui.refreshing, onRefresh = { vm.loadFeed(true) }, Modifier.fillMaxSize(), state = pull,
                // The spinner comes down below the header, not under it.
                indicator = {
                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                        pull, ui.refreshing, Modifier.align(Alignment.TopCenter).padding(top = top),
                    )
                },
            ) {
            val state = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
            state.OnNearEnd { vm.loadMoreFeed() }
            // One full-width card per row on phones; on tablets and desktop windows, as many ~340dp cards as fit.
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(340.dp), state = state,
                contentPadding = PaddingValues(top = top + 10.dp, bottom = 24.dp + LocalBottomBarHeight.current),
            ) {
                ui.items.forEachIndexed { i, item ->
                    item(key = item.url) {
                        Box(Modifier.animateItem()) { VideoFeedCard(
                            item,
                            onClick = { actions.openItem(item) },
                            onDownload = { onDownload(item) },
                            onChannel = item.uploaderUrl?.let { u -> { actions.openChannel(u) } },
                        ) }
                    }
                    if (isMobilePlatform && AdManager.shouldShowFeedAd(i + 1)) {
                        item(
                            key = "adsterra-inline-${i + 1}",
                            span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("Ad", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AdsterraAd(AdsterraFormat.INLINE_300X250, Modifier.width(300.dp).height(250.dp))
                            }
                        }
                    }
                }
                if (ui.loadingMore) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { FooterLoading() }
            }
            }
        }
    }
}
