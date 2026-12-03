package com.hisnulmuslim.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hisnulmuslim.app.data.ContentLanguage
import com.hisnulmuslim.app.ui.AppViewModel
import com.hisnulmuslim.app.ui.ChapterScreen
import com.hisnulmuslim.app.ui.HomeScreen
import com.hisnulmuslim.app.ui.theme.HisnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HisnTheme {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    HisnApp()
                }
            }
        }
    }
}

@Composable
fun HisnApp(vm: AppViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val direction = if (settings.language == ContentLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        val nav = rememberNavController()
        val rtl = direction == LayoutDirection.Rtl
        NavHost(
            navController = nav,
            startDestination = "home",
            enterTransition = { slideInHorizontally { w -> if (rtl) -w / 4 else w / 4 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { w -> if (rtl) -w / 4 else w / 4 } + fadeOut() },
        ) {
            composable("home") {
                HomeScreen(vm) { id ->
                    nav.navigate("chapter/$id") { launchSingleTop = true }
                }
            }
            composable(
                route = "chapter/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                ChapterScreen(
                    vm = vm,
                    chapterId = entry.arguments?.getInt("id") ?: 1,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}
