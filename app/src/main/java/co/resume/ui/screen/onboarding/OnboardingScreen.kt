package co.resume.ui.screen.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import co.resumeai.R
import co.resume.ui.component.AppButton
import co.resume.ui.theme.ResumeBuilderTheme
import co.resume.ui.theme.appBackgroundEdgeColors
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val highlight: String = "",
    val media: OnboardingMedia = OnboardingMedia.Icon,
    /** Show the app logo instead of [icon] in the illustration slot. */
    val showLogo: Boolean = false
)

@Composable
private fun onboardingPages(): List<OnboardingPage> = listOf(
    OnboardingPage(
        icon = Icons.Filled.WavingHand,
        showLogo = true,
        title = "Welcome to FileForge",
        description = "Your all-in-one toolkit for resumes, cover letters, and documents — build, scan, convert, and export, all from your phone.",
        highlight = "Free templates, AI-powered"
    ),
    OnboardingPage(
        icon = Icons.Filled.AutoAwesome,
        title = stringResource(R.string.onboard_ai_title),
        description = stringResource(R.string.onboard_ai_desc),
        highlight = stringResource(R.string.onboard_ai_highlight),
        media = OnboardingMedia.Video(R.raw.onboard_ai)
    ),
    OnboardingPage(
        icon = Icons.Filled.Description,
        title = stringResource(R.string.onboard_tailor_title),
        description = stringResource(R.string.onboard_tailor_desc),
        highlight = stringResource(R.string.onboard_tailor_highlight),
        media = OnboardingMedia.Video(R.raw.onboard_tailor)
    ),
    OnboardingPage(
        icon = Icons.Filled.WorkOutline,
        title = stringResource(R.string.onboard_tracker_title),
        description = stringResource(R.string.onboard_tracker_desc),
        highlight = stringResource(R.string.onboard_tracker_highlight),
        media = OnboardingMedia.Video(R.raw.onboard_tracker)
    ),
    OnboardingPage(
        icon = Icons.Filled.Tune,
        title = stringResource(R.string.onboard_layout_title),
        description = stringResource(R.string.onboard_layout_desc),
        highlight = stringResource(R.string.onboard_layout_highlight),
        media = OnboardingMedia.Screenshot(R.drawable.onboard_layout)
    ),
    OnboardingPage(
        icon = Icons.Filled.DocumentScanner,
        title = stringResource(R.string.onboard_more_title),
        description = stringResource(R.string.onboard_more_desc),
        highlight = stringResource(R.string.onboard_more_highlight),
        media = OnboardingMedia.Screenshot(R.drawable.onboard_more)
    )
)

/**
 * A feature page: a large phone showing the demo fills the page, and a gradient rising from the
 * bottom (fading into the page background) carries the title and description over it, so the
 * text stays readable while the demo still shows through above.
 */
@Composable
private fun MediaOnboardingPage(
    page: OnboardingPage,
    isCurrent: Boolean,
    pageOffset: () -> Float,
    accent: Color,
    topInset: Dp,
    bottomInset: Dp
) {
    val fadeColor = appBackgroundEdgeColors().second
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Same drag-driven scale/fade as the icon pages so the pager feels uniform.
                val distance = minOf(1f, kotlin.math.abs(pageOffset()))
                val scale = lerp(0.9f, 1f, 1f - distance)
                scaleX = scale
                scaleY = scale
                alpha = lerp(0.25f, 1f, 1f - distance)
            }
    ) {
        PhoneFrame(
            height = ((maxHeight - topInset) * 0.8f).coerceAtMost(600.dp),
            playing = isCurrent,
            media = page.media,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset + 4.dp)
        )
        // Starts at the very bottom edge of the screen (under the dots and button) and rises to
        // transparent. It is solid well before the phone's bottom edge, so the phone's outline never
        // shows through behind the text.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.62f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.32f to fadeColor.copy(alpha = 0.9f),
                        0.5f to fadeColor,
                        1f to fadeColor
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .padding(bottom = bottomInset + 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                page.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                page.description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (page.highlight.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        page.highlight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }
        }
    }
}

