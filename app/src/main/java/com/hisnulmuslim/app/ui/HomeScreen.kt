package com.hisnulmuslim.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Chapter
import com.hisnulmuslim.app.data.Load

private const val MORNING_EVENING_ID = 27
private const val BEFORE_SLEEP_ID = 28

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, onOpenChapter: (Int) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val chapters by vm.chapters.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }

    var query by rememberSaveable { mutableStateOf("") }
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(labels.appName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = labels.settings)
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.loadChapters(force = true) },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            when (val state = chapters) {
                Load.Loading -> LoadingState()
                is Load.Failed -> ErrorState(labels, Modifier.align(Alignment.Center)) { vm.loadChapters() }
                is Load.Ready -> {
                    val all = state.data
                    val visible = all
                        .filter { !onlyFavorites || it.id in settings.favorites }
                        .filter { query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) || it.id.toString() == query.trim() }
                    val featured = listOfNotNull(
                        all.firstOrNull { it.id == MORNING_EVENING_ID }?.let { Triple(it, labels.morningEvening, Icons.Rounded.WbSunny) },
                        all.firstOrNull { it.id == BEFORE_SLEEP_ID }?.let { Triple(it, labels.beforeSleep, Icons.Rounded.NightsStay) },
                    )

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "subtitle") {
                            Text(
                                labels.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                            )
                        }
                        item(key = "search") {
                            SearchField(query, labels) { query = it }
                        }
                        if (query.isBlank() && !onlyFavorites && featured.isNotEmpty()) {
                            item(key = "featured") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(top = 6.dp),
                                ) {
                                    featured.forEachIndexed { i, (chapter, title, icon) ->
                                        FeaturedCard(
                                            title = title,
                                            icon = icon,
                                            brush = if (i == 0) MorningBrush else NightBrush,
                                            onClick = { onOpenChapter(chapter.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "filters") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                FilterChip(
                                    selected = !onlyFavorites,
                                    onClick = { onlyFavorites = false },
                                    label = { Text("${labels.all} · ${all.size}") },
                                )
                                FilterChip(
                                    selected = onlyFavorites,
                                    onClick = { onlyFavorites = true },
                                    label = { Text("${labels.favorites} · ${settings.favorites.count { id -> all.any { it.id == id } }}") },
                                    leadingIcon = { Icon(Icons.Rounded.Favorite, null, Modifier.size(16.dp)) },
                                )
                            }
                        }
                        if (visible.isEmpty()) {
                            item(key = "empty") {
                                MessageState(
                                    icon = if (onlyFavorites && query.isBlank()) Icons.Rounded.FavoriteBorder else Icons.Rounded.SearchOff,
                                    title = null,
                                    body = if (onlyFavorites && query.isBlank()) labels.noFavorites else labels.noResults,
                                )
                            }
                        }
                        items(visible, key = { it.id }) { chapter ->
                            ChapterRow(
                                chapter = chapter,
                                isFavorite = chapter.id in settings.favorites,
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
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            labels = labels,
            onLanguage = vm::setLanguage,
            onArabicScale = vm::setArabicScale,
            onShowTranslation = vm::setShowTranslation,
            onDismiss = { showSettings = false },
        )
    }
}

private val MorningBrush = Brush.linearGradient(listOf(Color(0xFF0B6E4F), Color(0xFF3FA57F)))
private val NightBrush = Brush.linearGradient(listOf(Color(0xFF1E2A47), Color(0xFF41507F)))

@Composable
private fun SearchField(query: String, labels: Labels, onChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(labels.search) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, labels.clear) }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FeaturedCard(
    title: String,
    icon: ImageVector,
    brush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), modifier = modifier.height(120.dp)) {
        Box(Modifier.fillMaxSize().background(brush).padding(16.dp)) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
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
    val heartTint by animateColorAsState(
        if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "heart",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${chapter.id}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                chapter.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = labels.favorite,
                    tint = heartTint,
                )
            }
        }
    }
}
