package co.resume.ui.theme

import androidx.compose.ui.graphics.Color

// Primary — near-black, used for solid pill buttons and icon accents (Rezume reference)
val InkPrimary = Color(0xFF17181C)
val OnInkPrimary = Color(0xFFFFFFFF)
val InkPrimaryContainer = Color(0xFFFFFFFF)
val OnInkPrimaryContainer = Color(0xFF17181C)

// Secondary — soft blue, used for the AI accent glow / highlights
val SkyBlue = Color(0xFF4F8EF7)
val SkyBlueContainer = Color(0xFFE7EFFE)
val OnSkyBlueContainer = Color(0xFF2E63C9)

// Tertiary — warm amber, used sparingly for tips/insights
val Amber = Color(0xFFF5A623)
val AmberContainer = Color(0xFFFFF3E0)
val OnAmberContainer = Color(0xFF8A5A00)

// Neutral surfaces (light)
val BackgroundLight = Color(0xFFFAFAFB)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceLow = Color(0xFFF7F8FA)
val SurfaceRow = Color(0xFFF1F2F5)
val SurfaceHigh = Color(0xFFE9EAEE)
val SurfaceHighest = Color(0xFFE2E3E8)
val OnSurfaceInk = Color(0xFF16171B)
val OnSurfaceMuted = Color(0xFF888D96)
val OutlineLight = Color(0xFFD8DADF)
val OutlineVariantLight = Color(0xFFE7E8EC)

val ErrorRed = Color(0xFFD92D20)
val ErrorContainer = Color(0xFFFDE8E7)
val OnErrorContainer = Color(0xFF7A1712)

// "Done"/success accent — used for completed-section checkmarks, distinct from InkPrimary
// (near-black) so a filled-in section reads as an unambiguous green check, not just a dark icon
// blending into the rest of the near-monochrome palette.
val SuccessGreen = Color(0xFF1DA34C)

// Gradient accent for hero/AI surfaces — soft sky-blue fading to near-white
val GradientStart = Color(0xFFBBD3F0)
val GradientEnd = Color(0xFFF3F6FC)

// Dark palette — same hues, inverted neutrals. Primary flips to near-white so pill buttons stay high-contrast.
val DarkBackground = Color(0xFF0F1115)
val DarkSurface = Color(0xFF1A1C21)
val DarkSurfaceLow = Color(0xFF16181C)
val DarkSurfaceHigh = Color(0xFF262930)
val DarkSurfaceHighest = Color(0xFF30333B)
val OnDarkSurface = Color(0xFFECEDF0)
val OnDarkSurfaceMuted = Color(0xFF9EA3AD)
val DarkOutline = Color(0xFF3A3D45)
val DarkOutlineVariant = Color(0xFF2A2D34)
val DarkSkyBlueContainer = Color(0xFF1E3358)
val OnDarkSkyBlueContainer = Color(0xFFBBD3F0)
val DarkAmberContainer = Color(0xFF4A3510)
val OnDarkAmberContainer = Color(0xFFFFD99A)
val DarkErrorContainer = Color(0xFF5C1E1A)
val OnDarkErrorContainer = Color(0xFFFFB4AD)
val DarkGradientStart = Color(0xFF16233A)
val DarkGradientEnd = Color(0xFF0F1115)
