package com.utilitytrail.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import kotlinx.coroutines.launch

/** [tilt] is in degrees. */
enum class OnboardingPage(
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    internal val ground: Ground,
    internal val tilt: Float,
) {
    Apps(R.string.onboarding_apps, R.string.onboarding_apps_body, Ground.Black, -5f),
    Anywhere(R.string.onboarding_anywhere, R.string.onboarding_anywhere_body, Ground.Paper, 5f),
    Controls(R.string.onboarding_controls, R.string.onboarding_controls_body, Ground.Red, -5f),
    Stats(R.string.onboarding_stats, R.string.onboarding_stats_body, Ground.Black, 5f),
    Privacy(R.string.onboarding_privacy, R.string.onboarding_privacy_body, Ground.Paper, -4f),
}

@Composable
fun OnboardingRoute(
    onFinish: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    OnboardingScreen(
        onFinish = {
            viewModel.finish()
            onFinish()
        },
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        modifier = modifier,
    )
}

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState { OnboardingPage.entries.size },
    /** Off for store images, which show the pages alone. */
    showControls: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val pages = OnboardingPage.entries
    val position = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }
    SystemBarIcons(light = pages[pagerState.currentPage].ground != Ground.Paper)

    Box(modifier = modifier.fillMaxSize()) {
        OnboardingBackdrop(
            grounds = pages.map { it.ground },
            position = position,
            modifier = Modifier.matchParentSize(),
        )
        HorizontalPager(state = pagerState, beyondViewportPageCount = 1, modifier = Modifier.fillMaxSize()) { index ->
            PageContent(
                page = pages[index],
                active = pagerState.targetPage == index,
                offset = { index - position() },
            )
        }
        OnboardingCharacters(position = position, modifier = Modifier.matchParentSize())
        if (showControls) {
            Controls(
                pagerState = pagerState,
                onNext = {
                    if (pagerState.currentPage == pages.lastIndex) {
                        onFinish()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                onSkip = onFinish,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun PageContent(
    page: OnboardingPage,
    active: Boolean,
    offset: () -> Float,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds().safeDrawingPadding()) {
        if (maxWidth > maxHeight) {
            Row {
                Headline(page, Modifier.weight(1f).padding(top = Spacing.extraLarge))
                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    OnboardingScene(
                        page = page,
                        width = min(this@BoxWithConstraints.maxHeight * 0.6f, MaxPhoneWidth),
                        active = active,
                        offset = offset,
                        modifier =
                            Modifier
                                .wrapContentHeight(
                                    Alignment.Top,
                                    unbounded = true,
                                ).padding(top = Spacing.large),
                    )
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Headline(page, Modifier.fillMaxWidth().padding(top = Spacing.extraLarge))
                OnboardingScene(
                    page = page,
                    width = min(this@BoxWithConstraints.maxWidth * 0.75f, MaxPhoneWidth),
                    active = active,
                    offset = offset,
                    modifier =
                        Modifier
                            .weight(1f)
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .padding(top = Spacing.extraLarge),
                )
            }
        }
    }
}

@Composable
private fun Headline(
    page: OnboardingPage,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier.padding(horizontal = Spacing.large),
    ) {
        Text(
            text = stringResource(page.title),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = page.ground.ink,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(page.body),
            style = MaterialTheme.typography.bodyLarge,
            color = page.ground.ink.copy(alpha = BODY_OPACITY),
        )
    }
}

@Composable
private fun Controls(
    pagerState: PagerState,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = OnboardingPage.entries
    val isLast = pagerState.currentPage == pages.lastIndex
    val ground by animateColorAsState(pages[pagerState.currentPage].ground.color, label = "ground")
    val ink by animateColorAsState(pages[pagerState.currentPage].ground.ink, label = "ink")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                // Lets the picture fade out below the buttons.
                .background(Brush.verticalGradient(0f to ground.copy(alpha = 0f), 0.45f to ground))
                .navigationBarsPadding()
                .padding(
                    start = Spacing.compact,
                    end = Spacing.large,
                    top = Spacing.extraLarge,
                    bottom = Spacing.medium,
                ),
    ) {
        TextButton(
            onClick = if (isLast) onOpenPrivacyPolicy else onSkip,
            colors = ButtonDefaults.textButtonColors(contentColor = ink),
        ) {
            Text(stringResource(if (isLast) R.string.privacy_title else R.string.onboarding_skip))
        }
        PageDots(pagerState = pagerState, color = ink, modifier = Modifier.weight(1f))
        Button(
            onClick = onNext,
            colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = ground),
        ) {
            Text(stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next))
        }
    }
}

@Composable
private fun PageDots(
    pagerState: PagerState,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val count = pagerState.pageCount
    val description = stringResource(R.string.onboarding_page, pagerState.currentPage + 1, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall, Alignment.CenterHorizontally),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        repeat(count) { index ->
            val selected = index == pagerState.currentPage
            val width by animateDpAsState(if (selected) Spacing.medium else Sizes.pageDot, label = "dot")
            Box(
                Modifier
                    .size(width = width, height = Sizes.pageDot)
                    .background(color.copy(alpha = if (selected) 1f else 0.35f), CircleShape),
            )
        }
    }
}

/** The pages have their own colors, so the clock and battery can't follow the app's theme here. */
@Composable
private fun SystemBarIcons(light: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val bars = remember(window) { WindowCompat.getInsetsController(window, window.decorView) }
    DisposableEffect(bars) {
        val before = bars.isAppearanceLightStatusBars
        onDispose {
            bars.isAppearanceLightStatusBars = before
            bars.isAppearanceLightNavigationBars = before
        }
    }
    SideEffect {
        bars.isAppearanceLightStatusBars = !light
        bars.isAppearanceLightNavigationBars = !light
    }
}

private val MaxPhoneWidth = 340.dp
private const val BODY_OPACITY = 0.8f
