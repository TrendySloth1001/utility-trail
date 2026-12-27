package com.utilitytrail.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.utilitytrail.app.feature.home.HomeRoute
import com.utilitytrail.app.feature.settings.SettingsRoute
import com.utilitytrail.app.feature.sidebar.appearance.AppearanceRoute
import com.utilitytrail.app.feature.sidebar.fps.FrameRateRoute
import com.utilitytrail.app.feature.sidebar.picker.GamesRoute
import com.utilitytrail.app.feature.sidebar.picker.ShortcutsRoute
import kotlinx.serialization.Serializable

@Serializable
data object Home

@Serializable
data object Settings

@Serializable
data object Shortcuts

@Serializable
data object Games

@Serializable
data object Appearance

@Serializable
data object FrameRate

@Composable
fun UtilityTrailNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Home, modifier = modifier) {
        // dropUnlessResumed ignores repeat taps while a transition is running.
        composable<Home> {
            HomeRoute(
                onOpenSettings = dropUnlessResumed { navController.navigate(Settings) },
                onOpenShortcuts = dropUnlessResumed { navController.navigate(Shortcuts) },
                onOpenGames = dropUnlessResumed { navController.navigate(Games) },
                onOpenAppearance = dropUnlessResumed { navController.navigate(Appearance) },
                onOpenFrameRate = dropUnlessResumed { navController.navigate(FrameRate) },
            )
        }
        composable<Settings> {
            SettingsRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable<Shortcuts> {
            ShortcutsRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable<Appearance> {
            AppearanceRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable<FrameRate> {
            FrameRateRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable<Games> {
            GamesRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}
