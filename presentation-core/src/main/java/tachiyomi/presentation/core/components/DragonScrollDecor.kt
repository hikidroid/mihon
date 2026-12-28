package tachiyomi.presentation.core.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tachiyomi.presentation.core.theme.dragonPalette
import kotlin.math.ceil

/**
 * Draws the subtle Seigaiha / Dragon Scale overlapping arc lattice and top ember glow
 * across the Dragon Scroll canvas background.
 */
@Composable
fun Modifier.dragonScaleBackground(): Modifier {
    val palette = dragonPalette
    val arcCrimson = if (palette.isDark) {
        Color(
            0xFFE84A3C,
        ).copy(alpha = 0.065f)
    } else {
        Color(0xFFA8261A).copy(alpha = 0.085f)
    }
    val arcGold = if (palette.isDark) Color(0xFFF2C14E).copy(alpha = 0.06f) else Color(0xFFC88A1A).copy(alpha = 0.075f)
    val topGlow = if (palette.isDark) Color(0xFFE84A3C).copy(alpha = 0.08f) else Color(0xFFA8261A).copy(alpha = 0.06f)

    return this.drawBehind {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(topGlow, Color.Transparent),
                center = Offset(size.width * 0.62f, -size.height * 0.05f),
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
        )

        val tileW = 48.dp.toPx()
        val tileH = 30.dp.toPx()
        val radiusOuter = 12.dp.toPx()
        val radiusInner = 8.dp.toPx()
        val strokeWidth = 1.dp.toPx()

        val cols = ceil(size.width / tileW).toInt() + 2
        val rows = ceil(size.height / tileH).toInt() + 2

        for (row in -1..rows) {
            val y = row * tileH
            val rowOffset = if (row % 2 == 0) 0f else tileW * 0.5f
            for (col in -1..cols) {
                val cx = col * tileW + rowOffset
                drawArc(
                    color = if (palette.isDark) arcGold else arcCrimson,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - radiusOuter, y - radiusOuter),
                    size = Size(radiusOuter * 2f, radiusOuter * 2f),
                    style = Stroke(width = strokeWidth),
                )
                drawArc(
                    color = if (palette.isDark) arcCrimson else arcGold,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - radiusInner, y - radiusInner),
                    size = Size(radiusInner * 2f, radiusInner * 2f),
                    style = Stroke(width = strokeWidth),
                )
            }
        }
    }
}

/**
 * Draws the 3dp imperial gold-crimson-gold top trim bar (from `aside::before`).
 */
@Composable
fun Modifier.dragonTopTrimBar(thickness: Dp = 3.dp): Modifier {
    val palette = dragonPalette
    return this.drawWithContent {
        drawContent()
        val h = thickness.toPx()
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.goldLo,
                    palette.goldHi,
                    palette.acc,
                    palette.goldHi,
                    palette.goldLo,
                ),
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, h),
        )
    }
}

/**
 * Draws a parchment/obsidian scroll panel with metallic gold border, optional crimson accent bar,
 * and subtle gold L-shaped corner bracket (from `.cl-card` & `.panel`).
 */
@Composable
fun Modifier.dragonScrollPanel(
    shape: Shape = RoundedCornerShape(10.dp),
    accentTop: Boolean = false,
    accentStart: Boolean = false,
    cornerBracket: Boolean = true,
): Modifier {
    val palette = dragonPalette
    val bgBrush = Brush.linearGradient(
        colors = listOf(palette.surf, palette.parch2.copy(alpha = if (palette.isDark) 0.55f else 0.7f)),
    )
    return this
        .clip(shape)
        .background(bgBrush)
        .border(width = 1.dp, color = palette.goldLine, shape = shape)
        .drawWithContent {
            drawContent()
            if (accentTop) {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(palette.acc, palette.gold)),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 3.dp.toPx()),
                )
            }
            if (accentStart) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(palette.accHi, palette.acc)),
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height),
                )
            }
            if (cornerBracket) {
                val inset = 7.dp.toPx()
                val arm = 9.dp.toPx()
                val stroke = 1.25.dp.toPx()
                val bracketColor = palette.gold.copy(alpha = 0.65f)
                drawLine(
                    color = bracketColor,
                    start = Offset(size.width - inset - arm, inset),
                    end = Offset(size.width - inset, inset),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = bracketColor,
                    start = Offset(size.width - inset, inset),
                    end = Offset(size.width - inset, inset + arm),
                    strokeWidth = stroke,
                )
            }
        }
}

