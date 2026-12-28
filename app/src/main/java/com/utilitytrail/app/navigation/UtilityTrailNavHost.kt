package com.utilitytrail.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.utilitytrail.app.feature.home.HomeRoute
import com.utilitytrail.app.feature.onboarding.OnboardingRoute
import com.utilitytrail.app.feature.privacy.PrivacyScreen
import com.utilitytrail.app.feature.privacy.TermsScreen
import com.utilitytrail.app.feature.settings.SettingsRoute
import com.utilitytrail.app.feature.sidebar.appearance.AppearanceRoute
import com.utilitytrail.app.feature.sidebar.fps.FrameRateRoute
import com.utilitytrail.app.feature.sidebar.key.EssentialKeyRoute
import com.utilitytrail.app.feature.sidebar.key.EssentialSpaceRoute
import com.utilitytrail.app.feature.sidebar.picker.GamesRoute
import com.utilitytrail.app.feature.sidebar.picker.ShortcutsRoute
import com.utilitytrail.app.feature.update.UpdateNotice
import com.utilitytrail.app.feature.update.UpdateNoticeHost
import com.utilitytrail.app.feature.update.UpdateNoticeViewModel
import com.utilitytrail.app.feature.update.UpdateRoute
import kotlinx.serialization.Serializable

@Serializable
data object Onboarding

@Serializable
data object PrivacyPolicy

@Serializable
data object Terms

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

@Serializable
data object EssentialKeySetup

@Serializable
data object EssentialSpaceSetup

@Serializable
data object Updates

@Composable
fun UtilityTrailNavHost(
    showIntro: Boolean,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // Decided once: finishing the introduction must not swap the graph while it navigates.
    val startsWithIntro = rememberSaveable { showIntro }

    Box(modifier = modifier) {
        NavHost(
            navController = navController,
            startDestination = if (startsWithIntro) Onboarding else Home,
        ) {
            // dropUnlessResumed ignores repeat taps while a transition is running.
            composable<Home> {
                HomeRoute(
                    onOpenSettings = dropUnlessResumed { navController.navigate(Settings) },
                    onOpenShortcuts = dropUnlessResumed { navController.navigate(Shortcuts) },
                    onOpenGames = dropUnlessResumed { navController.navigate(Games) },
                    onOpenAppearance = dropUnlessResumed { navController.navigate(Appearance) },
                    onOpenFrameRate = dropUnlessResumed { navController.navigate(FrameRate) },
                    onOpenEssentialKey = dropUnlessResumed { navController.navigate(EssentialKeySetup) },
                )
            }
            composable<Onboarding> {
                OnboardingRoute(
                    onFinish =
                        dropUnlessResumed {
                            // Opened again from the settings, it goes back there.
                            if (navController.previousBackStackEntry == null || !navController.popBackStack()) {
                                navController.navigate(Home) { popUpTo<Onboarding> { inclusive = true } }
                            }
                        },
                    onOpenPrivacyPolicy = dropUnlessResumed { navController.navigate(PrivacyPolicy) },
                )
            }
            composable<PrivacyPolicy> {
                PrivacyScreen(onBack = dropUnlessResumed { navController.popBackStack() })
            }
            composable<Terms> {
                TermsScreen(onBack = dropUnlessResumed { navController.popBackStack() })
            }
            composable<Settings> {
                SettingsRoute(
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onOpenPrivacyPolicy = dropUnlessResumed { navController.navigate(PrivacyPolicy) },
                    onOpenTerms = dropUnlessResumed { navController.navigate(Terms) },
                    onOpenIntro = dropUnlessResumed { navController.navigate(Onboarding) },
                    onOpenUpdates = dropUnlessResumed { navController.navigate(Updates) },
                )
            }
            composable<Updates> {
                UpdateRoute(onBack = dropUnlessResumed { navController.popBackStack() })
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
            composable<EssentialKeySetup> {
                EssentialKeyRoute(
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onOpenEssentialSpace = dropUnlessResumed { navController.navigate(EssentialSpaceSetup) },
                )
            }
            composable<EssentialSpaceSetup> {
                EssentialSpaceRoute(onBack = dropUnlessResumed { navController.popBackStack() })
            }
            composable<Games> {
                GamesRoute(onBack = dropUnlessResumed { navController.popBackStack() })
            }
        }
        val noticeViewModel: UpdateNoticeViewModel = hiltViewModel()
        val notice by noticeViewModel.notice.collectAsStateWithLifecycle()
        val destination = navController.currentBackStackEntryAsState().value?.destination
        val isHome = destination?.hasRoute<Home>() == true
        UpdateNoticeHost(
            // The question waits for the home screen; a new version may also show in the settings.
            notice =
                notice.takeIf {
                    isHome || (it is UpdateNotice.NewVersion && destination?.hasRoute<Settings>() == true)
                },
            onOpen = dropUnlessResumed { navController.navigate(Updates) },
            onDismiss = noticeViewModel::dismiss,
            onChoose = noticeViewModel::choose,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
