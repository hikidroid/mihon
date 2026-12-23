package tachiyomi.presentation.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography.header: TextStyle
    @Composable
    get() = bodyMedium.copy(
        fontFamily = FontFamily.Serif,
        color = dragonPalette.acc,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
    )
