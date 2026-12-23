package tachiyomi.presentation.core.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.theme.dragonPalette

@Composable
fun ListGroupHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    DragonKickerHeader(
        text = text,
        modifier = modifier.padding(
            horizontal = MaterialTheme.padding.medium,
            vertical = MaterialTheme.padding.small,
        ),
        textColor = dragonPalette.gold,
    )
}
