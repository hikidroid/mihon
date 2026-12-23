package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for the Dragon Scroll theme (aligned with index.html).
 * Dark ("Dragon lair"): ember crimson and imperial gold on deep obsidian mahogany.
 * Light ("Light scroll"): vermilion seal and antique gold on warm aged parchment.
 *
 * Key colors:
 * Primary #E84A3C (dark) / #A62418 (light)
 * Secondary #E6B64A (dark) / #C88A1A (light)
 * Tertiary #5FD1A4 (dark) / #1F7A5C (light)
 */
internal object DragonColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFE84A3C),
        onPrimary = Color(0xFF1A0807),
        primaryContainer = Color(0xFF5E1610),
        onPrimaryContainer = Color(0xFFFFDAD4),
        secondary = Color(0xFFE6B64A), // Unread badge & gold accents
        onSecondary = Color(0xFF251109), // Unread badge ink
        secondaryContainer = Color(0xFF4B350C), // Navigation bar selector pill & progress indicator
        onSecondaryContainer = Color(0xFFFBE295), // Navigation bar selected icon
        tertiary = Color(0xFF5FD1A4), // Downloaded badge
        onTertiary = Color(0xFF00382A), // Downloaded badge text
        tertiaryContainer = Color(0xFF14261F),
        onTertiaryContainer = Color(0xFFB5F2DA),
        error = Color(0xFFFF7F73),
        onError = Color(0xFF410002),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF110908),
        onBackground = Color(0xFFF4E7D7),
        surface = Color(0xFF110908),
        onSurface = Color(0xFFF4E7D7),
        surfaceVariant = Color(0xFF261714), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFB29A8A),
        outline = Color(0xFF6B4638),
        outlineVariant = Color(0xFF3D2621),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFFF4E7D7),
        inverseOnSurface = Color(0xFF28140F),
        inversePrimary = Color(0xFFA62418),
        surfaceDim = Color(0xFF0C0605),
        surfaceBright = Color(0xFF35221E),
        surfaceContainerLowest = Color(0xFF0C0605),
        surfaceContainerLow = Color(0xFF190E0C),
        surfaceContainer = Color(0xFF1B100E), // Navigation bar background
        surfaceContainerHigh = Color(0xFF221412),
        surfaceContainerHighest = Color(0xFF2A1916),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFFA62418),
        onPrimary = Color(0xFFFBF3E4),
        primaryContainer = Color(0xFFF2D5CB),
        onPrimaryContainer = Color(0xFF400400),
        secondary = Color(0xFFC88A1A), // Unread badge & gold accents
        onSecondary = Color(0xFF251109), // Unread badge ink
        secondaryContainer = Color(0xFFF6DC88), // Navigation bar selector pill & progress indicator
        onSecondaryContainer = Color(0xFF28140F), // Navigation bar selected icon
        tertiary = Color(0xFF1F7A5C), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFDCE9DF),
        onTertiaryContainer = Color(0xFF0A2E21),
        error = Color(0xFFA8261A),
        onError = Color(0xFFFCF9F2),
        errorContainer = Color(0xFFF2D5CB),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF2E4C8),
        onBackground = Color(0xFF28140F),
        surface = Color(0xFFF2E4C8),
        onSurface = Color(0xFF28140F),
        surfaceVariant = Color(0xFFEAD9B7), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF735C49),
        outline = Color(0xFFB08E50),
        outlineVariant = Color(0xFFD5BF94),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF28140F),
        inverseOnSurface = Color(0xFFFBF2DF),
        inversePrimary = Color(0xFFE84A3C),
        surfaceDim = Color(0xFFE3D1AC),
        surfaceBright = Color(0xFFFBF2DF),
        surfaceContainerLowest = Color(0xFFFDF7EA),
        surfaceContainerLow = Color(0xFFFBF2DF),
        surfaceContainer = Color(0xFFF3E6CC), // Navigation bar background
        surfaceContainerHigh = Color(0xFFEFE0BD),
        surfaceContainerHighest = Color(0xFFEAD9B7),
    )
}
