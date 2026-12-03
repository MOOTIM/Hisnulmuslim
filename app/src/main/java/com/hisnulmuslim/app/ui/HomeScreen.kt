package com.hisnulmuslim.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisnulmuslim.app.data.Chapter
import com.hisnulmuslim.app.data.Load
import com.hisnulmuslim.app.data.OfflineProgress
import com.hisnulmuslim.app.ui.theme.Fx
import com.hisnulmuslim.app.ui.theme.Mono
import java.time.LocalTime

private const val MORNING_EVENING_ID = 27
private const val BEFORE_SLEEP_ID = 28

private val SunriseA = Color(0xFFFFC857)
private val SunriseB = Color(0xFFFF8A4C)
private val NightA = Color(0xFF8C9BFF)
private val NightB = Color(0xFF5AD7FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, onOpenChapter: (Int) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val chapters by vm.chapters.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val offline by vm.offline.collectAsStateWithLifecycle()
    val labels = remember(settings.language) { Labels(settings.language) }

    var query by rememberSaveable { mutableStateOf("") }
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    Scaffold(containerColor = Color.Transparent) { padding ->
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

                        val visible = remember(all, q, onlyFavorites, favorites) {
                            all.filter { chapter ->
                                (!onlyFavorites || chapter.id in favorites) &&
                                    (q.isEmpty() || chapter.searchKey.contains(q) || chapter.id.toString() == q)
                            }
                        }
                        val favoriteCount = remember(all, favorites) { all.count { it.id in favorites } }
                        val morning = remember(all) { all.firstOrNull { it.id == MORNING_EVENING_ID } }
                        val night = remember(all) { all.firstOrNull { it.id == BEFORE_SLEEP_ID } }
                        val hour = remember { LocalTime.now().hour }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = padding.calculateTopPadding() + 12.dp,
                                bottom = padding.calculateBottomPadding() + 32.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "hero", contentType = "hero") { Hero(labels, offline) }

                            item(key = "search", contentType = "search") {
                                SearchField(query, labels) { query = it }
                            }

                            if (q.isEmpty() && !onlyFavorites && (morning != null || night != null)) {
                                item(key = "portals", contentType = "portals") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (morning != null) {
                                            Portal(
                                                title = labels.morningEvening,
                                                icon = Icons.Rounded.WbSunny,
                                                a = SunriseA,
                                                b = SunriseB,
                                                suggested = hour in 4..18,
                                                nowLabel = labels.now,
                                                modifier = Modifier.weight(1f),
                                            ) { onOpenChapter(morning.id) }
                                        }
                                        if (night != null) {
                                            Portal(
                                                title = labels.beforeSleep,
                                                icon = Icons.Rounded.NightsStay,
                                                a = NightA,
                                                b = NightB,
                                                suggested = hour >= 19 || hour < 4,
                                                nowLabel = labels.now,
                                                modifier = Modifier.weight(1f),
                                            ) { onOpenChapter(night.id) }
                                        }
                                    }
                                }
                            }

                            item(key = "filters", contentType = "filters") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 4.dp),
                                ) {
                                    Pill(
                                        selected = !onlyFavorites,
                                        text = "${labels.all} · ${all.size}",
                                        icon = null,
                                    ) { onlyFavorites = false }
                                    Pill(
                                        selected = onlyFavorites,
                                        text = "${labels.favorites} · $favoriteCount",
                                        icon = Icons.Rounded.Favorite,
                                    ) { onlyFavorites = true }
                                }
                            }

                            if (visible.isEmpty()) {
                                item(key = "empty", contentType = "empty") {
                                    val showHeart = onlyFavorites && q.isEmpty()
                                    MessageState(
                                        icon = if (showHeart) Icons.Rounded.FavoriteBorder else Icons.Rounded.SearchOff,
                                        title = null,
                                        body = if (showHeart) labels.noFavorites else labels.noResults,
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

            GlassIconButton(
                onClick = { showSettings = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = padding.calculateTopPadding() + 12.dp, end = 16.dp),
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = labels.settings, tint = Fx.colors.neon)
            }
        }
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
private fun Hero(labels: Labels, offline: OfflineProgress) {
    val fx = Fx.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(end = 56.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            labels.kicker,
            style = MaterialTheme.typography.labelMedium,
            color = fx.neon,
            letterSpacing = labels.tracking,
        )
        Text(
            labels.appName,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            labels.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (offline.total > 0) {
            val ready = offline.done >= offline.total
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .glass(CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (ready) fx.neon else fx.gold),
                )
                Text(
                    if (ready) labels.offlineReady(offline.done, offline.total) else labels.saving(offline.done, offline.total),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = Mono,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, labels: Labels, onChange: (String) -> Unit) {
    val fx = Fx.colors
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(labels.search) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = fx.neon2) },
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
            disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = fx.neon,
        ),
        modifier = Modifier.fillMaxWidth().glass(CircleShape),
    )
}

@Composable
private fun Pill(selected: Boolean, text: String, icon: ImageVector?, onClick: () -> Unit) {
    val fx = Fx.colors
    val container by animateColorAsState(if (selected) fx.neon.copy(alpha = 0.16f) else Color.Transparent, label = "pill")
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        border = BorderStroke(1.dp, if (selected) fx.neon.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (selected) fx.neon else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) fx.neon else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Large gradient "portal" card to jump straight to the two most-used chapters. */
@Composable
private fun Portal(
    title: String,
    icon: ImageVector,
    a: Color,
    b: Color,
    suggested: Boolean,
    nowLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .height(132.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(a.copy(alpha = 0.26f), b.copy(alpha = 0.08f))))
            .border(1.dp, Brush.linearGradient(listOf(a.copy(alpha = 0.80f), b.copy(alpha = 0.12f))), shape)
            .drawBehind {
                val glowCenter = Offset(size.width * 0.9f, size.height * 0.1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(a.copy(alpha = 0.32f), a.copy(alpha = 0f)),
                        center = glowCenter,
                        radius = size.width * 0.75f,
                    ),
                    radius = size.width * 0.75f,
                    center = glowCenter,
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .size(42.dp)
                .background(a.copy(alpha = 0.15f), CircleShape)
                .border(1.dp, a.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = a, modifier = Modifier.size(22.dp))
        }
        if (suggested) {
            Text(
                nowLabel,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                color = a,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .border(1.dp, a.copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.BottomStart),
        )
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
    val fx = Fx.colors
    val heartTint by animateColorAsState(
        if (isFavorite) fx.gold else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "heart",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .background(fx.neon.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .border(1.dp, fx.neon.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                chapter.id.toString().padStart(2, '0'),
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = fx.neon,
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
