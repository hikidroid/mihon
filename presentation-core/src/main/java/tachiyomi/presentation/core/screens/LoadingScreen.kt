package tachiyomi.presentation.core.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.DragonDiamond
import tachiyomi.presentation.core.theme.dragonPalette

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val palette = dragonPalette
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            color = palette.acc,
            trackColor = palette.goldLine,
        )
        DragonDiamond(
            size = 8.dp,
            fillColor = palette.gold,
            borderColor = palette.acc,
        )
    }
}
