package com.hisnulmuslim.app

import android.os.Bundle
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
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { HisnRoot() }
    }
}

@Composable
private fun HisnRoot(vm: AppViewModel = viewModel()) {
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
            HisnApp(vm)
        }
    }
}

@Composable
private fun HisnApp(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val direction = if (settings.language == ContentLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        val nav = rememberNavController()
        val rtl = direction == LayoutDirection.Rtl
        NavHost(
            navController = nav,
            startDestination = "home",
            enterTransition = { slideInHorizontally { w -> if (rtl) -w / 5 else w / 5 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { w -> if (rtl) -w / 5 else w / 5 } + fadeOut() },
        ) {
            composable("home") {
                HomeScreen(vm) { id ->
                    // Start loading now, while the transition runs, so the chapter opens populated.
                    vm.openChapter(id)
                    nav.navigate("chapter/$id") { launchSingleTop = true }
                }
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
    }
}
