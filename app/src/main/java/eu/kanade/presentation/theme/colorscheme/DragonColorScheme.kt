package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for the Dragon Scroll theme.
 * Dark: ember red and dragon gold on a warm near-black. Light: vermilion and gold on parchment.
 *
 * Key colors:
 * Primary #FF5A4D (dark) / #A62A1C (light)
 * Secondary #F2C14E (dark) / #7A5900 (light)
 * Tertiary #5FD1A4 (dark) / #00694F (light)
 */
internal object DragonColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFFF5A4D),
        onPrimary = Color(0xFF3A0600),
        primaryContainer = Color(0xFF8F1D12),
        onPrimaryContainer = Color(0xFFFFE3DE),
        secondary = Color(0xFFF2C14E), // Unread badge
        onSecondary = Color(0xFF3B2A00), // Unread badge text
        secondaryContainer = Color(0xFF5E4600), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFFFFE9A8), // Navigation bar selected icon
        tertiary = Color(0xFF5FD1A4), // Downloaded badge
        onTertiary = Color(0xFF00382A), // Downloaded badge text
        tertiaryContainer = Color(0xFF00513C),
        onTertiaryContainer = Color(0xFFB5F2DA),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF160D0C),
        onBackground = Color(0xFFF1DFDC),
        surface = Color(0xFF160D0C),
        onSurface = Color(0xFFF1DFDC),
        surfaceVariant = Color(0xFF53433F), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFD8C2BD),
        outline = Color(0xFFA08C87),
        outlineVariant = Color(0xFF53433F),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFFF1DFDC),
        inverseOnSurface = Color(0xFF392E2C),
        inversePrimary = Color(0xFFB02A1B),
        surfaceDim = Color(0xFF160D0C),
        surfaceBright = Color(0xFF3E3331),
        surfaceContainerLowest = Color(0xFF100807),
        surfaceContainerLow = Color(0xFF1F1514),
        surfaceContainer = Color(0xFF241918), // Navigation bar background
        surfaceContainerHigh = Color(0xFF2F2322),
        surfaceContainerHighest = Color(0xFF3A2E2D),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFFA62A1C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDAD4),
        onPrimaryContainer = Color(0xFF400400),
        secondary = Color(0xFF7A5900), // Unread badge
        onSecondary = Color(0xFFFFFFFF), // Unread badge text
        secondaryContainer = Color(0xFFFFE08B), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFF241A00), // Navigation bar selected icon
        tertiary = Color(0xFF00694F), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFB5F2DA),
        onTertiaryContainer = Color(0xFF002117),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFBF3E6),
        onBackground = Color(0xFF231A16),
        surface = Color(0xFFFBF3E6),
        onSurface = Color(0xFF231A16),
        surfaceVariant = Color(0xFFF2E2D2), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF52443C),
        outline = Color(0xFF85746A),
        outlineVariant = Color(0xFFD7C3B7),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF382F2A),
        inverseOnSurface = Color(0xFFFFEEDD),
        inversePrimary = Color(0xFFFFB4A8),
        surfaceDim = Color(0xFFE3D8CB),
        surfaceBright = Color(0xFFFBF3E6),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7EDDF),
        surfaceContainer = Color(0xFFF2E7D8), // Navigation bar background
        surfaceContainerHigh = Color(0xFFECE1D2),
        surfaceContainerHighest = Color(0xFFE6DBCC),
    )
}
