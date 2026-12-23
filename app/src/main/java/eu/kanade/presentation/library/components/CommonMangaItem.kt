package eu.kanade.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.manga.components.MangaCover
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.BadgeGroup
import tachiyomi.presentation.core.components.DragonCrownCrest
import tachiyomi.presentation.core.components.DragonDiamond
import tachiyomi.presentation.core.components.DragonRelicAura
import tachiyomi.presentation.core.components.DragonSunburstPlaque
import tachiyomi.presentation.core.components.DragonTitleRibbon
import tachiyomi.presentation.core.components.dragonScrollPanel
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.dragonPalette
import tachiyomi.presentation.core.util.selectedBackground
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

object CommonMangaItemDefaults {
    val GridHorizontalSpacer = 6.dp
    val GridVerticalSpacer = 8.dp

    @Suppress("ConstPropertyName")
    const val BrowseFavoriteCoverAlpha = 0.34f
}

private val ContinueReadingButtonSizeSmall = 28.dp
private val ContinueReadingButtonSizeLarge = 32.dp

private val ContinueReadingButtonIconSizeSmall = 16.dp
private val ContinueReadingButtonIconSizeLarge = 20.dp

private val ContinueReadingButtonGridPadding = 6.dp
private val ContinueReadingButtonListSpacing = 8.dp

private const val GRID_SELECTED_COVER_ALPHA = 0.76f

/**
 * Layout of grid list item with title overlaying the cover in a Dragon Scroll relic frame.
 * Accepts null [title] for a cover-only view.
 */
@Composable
fun MangaCompactGridItem(
    coverData: MangaCoverModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    title: String? = null,
    onClickContinueReading: (() -> Unit)? = null,
    coverAlpha: Float = 1f,
    coverBadgeStart: @Composable (RowScope.() -> Unit)? = null,
    coverBadgeEnd: @Composable (RowScope.() -> Unit)? = null,
) {
    val palette = dragonPalette
    GridItemSelectable(
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp, start = 2.dp, end = 2.dp, bottom = 2.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.goldHi,
                                palette.goldMid,
                                palette.goldLo,
                                palette.goldHi,
                            ),
                        ),
                    )
                    .padding(2.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(
                        width = 0.8.dp,
                        color = Color(0x7328140F),
                        shape = RoundedCornerShape(7.dp),
                    )
                    .background(palette.parch),
            ) {
                MangaGridCover(
                    cover = {
                        MangaCover.Book(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isSelected) GRID_SELECTED_COVER_ALPHA else coverAlpha),
                            data = coverData,
                            shape = RoundedCornerShape(6.dp),
                        )
                    },
                    badgesStart = coverBadgeStart,
                    badgesEnd = coverBadgeEnd,
                    content = {
                        // Subtle inner gold hairline frame over artwork
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(4.dp)
                                .border(
                                    width = 0.8.dp,
                                    color = palette.goldHi.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        if (title != null) {
                            CoverTextOverlay(
                                title = title,
                                onClickContinueReading = onClickContinueReading,
                            )
                        } else if (onClickContinueReading != null) {
                            ContinueReadingButton(
                                size = ContinueReadingButtonSizeLarge,
                                iconSize = ContinueReadingButtonIconSizeLarge,
                                onClick = onClickContinueReading,
                                modifier = Modifier
                                    .padding(ContinueReadingButtonGridPadding)
                                    .align(Alignment.BottomEnd),
                            )
                        }
                    },
                )
            }

            DragonCrownCrest(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 48.dp, height = 15.dp),
            )
        }
    }
}

/**
 * Dragon Scroll ribbon overlay for [MangaCompactGridItem].
 */
@Composable
private fun BoxScope.CoverTextOverlay(
    title: String,
    onClickContinueReading: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    1f to Color(0x99180C08),
                ),
            )
            .fillMaxHeight(0.36f)
            .fillMaxWidth()
            .align(Alignment.BottomCenter),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter),
    ) {
        if (onClickContinueReading != null) {
            ContinueReadingButton(
                size = ContinueReadingButtonSizeSmall,
                iconSize = ContinueReadingButtonIconSizeSmall,
                onClick = onClickContinueReading,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = ContinueReadingButtonGridPadding, bottom = 3.dp),
            )
        }
        DragonTitleRibbon(
            title = title,
            maxLines = 2,
            minLines = 1,
            fontSize = 11.sp,
        )
    }
}

/**
 * Full Dragon Scroll Relic Card layout with flanking wing plumes, crown finial,
 * curved gold title ribbon, and sunburst parchment plaque.
 */
