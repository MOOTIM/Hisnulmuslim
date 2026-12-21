package com.hisnulmuslim.app

import android.os.Bundle
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hisnulmuslim.app.reminders.ReminderScheduler
import com.hisnulmuslim.app.ui.GlassTabBar
import com.hisnulmuslim.app.ui.Labels
import com.hisnulmuslim.app.ui.PrayerScreen
import com.hisnulmuslim.app.ui.QiblaScreen
import com.hisnulmuslim.app.ui.Tab
import com.hisnulmuslim.app.ui.TasbihScreen
import com.hisnulmuslim.app.ui.ToolsViewModel
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hisnulmuslim.app.data.ContentLanguage
import com.hisnulmuslim.app.data.ThemeMode
import com.hisnulmuslim.app.ui.AppViewModel
import com.hisnulmuslim.app.ui.MeshBackground
import com.hisnulmuslim.app.ui.ChapterScreen
import com.hisnulmuslim.app.ui.DhikrScreen
import com.hisnulmuslim.app.ui.HomeScreen
import com.hisnulmuslim.app.ui.theme.HisnTheme

class MainActivity : ComponentActivity() {
    /** Set when the app is opened from a reminder notification; consumed by the navigation. */
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openRequest.value = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN)
        ReminderScheduler.ensureChannels(this)
        ReminderScheduler.reschedule(this)
        setContent { HisnRoot(openRequest) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ReminderScheduler.EXTRA_OPEN)?.let { openRequest.value = it }
    }
}

@Composable
private fun HisnRoot(openRequest: MutableState<String?>, vm: AppViewModel = viewModel(), tools: ToolsViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    // Keep status/navigation bar icons readable for the chosen theme, not just the system one.
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (dark) {
            SystemBarStyle.dark(transparent)
        } else {
            SystemBarStyle.light(transparent, transparent)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    HisnTheme(darkTheme = dark) {
        Box(Modifier.fillMaxSize()) {
            MeshBackground()
            HisnApp(vm, tools, openRequest)
        }
    }
}

@Composable
private fun HisnApp(vm: AppViewModel, tools: ToolsViewModel, openRequest: MutableState<String?>) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val direction = if (settings.language == ContentLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val labels = remember(settings.language) { Labels(settings.language) }

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        val nav = rememberNavController()
        val rtl = direction == LayoutDirection.Rtl
        val backStack by nav.currentBackStackEntryAsState()
        val route = backStack?.destination?.route
        val currentTab = Tab.entries.firstOrNull { it.route == route }

        fun selectTab(tab: Tab) {
            if (tab.route == route) return
            nav.navigate(tab.route) {
                popUpTo(Tab.HOME.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        fun openChapter(id: Int) {
            // Start loading now, while the transition runs, so the chapter opens populated.
            vm.openChapter(id)
            nav.navigate("chapter/$id") { launchSingleTop = true }
        }

        // Taps on reminder notifications.
        val request = openRequest.value
        LaunchedEffect(request) {
            when {
                request == null -> Unit
                request == ReminderScheduler.OPEN_PRAYER -> selectTab(Tab.PRAYER)
                request.startsWith("chapter:") -> request.removePrefix("chapter:").toIntOrNull()?.let { openChapter(it) }
            }
            openRequest.value = null
        }

        Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = nav,
                startDestination = Tab.HOME.route,
                enterTransition = {
                    if (targetState.destination.route in TAB_ROUTES && initialState.destination.route in TAB_ROUTES) fadeIn()
                    else slideInHorizontally { w -> if (rtl) -w / 5 else w / 5 } + fadeIn()
                },
                exitTransition = { fadeOut() },
                popEnterTransition = { fadeIn() },
                popExitTransition = {
                    if (initialState.destination.route in TAB_ROUTES) fadeOut()
                    else slideOutHorizontally { w -> if (rtl) -w / 5 else w / 5 } + fadeOut()
                },
            ) {
                composable(Tab.HOME.route) {
                    HomeScreen(vm, tools, onOpenPrayer = { selectTab(Tab.PRAYER) }) { id -> openChapter(id) }
                }
                composable(Tab.PRAYER.route) {
                    PrayerScreen(tools, labels, onOpenQibla = { selectTab(Tab.QIBLA) })
                }
                composable(Tab.TASBIH.route) {
                    TasbihScreen(tools, labels, settings.arabicScale)
                }
                composable(Tab.QIBLA.route) {
                    QiblaScreen(tools, labels)
                }
                composable(
                    route = "chapter/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry ->
                    val id = entry.arguments?.getInt("id") ?: 1
                    ChapterScreen(
                        vm = vm,
                        chapterId = id,
                        onBack = { nav.popBackStack() },
                        onOpenDhikr = { index -> nav.navigate("focus/$id/$index") { launchSingleTop = true } },
                    )
                }
                composable(
                    route = "focus/{id}/{index}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.IntType },
                        navArgument("index") { type = NavType.IntType },
                    ),
                ) { entry ->
                    DhikrScreen(
                        vm = vm,
                        chapterId = entry.arguments?.getInt("id") ?: 1,
                        startIndex = entry.arguments?.getInt("index") ?: 0,
                        onClose = { nav.popBackStack() },
                    )
                }
            }

            AnimatedVisibility(
                visible = currentTab != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            ) {
                GlassTabBar(currentTab, labels) { selectTab(it) }
            }
        }
    }
}

private val TAB_ROUTES = Tab.entries.map { it.route }.toSet()
