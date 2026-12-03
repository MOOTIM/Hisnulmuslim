package com.hisnulmuslim.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Chapter
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.data.OfflineProgress
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.arabicTextStyle
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

private const val MORNING_EVENING_ID = 27
private const val BEFORE_SLEEP_ID = 28
private const val WAKING_UP_ID = 1

private enum class HomeTab { TODAY, FAVORITES }

/** Fixed item positions in the list, used to scroll the nav buttons to the right place. */
private const val SEARCH_ITEM_INDEX = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, onOpenChapter: (Int) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val chapters by vm.chapters.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val offline by vm.offline.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }
    val fx = Fx.colors

    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf(HomeTab.TODAY) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val searchFocus = remember { FocusRequester() }

    val now = remember { LocalDateTime.now() }
    val locale = if (labels.tracking.value == 0f) Locale("ar") else Locale.ENGLISH
    val dayName = remember(locale) { now.dayOfWeek.getDisplayName(JTextStyle.FULL, locale) }
    val suggestedId = if (now.hour in 4..18) MORNING_EVENING_ID else BEFORE_SLEEP_ID

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.loadChapters(force = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when (val state = chapters) {
                Load.Loading -> LoadingState()
                is Load.Failed -> ErrorState(labels, Modifier.align(Alignment.Center)) { vm.loadChapters() }
                is Load.Ready -> {
                    val all = state.data
                    val favorites = settings.favorites
                    val q = query.trim().lowercase()
                    val onlyFavorites = tab == HomeTab.FAVORITES
                    val visible = remember(all, q, onlyFavorites, favorites) {
                        all.filter { c ->
                            (!onlyFavorites || c.id in favorites) &&
                                (q.isEmpty() || c.searchKey.contains(q) || c.id.toString() == q)
                        }
                    }
                    val byId = remember(all) { all.associateBy { it.id } }
                    val suggested = byId[suggestedId]
                    // Re-read whenever the offline download makes progress, so the preview appears once loaded.
                    val preview = remember(suggestedId, offline.done, settings.language) {
                        vm.peekChapter(suggestedId)?.items?.firstOrNull()?.arabic
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "header", contentType = "header") {
                            Header(
                                kicker = "${dayName.uppercase(locale)} · ${labels.timeOfDay(now.hour)}",
                                labels = labels,
                                offline = offline,
                                onSettings = { showSettings = true },
                            )
                        }
                        item(key = "upnext", contentType = "upnext") {
                            if (suggested != null && !onlyFavorites && q.isEmpty()) {
                                UpNextCard(
                                    kicker = "${labels.upNext} · ${labels.timeOfDay(now.hour)}",
                                    title = suggested.title,
                                    preview = preview,
                                    cta = labels.begin,
                                    arabicScale = settings.arabicScale,
                                ) { onOpenChapter(suggested.id) }
                            }
                        }
                        item(key = "collections", contentType = "collections") {
                            if (!onlyFavorites && q.isEmpty()) {
                                Collections(byId, labels) { onOpenChapter(it) }
                            }
                        }
                        item(key = "search", contentType = "search") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    if (onlyFavorites) labels.favorites else labels.all,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = fx.muted,
                                    modifier = Modifier.padding(start = 8.dp, top = 14.dp),
                                )
                                SearchField(query, labels, searchFocus) { query = it }
                            }
                        }
                        if (visible.isEmpty()) {
                            item(key = "empty", contentType = "empty") {
                                val heart = onlyFavorites && q.isEmpty()
                                MessageState(
                                    icon = if (heart) Icons.Rounded.FavoriteBorder else Icons.Rounded.SearchOff,
                                    title = null,
                                    body = if (heart) labels.noFavorites else labels.noResults,
                                )
                            }
                        }
                        items(visible, key = { it.id }, contentType = { "chapter" }) { chapter ->
                            ChapterRow(
                                chapter = chapter,
                                isFavorite = chapter.id in favorites,
                                labels = labels,
                                onClick = { onOpenChapter(chapter.id) },
                                onToggleFavorite = { vm.toggleFavorite(chapter.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        GlassNav(
            tab = tab,
            labels = labels,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 16.dp),
            onToday = {
                tab = HomeTab.TODAY
                query = ""
                scope.launch { listState.animateScrollToItem(0) }
            },
            onChapters = {
                tab = HomeTab.TODAY
                scope.launch { listState.animateScrollToItem(SEARCH_ITEM_INDEX) }
            },
            onFavorites = {
                tab = HomeTab.FAVORITES
                scope.launch { listState.animateScrollToItem(SEARCH_ITEM_INDEX) }
            },
            onSearch = {
                scope.launch {
                    listState.animateScrollToItem(SEARCH_ITEM_INDEX)
                    runCatching { searchFocus.requestFocus() }
                }
            },
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            labels = labels,
            onLanguage = vm::setLanguage,
            onTheme = vm::setThemeMode,
            onArabicScale = vm::setArabicScale,
            onShowTranslation = vm::setShowTranslation,
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun Header(kicker: String, labels: Labels, offline: OfflineProgress, onSettings: () -> Unit) {
    val fx = Fx.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(kicker, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.muted, letterSpacing = labels.tracking)
            Text(labels.greeting, style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 38.sp))
            if (offline.total > 0) {
                val ready = offline.done >= offline.total
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Box(Modifier.size(7.dp).background(if (ready) fx.accent else fx.gold, CircleShape))
                    Text(
                        if (ready) labels.offlineReady(offline.done, offline.total) else labels.saving(offline.done, offline.total),
                        style = MaterialTheme.typography.labelSmall,
                        color = fx.muted,
                    )
                }
            }
        }
        GlassIconButton(onClick = onSettings) {
            Icon(Icons.Rounded.Tune, contentDescription = labels.settings, tint = fx.ink)
        }
    }
}