/** Room reserved at the top of every page for the Skip button. */
private val SkipRowHeight = 56.dp

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = onboardingPages()
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    // Cycled by index % 3 rather than one fixed-length list per page — onboarding pages get added
    // over time (this pass alone added three), and a fixed list silently throws
    // IndexOutOfBoundsException the moment page count outgrows it instead of just repeating the
    // 3-color pattern like it obviously should.
    val pageColors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
    val iconColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)

    // Height of the dots + button bar (measured below), so pages can keep their content above it.
    val density = LocalDensity.current
    var bottomBarHeight by remember { mutableStateOf(160.dp) }

    val currentBg by animateColorAsState(
        targetValue = pageColors[pagerState.currentPage % pageColors.size],
        animationSpec = tween(400),
        label = "bg"
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {

            // ── Pager ───────────────────────────────────────────────────────
            // The pager fills the whole screen so a media page's gradient can start at the very bottom;
            // the dots + button below are layered on top of it, and each page keeps its own content
            // clear of the Skip row (top) and that bottom bar via the insets passed in.
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { index ->
                val page = pages[index]
                if (page.media != OnboardingMedia.Icon) {
                    MediaOnboardingPage(
                        page = page,
                        isCurrent = pagerState.currentPage == index,
                        pageOffset = { pagerState.getOffsetDistanceInPages(index) },
                        accent = iconColors[index % iconColors.size],
                        topInset = SkipRowHeight,
                        bottomInset = bottomBarHeight
                    )
                    return@HorizontalPager
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = SkipRowHeight, bottom = bottomBarHeight)
                        .padding(horizontal = 32.dp)
                        .graphicsLayer {
                            // Scales and fades each page's content in/out as it scrolls toward or
                            // away from center, instead of it just snapping fully in — a
                            // continuous value driven by drag/settle progress, not a one-shot
                            // entrance, so it also looks right on fast flicks between pages.
                            val distance = minOf(1f, kotlin.math.abs(pagerState.getOffsetDistanceInPages(index)))
                            val scale = lerp(0.82f, 1f, 1f - distance)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(0.25f, 1f, 1f - distance)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Illustration circle — a soft pulsing halo behind the active page's icon,
                    // plus a springy "pop" scale-in whenever a page becomes current (both on
                    // settle and on fast flicks), layered on top of the existing drag-driven
                    // scale/fade above so the pager has more than one kind of motion happening.
                    val iconColor = iconColors[index % iconColors.size]
                    val isCurrent = pagerState.currentPage == index
                    val pulse = rememberInfiniteTransition(label = "onboard_pulse")
                    val pulseScale by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.18f,
                        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "pulse_scale"
                    )
                    val pulseAlpha by pulse.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "pulse_alpha"
                    )
                    val iconPop = remember { Animatable(0.7f) }
                    LaunchedEffect(isCurrent) {
                        if (isCurrent) {
                            iconPop.snapTo(0.7f)
                            iconPop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                        }
                    }

                    if (page.showLogo) {
                        // Welcome page: the app's own logo with the same springy pop-in as the icons.
                        Box(
                            modifier = Modifier.size(140.dp).graphicsLayer { scaleX = iconPop.value; scaleY = iconPop.value },
                            contentAlignment = Alignment.Center
                        ) { co.resume.ui.component.AppLogo(size = 128.dp) }
                    } else if (page.media == OnboardingMedia.Icon) {
                        Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(140.dp)
                                        .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale; alpha = pulseAlpha }
                                        .clip(CircleShape)
                                        .background(iconColor)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .graphicsLayer { scaleX = iconPop.value; scaleY = iconPop.value }
                                    .clip(CircleShape)
                                    .background(currentBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    page.icon,
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(68.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(36.dp))

                    Text(
                        page.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        page.description,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                    )

                    if (page.highlight.isNotBlank()) {
                        Spacer(Modifier.height(20.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(iconColor.copy(alpha = 0.12f))
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                page.highlight,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = iconColor
                            )
                        }
                    }
                }
            }

            // ── Top: Skip button ────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isLastPage,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(200))
                ) {
                    TextButton(onClick = onFinish) {
                        Text(stringResource(R.string.onboard_skip), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ── Bottom: dots + button ───────────────────────────────────────
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { bottomBarHeight = with(density) { it.height.toDp() } }
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dot indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { index ->
                        val isActive = index == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (isActive) 24.dp else 8.dp,
                            animationSpec = tween(300),
                            label = "dot_width"
                        )
                        val color by animateColorAsState(
                            targetValue = if (isActive) MaterialTheme.colorScheme.primary
                                          else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = tween(300),
                            label = "dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                Crossfade(targetState = isLastPage, label = "onboard_button_label") { lastPage ->
                    AppButton(
                        text = if (lastPage) stringResource(R.string.onboard_get_started) else stringResource(R.string.onboard_next),
                        onClick = {
                            if (lastPage) {
                                onFinish()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    ResumeBuilderTheme { OnboardingScreen(onFinish = {}) }
}