@Composable
fun MangaComfortableGridItem(
    coverData: MangaCoverModel,
    title: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    titleMaxLines: Int = 2,
    coverAlpha: Float = 1f,
    coverBadgeStart: (@Composable RowScope.() -> Unit)? = null,
    coverBadgeEnd: (@Composable RowScope.() -> Unit)? = null,
    onClickContinueReading: (() -> Unit)? = null,
) {
    val palette = dragonPalette
    GridItemSelectable(
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Flanking Dragon Scales & Wing Plumes behind the relic frame
            DragonRelicAura(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 2.dp),
            )

            // Main metallic gold Relic frame
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 5.dp, end = 5.dp, top = 8.dp, bottom = 3.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.goldHi,
                                palette.goldMid,
                                palette.goldLo,
                                palette.goldHi,
                            ),
                        ),
                    )
                    .padding(2.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(
                        width = 0.8.dp,
                        color = Color(0x7328140F),
                        shape = RoundedCornerShape(7.dp),
                    )
                    .background(palette.parch),
            ) {
                MangaGridCover(
                    cover = {
                        MangaCover.Book(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isSelected) GRID_SELECTED_COVER_ALPHA else coverAlpha),
                            data = coverData,
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                        )
                    },
                    badgesStart = coverBadgeStart,
                    badgesEnd = coverBadgeEnd,
                    content = {
                        // Top/bottom atmospheric art vignette + inner gold border
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color(0x2E140A08),
                                        0.22f to Color.Transparent,
                                        0.68f to Color.Transparent,
                                        1f to Color(0x88180C08),
                                    ),
                                )
                                .padding(4.dp)
                                .border(
                                    width = 0.8.dp,
                                    color = palette.goldHi.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        if (onClickContinueReading != null) {
                            ContinueReadingButton(
                                size = ContinueReadingButtonSizeLarge,
                                iconSize = ContinueReadingButtonIconSizeLarge,
                                onClick = onClickContinueReading,
                                modifier = Modifier
                                    .padding(ContinueReadingButtonGridPadding)
                                    .align(Alignment.BottomEnd),
                            )
                        }
                    },
                )

                DragonTitleRibbon(
                    title = title,
                    maxLines = titleMaxLines,
                    minLines = 2,
                    fontSize = 11.sp,
                )

                DragonSunburstPlaque(
                    modifier = Modifier.height(14.dp),
                ) {
                    DragonDiamond(
                        modifier = Modifier.align(Alignment.Center),
                        size = 5.dp,
                        fillColor = palette.gold,
                        borderColor = palette.acc,
                    )
                }
            }

            // Top-center Dragon Crown Finial
            DragonCrownCrest(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 50.dp, height = 16.dp),
            )
        }
    }
}

/**
 * Common cover layout to add contents to be drawn on top of the cover.
 */
@Composable
private fun MangaGridCover(
    modifier: Modifier = Modifier,
    cover: @Composable BoxScope.() -> Unit = {},
    badgesStart: (@Composable RowScope.() -> Unit)? = null,
    badgesEnd: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (BoxScope.() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(MangaCover.Book.ratio),
    ) {
        cover()
        content?.invoke(this)
        if (badgesStart != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(5.dp)
                    .align(Alignment.TopStart),
                content = badgesStart,
            )
        }

        if (badgesEnd != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(5.dp)
                    .align(Alignment.TopEnd),
                content = badgesEnd,
            )
        }
    }
}

/**
 * Wrapper for grid items to handle selection state, click and long click.
 */
@Composable
private fun GridItemSelectable(
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = dragonPalette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .selectedOutline(isSelected = isSelected, color = palette.gold.copy(alpha = 0.28f))
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = palette.gold,
                        shape = RoundedCornerShape(10.dp),
                    )
                } else {
                    Modifier
                },
            )
            .padding(3.dp),
    ) {
        val contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onSecondary
        } else {
            LocalContentColor.current
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * @see GridItemSelectable
 */
private fun Modifier.selectedOutline(
    isSelected: Boolean,
    color: Color,
) = drawBehind { if (isSelected) drawRect(color = color) }

/**
 * Layout of list item styled as a Dragon Scroll slip.
 */
@Composable
fun MangaListItem(
    coverData: MangaCoverModel,
    title: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    badge: @Composable (RowScope.() -> Unit),
    isSelected: Boolean = false,
    coverAlpha: Float = 1f,
    onClickContinueReading: (() -> Unit)? = null,
) {
    val palette = dragonPalette
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .dragonScrollPanel(
                shape = RoundedCornerShape(10.dp),
                accentStart = true,
                cornerBracket = false,
            )
            .selectedBackground(isSelected)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, palette.gold, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                },
            )
            .height(60.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Square(
            modifier = Modifier
                .fillMaxHeight()
                .alpha(coverAlpha),
            data = coverData,
        )
        Text(
            text = title,
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .weight(1f),
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        BadgeGroup(content = badge)
        if (onClickContinueReading != null) {
            ContinueReadingButton(
                size = ContinueReadingButtonSizeSmall,
                iconSize = ContinueReadingButtonIconSizeSmall,
                onClick = onClickContinueReading,
                modifier = Modifier.padding(start = ContinueReadingButtonListSpacing),
            )
        }
    }
}

@Composable
private fun ContinueReadingButton(
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = dragonPalette
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.accHi, palette.acc),
                ),
            )
            .border(width = 1.dp, color = palette.goldHi.copy(alpha = 0.85f), shape = shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
            contentDescription = stringResource(MR.strings.action_resume),
            tint = Color(0xFFFBF3E4),
            modifier = Modifier.size(iconSize),
        )
    }
}