@Composable
private fun UpNextCard(
    kicker: String,
    title: String,
    preview: String?,
    cta: String,
    arabicScale: Float,
    onClick: () -> Unit,
) {
    val fx = Fx.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(34.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(kicker, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fx.accent)
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (!preview.isNullOrBlank()) {
            androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    preview,
                    style = arabicTextStyle(arabicScale * 0.95f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(cta, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = fx.accent)
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = fx.accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Collections(byId: Map<Int, Chapter>, labels: Labels, onOpen: (Int) -> Unit) {
    val fx = Fx.colors
    val tiles = listOfNotNull(
        byId[MORNING_EVENING_ID]?.let { Triple(it.id, labels.morningEvening, Icons.Rounded.WbSunny) },
        byId[BEFORE_SLEEP_ID]?.let { Triple(it.id, labels.beforeSleep, Icons.Rounded.NightsStay) },
        byId[WAKING_UP_ID]?.let { Triple(it.id, labels.wakingUp, Icons.Rounded.WbTwilight) },
    )
    if (tiles.isEmpty()) return
    val chips = listOf(fx.glowAmber, fx.glowViolet, fx.glowMint)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            labels.collections,
            style = MaterialTheme.typography.titleSmall,
            color = fx.muted,
            modifier = Modifier.padding(start = 8.dp, top = 12.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            tiles.forEachIndexed { i, (id, text, icon) ->
                Column(
                    modifier = Modifier
                        .size(150.dp)
                        .card(RoundedCornerShape(30.dp), elevated = false)
                        .clickable(role = Role.Button) { onOpen(id) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier.size(42.dp).background(chips[i % chips.size].copy(alpha = if (fx.isDark) 0.45f else 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = fx.ink, modifier = Modifier.size(22.dp))
                    }
                    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, labels: Labels, focus: FocusRequester, onChange: (String) -> Unit) {
    val fx = Fx.colors
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(labels.search, color = fx.muted) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = fx.muted) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, labels.clear) }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = fx.accent,
            focusedTextColor = fx.ink,
            unfocusedTextColor = fx.ink,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .card(CircleShape, elevated = false)
            .focusRequester(focus),
    )
}

@Composable
private fun ChapterRow(
    chapter: Chapter,
    isFavorite: Boolean,
    labels: Labels,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fx = Fx.colors
    val heart by animateColorAsState(if (isFavorite) Color(0xFFE0457B) else fx.muted, label = "heart")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .card(RoundedCornerShape(24.dp), elevated = false)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            chapter.id.toString().padStart(2, '0'),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = fx.accent,
            modifier = Modifier.width(32.dp),
        )
        Text(
            chapter.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 4.dp),
        )
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = labels.favorite,
                tint = heart,
            )
        }
    }
}

/** Floating liquid-glass tab bar. The active item expands into a labelled pill. */
@Composable
private fun GlassNav(
    tab: HomeTab,
    labels: Labels,
    modifier: Modifier = Modifier,
    onToday: () -> Unit,
    onChapters: () -> Unit,
    onFavorites: () -> Unit,
    onSearch: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(64.dp)
            .liquidGlass(RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NavItem(Icons.Rounded.Home, labels.today, selected = tab == HomeTab.TODAY, onClick = onToday)
        NavItem(Icons.AutoMirrored.Rounded.FormatListBulleted, labels.chapters, selected = false, onClick = onChapters)
        NavItem(Icons.Rounded.Favorite, labels.favorites, selected = tab == HomeTab.FAVORITES, onClick = onFavorites)
        NavItem(Icons.Rounded.Search, labels.search, selected = false, onClick = onSearch)
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val fx = Fx.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(if (fx.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f), shape)
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (selected) 16.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = if (selected) null else label, tint = if (selected) fx.accent else fx.ink, modifier = Modifier.size(22.dp))
        if (selected) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fx.accent, maxLines = 1)
        }
    }
}