/**
 * Rotated imperial diamond ornament (from `.kicker::before` / `.ph::after`).
 */
@Composable
fun DragonDiamond(
    modifier: Modifier = Modifier,
    size: Dp = 7.dp,
    fillColor: Color = dragonPalette.gold,
    borderColor: Color = dragonPalette.acc,
) {
    Canvas(modifier = modifier.size(size)) {
        rotate(45f) {
            drawRect(color = fillColor)
            drawRect(
                color = borderColor,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

/**
 * Scroll-rod double-line divider with leading/centered crimson-gold diamond (from `.ph` in index.html).
 */
@Composable
fun DragonScrollRodDivider(
    modifier: Modifier = Modifier,
    centerDiamond: Boolean = false,
) {
    val palette = dragonPalette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
        contentAlignment = if (centerDiamond) Alignment.Center else Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val y1 = size.height * 0.42f
            val y2 = y1 + 3.dp.toPx()
            drawLine(
                color = palette.goldLine,
                start = Offset(0f, y1),
                end = Offset(size.width, y1),
                strokeWidth = 1.25.dp.toPx(),
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.acc.copy(alpha = 0.6f),
                        palette.gold.copy(alpha = 0.5f),
                        Color.Transparent,
                    ),
                ),
                start = Offset(0f, y2),
                end = Offset(size.width, y2),
                strokeWidth = 1.dp.toPx(),
            )
        }
        DragonDiamond(
            size = 7.dp,
            fillColor = palette.gold,
            borderColor = palette.acc,
        )
    }
}

/**
 * Top-center Dragon Crown Finial with ruby gem (translated from `DC_CREST` in index.html).
 */
@Composable
fun DragonCrownCrest(modifier: Modifier = Modifier) {
    val palette = dragonPalette
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun pt(x: Float, y: Float) = Offset(x / 96f * w, y / 28f * h)

        val outerCrown = Path().apply {
            moveTo(pt(10f, 23f).x, pt(10f, 23f).y)
            lineTo(pt(28f, 12f).x, pt(28f, 12f).y)
            lineTo(pt(40f, 16f).x, pt(40f, 16f).y)
            lineTo(pt(48f, 2f).x, pt(48f, 2f).y)
            lineTo(pt(56f, 16f).x, pt(56f, 16f).y)
            lineTo(pt(68f, 12f).x, pt(68f, 12f).y)
            lineTo(pt(86f, 23f).x, pt(86f, 23f).y)
            lineTo(pt(66f, 26f).x, pt(66f, 26f).y)
            lineTo(pt(30f, 26f).x, pt(30f, 26f).y)
            close()
        }
        drawPath(path = outerCrown, color = palette.goldMid)
        drawPath(
            path = outerCrown,
            color = palette.goldLo,
            style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round),
        )

        val highlightCrown = Path().apply {
            moveTo(pt(28f, 12f).x, pt(28f, 12f).y)
            lineTo(pt(40f, 16f).x, pt(40f, 16f).y)
            lineTo(pt(48f, 2f).x, pt(48f, 2f).y)
            lineTo(pt(56f, 16f).x, pt(56f, 16f).y)
            lineTo(pt(68f, 12f).x, pt(68f, 12f).y)
            lineTo(pt(56f, 19f).x, pt(56f, 19f).y)
            lineTo(pt(48f, 10f).x, pt(48f, 10f).y)
            lineTo(pt(40f, 19f).x, pt(40f, 19f).y)
            close()
        }
        drawPath(path = highlightCrown, color = palette.goldHi)

        val ruby = Path().apply {
            moveTo(pt(48f, 8f).x, pt(48f, 8f).y)
            lineTo(pt(54f, 17f).x, pt(54f, 17f).y)
            lineTo(pt(48f, 25f).x, pt(48f, 25f).y)
            lineTo(pt(42f, 17f).x, pt(42f, 17f).y)
            close()
        }
        drawPath(path = ruby, color = palette.accHi)
        drawPath(
            path = ruby,
            color = palette.goldHi,
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
        )

        val rubySheen = Path().apply {
            moveTo(pt(48f, 11f).x, pt(48f, 11f).y)
            lineTo(pt(51f, 16f).x, pt(51f, 16f).y)
            lineTo(pt(48f, 19f).x, pt(48f, 19f).y)
            lineTo(pt(45f, 16f).x, pt(45f, 16f).y)
            close()
        }
        drawPath(path = rubySheen, color = Color(0xFFFFE6D6).copy(alpha = 0.78f))
    }
}

