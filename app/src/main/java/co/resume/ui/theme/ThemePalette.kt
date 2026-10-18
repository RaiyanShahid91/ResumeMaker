package co.resume.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * An accent color theme. Light/dark neutrals stay the same across palettes; a palette swaps the
 * accent (the scheme's `secondary` family) and tints the page background gradient, which is what
 * makes the whole app — chips, tiles, links, the status bar — read as "purple" or "crimson".
 */
enum class ThemePalette(
    val label: String,
    val accent: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
    val lightGradient: Pair<Color, Color>,
    val darkGradient: Pair<Color, Color>,
) {
    OCEAN(
        "Ocean", SkyBlue,
        SkyBlueContainer, OnSkyBlueContainer, DarkSkyBlueContainer, OnDarkSkyBlueContainer,
        GradientStart to GradientEnd, DarkGradientStart to DarkGradientEnd
    ),
    PURPLE(
        "Purple", Color(0xFF8B5CF6),
        Color(0xFFEDE7FE), Color(0xFF5B35C9), Color(0xFF2E2150), Color(0xFFD6C6FF),
        Color(0xFFD5C8F7) to Color(0xFFF6F3FD), Color(0xFF271B45) to Color(0xFF0F1115)
    ),
    CRIMSON(
        "Crimson", Color(0xFFD63A52),
        Color(0xFFFDE7EB), Color(0xFF9E1B34), Color(0xFF4A1621), Color(0xFFFFC2CC),
        Color(0xFFF3BDC6) to Color(0xFFFDF3F4), Color(0xFF3D1520) to Color(0xFF0F1115)
    ),
    EMERALD(
        "Emerald", Color(0xFF10B981),
        Color(0xFFDDF7EE), Color(0xFF0B7A58), Color(0xFF0F3D2E), Color(0xFFA7F0D3),
        Color(0xFFBBEAD7) to Color(0xFFF2FBF7), Color(0xFF12332A) to Color(0xFF0F1115)
    ),
    SUNSET(
        "Sunset", Color(0xFFF97316),
        Color(0xFFFFEBDD), Color(0xFFB8480A), Color(0xFF4A2509), Color(0xFFFFD2B0),
        Color(0xFFF8D0AE) to Color(0xFFFFF6EE), Color(0xFF3B2210) to Color(0xFF0F1115)
    ),
    ROSE(
        "Rose", Color(0xFFEC4899),
        Color(0xFFFDE7F3), Color(0xFFB0246F), Color(0xFF4A1535), Color(0xFFFFC4E3),
        Color(0xFFF6C3DD) to Color(0xFFFDF2F8), Color(0xFF3B1429) to Color(0xFF0F1115)
    );

    companion object {
        val Default = OCEAN
    }
}
