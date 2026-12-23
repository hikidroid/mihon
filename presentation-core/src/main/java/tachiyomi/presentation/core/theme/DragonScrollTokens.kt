package tachiyomi.presentation.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class DragonPalette(
    val isDark: Boolean,
    val bg: Color,
    val surf: Color,
    val surf2: Color,
    val parch: Color,
    val parch2: Color,
    val gold: Color,
    val goldHi: Color,
    val goldMid: Color,
    val goldLo: Color,
    val goldLine: Color,
    val acc: Color,
    val accHi: Color,
    val accSoft: Color,
    val scaleHi: Color,
    val scaleLo: Color,
    val wingHi: Color,
    val wingLo: Color,
    val ribbonInk: Color,
    val text: Color,
    val mute: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val emerald: Color,
    val steel: Color,
)

private val DragonLightPalette = DragonPalette(
    isDark = false,
    bg = Color(0xFFF2E4C8),
    surf = Color(0xFFFBF2DF),
    surf2 = Color(0xFFEAD9B7),
    parch = Color(0xFFFBF2DC),
    parch2 = Color(0xFFEFE0BD),
    gold = Color(0xFFC88A1A),
    goldHi = Color(0xFFF6DC88),
    goldMid = Color(0xFFD9A02E),
    goldLo = Color(0xFF8D5B0F),
    goldLine = Color(0x73B8821C),
    acc = Color(0xFFA62418),
    accHi = Color(0xFFC93425),
    accSoft = Color(0xFFF2D5CB),
    scaleHi = Color(0xFFD93829),
    scaleLo = Color(0xFF7E170F),
    wingHi = Color(0xFFFDF7EA),
    wingLo = Color(0xFFE7D4AF),
    ribbonInk = Color(0xFF251109),
    text = Color(0xFF28140F),
    mute = Color(0xFF735C49),
    badgeBg = Color(0xD61B100E),
    badgeText = Color(0xFFFAF0DA),
    emerald = Color(0xFF1F7A5C),
    steel = Color(0xFF2F5D8C),
)

private val DragonDarkPalette = DragonPalette(
    isDark = true,
    bg = Color(0xFF110908),
    surf = Color(0xFF1B100E),
    surf2 = Color(0xFF261714),
    parch = Color(0xFF221412),
    parch2 = Color(0xFF190E0C),
    gold = Color(0xFFE6B64A),
    goldHi = Color(0xFFFBE295),
    goldMid = Color(0xFFCC942B),
    goldLo = Color(0xFF7D5211),
    goldLine = Color(0x61E6B64A),
    acc = Color(0xFFE84A3C),
    accHi = Color(0xFFFF6657),
    accSoft = Color(0xFF3B1612),
    scaleHi = Color(0xFFE84A3C),
    scaleLo = Color(0xFF6E120C),
    wingHi = Color(0xFF35221E),
    wingLo = Color(0xFF1E1210),
    ribbonInk = Color(0xFF251109),
    text = Color(0xFFF4E7D7),
    mute = Color(0xFFB29A8A),
    badgeBg = Color(0xDE1B100E),
    badgeText = Color(0xFFFAF0DA),
    emerald = Color(0xFF5FD1A4),
    steel = Color(0xFF6FA5DA),
)

val dragonPalette: DragonPalette
    @Composable
    get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        DragonDarkPalette
    } else {
        DragonLightPalette
    }

val DragonTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.25.sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.15.sp,
        ),
        titleLarge = base.titleLarge.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.15.sp,
        ),
        titleMedium = base.titleMedium.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.15.sp,
        ),
    )
}