/**
 * Flanking Dragon Scales & Wing Plumes behind the relic card (translated from `DC_AURA` in index.html).
 */
@Composable
fun DragonRelicAura(modifier: Modifier = Modifier) {
    val palette = dragonPalette
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.dp.toPx()
        fun pt(x: Float, y: Float) = Offset(x / 220f * w, y / 330f * h)

        fun drawPolygon(points: List<Pair<Float, Float>>, fill: Color, border: Color? = palette.gold) {
            val path = Path().apply {
                val first = pt(points.first().first, points.first().second)
                moveTo(first.x, first.y)
                for (i in 1 until points.size) {
                    val p = pt(points[i].first, points[i].second)
                    lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(path = path, color = fill)
            if (border != null) {
                drawPath(
                    path = path,
                    color = border,
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
            }
        }

        // Top-left crimson scales
        drawPolygon(listOf(16f to 16f, 1f to 3f, 11f to 26f), palette.scaleHi)
        drawPolygon(listOf(15f to 24f, 6f to 11f, 12f to 26f), palette.scaleLo.copy(alpha = 0.75f), border = null)
        drawPolygon(listOf(15f to 32f, 0f to 21f, 12f to 46f), palette.scaleHi)
        drawPolygon(listOf(14f to 50f, 3f to 43f, 13f to 64f), palette.scaleLo)

        // Left wing plume + crimson ribs
        drawPolygon(
            listOf(14f to 170f, 1f to 182f, 8f to 204f, 2f to 218f, 9f to 238f, 4f to 254f, 14f to 282f),
            palette.wingHi,
        )
        listOf(
            (14f to 190f) to (5f to 196f),
            (14f to 218f) to (6f to 224f),
            (14f to 248f) to (7f to 254f),
        ).forEach { (a, b) ->
            drawLine(
                palette.acc,
                pt(a.first, a.second),
                pt(b.first, b.second),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        // Right wing plume + crimson ribs
        drawPolygon(
            listOf(206f to 108f, 219f to 124f, 212f to 148f, 218f to 168f, 211f to 192f, 216f to 212f, 206f to 242f),
            palette.wingHi,
        )
        listOf(
            (206f to 132f) to (215f to 138f),
            (206f to 164f) to (214f to 170f),
            (206f to 196f) to (213f to 202f),
        ).forEach { (a, b) ->
            drawLine(
                palette.acc,
                pt(a.first, a.second),
                pt(b.first, b.second),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        // Bottom corner scales
        drawPolygon(listOf(16f to 320f, 4f to 329f, 24f to 325f), palette.scaleHi)
        drawPolygon(listOf(204f to 320f, 216f to 329f, 196f to 325f), palette.scaleHi)
    }
}

/**
 * Curved metallic gold Dragon-Scroll Title Ribbon (from `.dc-ribbon` in index.html).
 */
@Composable
fun DragonTitleRibbon(
    title: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    minLines: Int = 1,
    fontSize: TextUnit = 11.5.sp,
) {
    val palette = dragonPalette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                val peak = 4.dp.toPx().coerceAtMost(h * 0.16f)
                val insetX = 2.dp.toPx()

                val ribbonPath = Path().apply {
                    moveTo(0f, peak)
                    lineTo(w * 0.5f, 0f)
                    lineTo(w, peak)
                    lineTo(w - insetX, h)
                    lineTo(w * 0.5f, h - peak * 0.72f)
                    lineTo(insetX, h)
                    close()
                }
                drawPath(
                    path = ribbonPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF9E39A),
                            Color(0xFFDFAA3A),
                            Color(0xFFB87B16),
                        ),
                    ),
                )
                // Top highlight
                drawLine(
                    color = Color(0xFFFFF1BA),
                    start = Offset(0f, peak),
                    end = Offset(w * 0.5f, 0f),
                    strokeWidth = 1.25.dp.toPx(),
                )
                drawLine(
                    color = Color(0xFFFFF1BA),
                    start = Offset(w * 0.5f, 0f),
                    end = Offset(w, peak),
                    strokeWidth = 1.25.dp.toPx(),
                )
                // Bottom border shadow
                drawLine(
                    color = Color(0xFF7A4B0A),
                    start = Offset(insetX, h),
                    end = Offset(w * 0.5f, h - peak * 0.72f),
                    strokeWidth = 1.25.dp.toPx(),
                )
                drawLine(
                    color = Color(0xFF7A4B0A),
                    start = Offset(w * 0.5f, h - peak * 0.72f),
                    end = Offset(w - insetX, h),
                    strokeWidth = 1.25.dp.toPx(),
                )
                // Inner hairline rules
                val ruleOffset = 2.5.dp.toPx()
                drawLine(
                    color = Color(0x597A4B0A),
                    start = Offset(6.dp.toPx(), peak + ruleOffset),
                    end = Offset(w * 0.5f, ruleOffset),
                    strokeWidth = 0.8.dp.toPx(),
                )
                drawLine(
                    color = Color(0x597A4B0A),
                    start = Offset(w * 0.5f, ruleOffset),
                    end = Offset(w - 6.dp.toPx(), peak + ruleOffset),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = palette.ribbonInk,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            lineHeight = (fontSize.value + 3f).sp,
            minLines = minLines,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall.copy(
                shadow = Shadow(
                    color = Color(0x8CFFf4CC),
                    offset = Offset(0f, 1f),
                    blurRadius = 0f,
                ),
            ),
        )
    }
}

/**
 * Lower parchment plaque with radiating golden Dragon Seal sunburst lines (from `.dc-foot`).
 */
@Composable
fun DragonSunburstPlaque(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = dragonPalette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.parch)
            .drawBehind {
                val origin = Offset(size.width * 0.5f, size.height)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.gold.copy(alpha = 0.14f), Color.Transparent),
                        center = origin,
                        radius = size.width * 0.8f,
                    ),
                )
                val rayColor = palette.gold.copy(alpha = 0.15f)
                val rayStroke = 0.9.dp.toPx()
                val targets = listOf(
                    Offset(0f, size.height * 0.2f),
                    Offset(size.width * 0.18f, 0f),
                    Offset(size.width * 0.35f, 0f),
                    Offset(size.width * 0.5f, 0f),
                    Offset(size.width * 0.65f, 0f),
                    Offset(size.width * 0.82f, 0f),
                    Offset(size.width, size.height * 0.2f),
                )
                targets.forEach { target ->
                    drawLine(
                        color = rayColor,
                        start = origin,
                        end = target,
                        strokeWidth = rayStroke,
                    )
                }
                drawLine(
                    color = palette.goldLine,
                    start = Offset.Zero,
                    end = Offset(size.width, 0f),
                    strokeWidth = 0.8.dp.toPx(),
                )
            },
        content = content,
    )
}

/**
 * Imperial section header row with leading diamond ornament and fading gold rule.
 */
@Composable
fun DragonKickerHeader(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = dragonPalette.acc,
) {
    val palette = dragonPalette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DragonDiamond(
            size = 7.dp,
            fillColor = palette.gold,
            borderColor = palette.acc,
        )
        Text(
            text = text,
            modifier = Modifier.padding(start = 8.dp, end = 10.dp),
            color = textColor,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(1.dp),
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.goldLine, Color.Transparent),
                ),
                start = Offset.Zero,
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}
