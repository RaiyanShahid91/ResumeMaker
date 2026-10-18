package co.resume.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val ResumeBuilderLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = OnInkPrimary,
    primaryContainer = InkPrimaryContainer,
    onPrimaryContainer = OnInkPrimaryContainer,
    secondary = SkyBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = SkyBlueContainer,
    onSecondaryContainer = OnSkyBlueContainer,
    tertiary = Amber,
    onTertiary = SurfaceWhite,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = BackgroundLight,
    onBackground = OnSurfaceInk,
    surface = SurfaceRow,
    onSurface = OnSurfaceInk,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = OnSurfaceMuted,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceRow,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorRed,
    onError = SurfaceWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val ResumeBuilderDarkColorScheme = darkColorScheme(
    primary = OnDarkSurface,
    onPrimary = InkPrimary,
    primaryContainer = DarkSurfaceHigh,
    onPrimaryContainer = OnDarkSurface,
    secondary = SkyBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = DarkSkyBlueContainer,
    onSecondaryContainer = OnDarkSkyBlueContainer,
    tertiary = Amber,
    onTertiary = InkPrimary,
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = OnDarkAmberContainer,
    background = DarkBackground,
    onBackground = OnDarkSurface,
    surface = DarkSurface,
    onSurface = OnDarkSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = OnDarkSurfaceMuted,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFF6B5E),
    onError = InkPrimary,
    errorContainer = DarkErrorContainer,
    onErrorContainer = OnDarkErrorContainer
)

/** User's light/dark preference; [SYSTEM] follows the device setting. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Process-wide theme preference, backed by the same "Settings" SharedPreferences file the language
 * choice uses. Held as Compose state so flipping it in Settings recomposes the whole app live,
 * with no activity restart.
 */
object ThemeManager {
    private const val PREFS = "Settings"
    private const val KEY = "theme_mode"
    private const val PALETTE_KEY = "theme_palette"

    /** Dark is the out-of-the-box look; users can switch in Settings, and that choice is saved. */
    private val DEFAULT_MODE = ThemeMode.DARK

    var mode by mutableStateOf(DEFAULT_MODE)
        private set

    /** Accent color theme (purple, crimson, …); independent of light/dark. */
    var palette by mutableStateOf(ThemePalette.Default)
        private set

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        mode = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY, null) } ?: DEFAULT_MODE
        palette = ThemePalette.entries.firstOrNull { it.name == prefs.getString(PALETTE_KEY, null) } ?: ThemePalette.Default
    }

    fun setPalette(context: Context, newPalette: ThemePalette) {
        palette = newPalette
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(PALETTE_KEY, newPalette.name).apply()
    }

    fun set(context: Context, newMode: ThemeMode) {
        mode = newMode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, newMode.name).apply()
    }
}

/** Gradient endpoints for the current theme (top, bottom); light and dark differ. */
private val LocalGradientColors = staticCompositionLocalOf { GradientStart to GradientEnd }

/** The current theme's background gradient endpoints (top, bottom), so the system bars can be
 *  painted to match the page behind them instead of the XML theme's fixed color. */
@Composable
fun appBackgroundEdgeColors(): Pair<Color, Color> = LocalGradientColors.current

/** Opaque brush for bottom sheets and dialogs, matching the current light/dark theme. */
@Composable
fun sheetBackgroundBrush(): Brush {
    val (start, end) = LocalGradientColors.current
    return remember(start, end) { Brush.radialGradient(colors = listOf(start, end), center = Offset.Zero) }
}

/**
 * Soft sky-blue-to-white gradient used as the single continuous background behind every
 * screen — painted once behind the nav host so it never scrolls or repeats per-screen.
 */
val AppBackgroundGradient = Brush.verticalGradient(listOf(GradientStart, GradientEnd))

/**
 * Static, non-animated page backdrop built from the existing theme colors: the base vertical
 * gradient plus a soft sky-blue glow in the top-right and a faint amber warmth bottom-left.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val (start, end) = LocalGradientColors.current
    val brush = remember(start, end) { Brush.verticalGradient(listOf(start, end)) }
    val accent = MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = size.width * 1.1f
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Amber.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.width
                    )
                )
            }
    )
}

/**
 * Rezume-inspired light theme: white/near-white backgrounds, light-gray rounded rows,
 * near-black pill buttons, and a soft blue accent for AI features.
 */
@Composable
fun ResumeBuilderTheme(content: @Composable () -> Unit) {
    val dark = when (ThemeManager.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = ThemeManager.palette
    val gradient = if (dark) palette.darkGradient else palette.lightGradient
    val base = if (dark) ResumeBuilderDarkColorScheme else ResumeBuilderLightColorScheme
    val scheme = remember(dark, palette) {
        base.copy(
            secondary = palette.accent,
            secondaryContainer = if (dark) palette.darkContainer else palette.lightContainer,
            onSecondaryContainer = if (dark) palette.darkOnContainer else palette.lightOnContainer,
        )
    }
    CompositionLocalProvider(LocalGradientColors provides gradient) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ResumeBuilderTypography,
            shapes = ResumeBuilderShapes,
            content = content
        )
    }
}

/** True when the app is currently rendering with the dark scheme. */
@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background == DarkBackground
