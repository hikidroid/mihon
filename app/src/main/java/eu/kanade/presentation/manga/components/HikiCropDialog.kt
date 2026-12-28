package eu.kanade.presentation.manga.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tachiyomi.presentation.core.theme.dragonPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Full screen crop step for a photo that is about to be posted.
 * Drag the box to move it, drag the gold corner to resize it, pick an aspect ratio, then press OK.
 * [onDone] receives the cropped bitmap, the untouched bitmap ("Use original") or null (cancel).
 */
@Composable
fun HikiCropDialog(
    bitmap: Bitmap,
    onDone: (Bitmap?) -> Unit,
) {
    val palette = dragonPalette
    val density = LocalDensity.current
    var ratio by remember { mutableStateOf<Float?>(null) }

    Dialog(
        onDismissRequest = { onDone(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = palette.bg) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val handlePx = with(density) { 28.dp.toPx() }
                val minSidePx = with(density) { 48.dp.toPx() }
                val availW = constraints.maxWidth.toFloat()
                val availH = constraints.maxHeight.toFloat() - with(density) { 150.dp.toPx() }
                val scale = min(availW / bitmap.width, availH / bitmap.height).coerceAtLeast(0.01f)
                val dispW = bitmap.width * scale
                val dispH = bitmap.height * scale
                val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

                fun fit(r: Float?): Rect {
                    if (r == null) return Rect(0f, 0f, dispW, dispH)
                    var w = dispW
                    var h = w / r
                    if (h > dispH) {
                        h = dispH
                        w = h * r
                    }
                    return Rect((dispW - w) / 2f, (dispH - h) / 2f, (dispW + w) / 2f, (dispH + h) / 2f)
                }

                var rect by remember(ratio, bitmap, dispW, dispH) { mutableStateOf(fit(ratio)) }

                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "Crop photo",
                        color = palette.text,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accSoft,
                            selectedLabelColor = palette.acc,
                        )
                        val chipBorder = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = palette.goldLine,
                            selectedBorderColor = palette.gold,
                        )
                        val options = listOf<Pair<String, Float?>>(
                            "Free" to null,
                            "1:1" to 1f,
                            "3:4" to 0.75f,
                            "4:3" to 4f / 3f,
                            "16:9" to 16f / 9f,
                        )
                        options.forEach { (label, value) ->
                            FilterChip(
                                selected = ratio == value,
                                onClick = { ratio = value },
                                colors = chipColors,
                                border = chipBorder,
                                label = { Text(label) },
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(modifier = Modifier.size(with(density) { dispW.toDp() }, with(density) { dispH.toDp() })) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(ratio, dispW, dispH) {
                                        var start = rect
                                        var total = Offset.Zero
                                        var resizing = false
                                        detectDragGestures(
                                            onDragStart = { position ->
                                                start = rect
                                                total = Offset.Zero
                                                val corner = Offset(rect.right, rect.bottom)
                                                resizing = (position - corner).getDistance() < handlePx * 1.5f
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                total += amount
                                                rect = if (resizing) {
                                                    val maxW = max(minSidePx, dispW - start.left)
                                                    var w = (start.width + total.x).coerceIn(minSidePx, maxW)
                                                    val fixed = ratio
                                                    var h = if (fixed != null) {
                                                        w / fixed
                                                    } else {
                                                        val maxH = max(minSidePx, dispH - start.top)
                                                        (start.height + total.y).coerceIn(minSidePx, maxH)
                                                    }
                                                    if (start.top + h > dispH) {
                                                        h = dispH - start.top
                                                        if (fixed != null) w = h * fixed
                                                    }
                                                    Rect(start.left, start.top, start.left + w, start.top + h)
                                                } else {
                                                    val dx = total.x.coerceIn(
                                                        min(0f, -start.left),
                                                        max(
                                                            0f,
                                                            dispW - start.right,
                                                        ),
                                                    )
                                                    val dy = total.y.coerceIn(
                                                        min(0f, -start.top),
                                                        max(
                                                            0f,
                                                            dispH - start.bottom,
                                                        ),
                                                    )
                                                    Rect(
                                                        start.left + dx,
                                                        start.top + dy,
                                                        start.right + dx,
                                                        start.bottom + dy,
                                                    )
                                                }
                                            },
                                        )
                                    },
                            ) {
                                val dim = Color.Black.copy(alpha = 0.55f)
                                drawRect(dim, Offset.Zero, Size(size.width, rect.top))
                                drawRect(dim, Offset(0f, rect.bottom), Size(size.width, size.height - rect.bottom))
                                drawRect(dim, Offset(0f, rect.top), Size(rect.left, rect.height))
                                drawRect(dim, Offset(rect.right, rect.top), Size(size.width - rect.right, rect.height))
                                drawRect(Color.White, rect.topLeft, rect.size, style = Stroke(width = 2.dp.toPx()))
                                drawRect(
                                    palette.gold,
                                    Offset(rect.right - handlePx, rect.bottom - handlePx),
                                    Size(handlePx, handlePx),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Drag the box to move it, drag the gold corner to resize.",
                        color = palette.text,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onDone(null) }) { Text("Cancel") }
                        TextButton(onClick = { onDone(bitmap) }) { Text("Use original") }
                        TextButton(
                            onClick = {
                                val sx = bitmap.width / dispW
                                val sy = bitmap.height / dispH
                                val x = (rect.left * sx).roundToInt().coerceIn(0, bitmap.width - 1)
                                val y = (rect.top * sy).roundToInt().coerceIn(0, bitmap.height - 1)
                                val w = (rect.width * sx).roundToInt().coerceIn(1, bitmap.width - x)
                                val h = (rect.height * sy).roundToInt().coerceIn(1, bitmap.height - y)
                                onDone(Bitmap.createBitmap(bitmap, x, y, w, h))
                            },
                        ) {
                            Text("OK")
                        }
                    }
                }
            }
        }
    }
}
