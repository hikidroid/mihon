package tachiyomi.presentation.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val ColorScheme.active: Color
    @Composable
    get() {
        return if (background.luminance() < 0.5f) Color(0xFFE6B64A) else Color(0xFFC88A1A)
    }
