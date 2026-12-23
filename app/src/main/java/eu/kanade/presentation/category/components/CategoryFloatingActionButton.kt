package eu.kanade.presentation.category.components

import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Add
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.dragonPalette
import tachiyomi.presentation.core.util.shouldExpandFAB

@Composable
fun CategoryFloatingActionButton(
    lazyListState: LazyListState,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = dragonPalette
    val fabShape = RoundedCornerShape(14.dp)
    SmallExtendedFloatingActionButton(
        text = {
            Text(
                text = stringResource(MR.strings.action_add),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
            )
        },
        icon = { Icon(imageVector = MaterialSymbols.Rounded.Add, contentDescription = null) },
        onClick = onCreate,
        expanded = lazyListState.shouldExpandFAB(),
        shape = fabShape,
        containerColor = palette.acc,
        contentColor = Color(0xFFFBF3E4),
        modifier = modifier.border(1.2.dp, palette.goldHi.copy(alpha = 0.85f), fabShape),
    )
}
