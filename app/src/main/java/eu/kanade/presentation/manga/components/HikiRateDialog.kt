package eu.kanade.presentation.manga.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.hiki.HikiApi
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.presentation.core.theme.dragonPalette
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Rate a title (rating and satisfaction) and write a post for it, saved straight to the website.
 */
@Composable
fun HikiRateDialog(
    title: String,
    onDismissRequest: () -> Unit,
    initialTab: Int = 0,
    initialPostTitle: String = "",
) {
    val context = LocalContext.current
    val api = remember {
        val graph = context.appGraph
        HikiApi(graph.networkHelper, graph.json, graph.hikiSyncPreferences)
    }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(initialTab) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var entryId by remember { mutableStateOf<Long?>(null) }
    var rating by remember { mutableStateOf("") }
    var satisfaction by remember { mutableStateOf("") }
    var currentRating by remember { mutableStateOf<String?>(null) }
    var currentSatisfaction by remember { mutableStateOf<String?>(null) }
    var postTitle by remember { mutableStateOf(initialPostTitle) }
    var postBody by remember { mutableStateOf("") }
    var postTags by remember { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var cropRequest by remember { mutableStateOf<CropRequest?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val room = MAX_PHOTOS - photos.size
        if (room > 0 && cropRequest == null) {
            scope.launch {
                // Each picked photo is shown in the crop screen one after another.
                for (uri in uris.take(room)) {
                    val decoded = try {
                        withContext(Dispatchers.IO) { decodePhoto(context, uri) }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        message = e.message ?: "Could not read the selected image"
                        continue
                    }
                    val answer = CompletableDeferred<Bitmap?>()
                    cropRequest = CropRequest(decoded, answer)
                    val result = answer.await()
                    cropRequest = null
                    if (result != null) {
                        val bytes = withContext(Dispatchers.IO) { encodeJpeg(result) }
                        photos = photos + bytes
                    }
                }
            }
        }
    }

    LaunchedEffect(title) {
        try {
            val entry = withContext(Dispatchers.IO) { api.findEntry(title) }
            entryId = entry?.id
            if (entry == null) {
                message = "This title is not on your website yet. Run Sync now first."
            } else {
                currentRating = entry.rating?.let { formatScore(it) }
                currentSatisfaction = entry.satisfaction?.let { formatScore(it) }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            message = e.message ?: "Could not reach the website"
        }
        loading = false
    }

    val submit: () -> Unit = submit@{
        val id = entryId ?: return@submit
        val currentTab = tab
        val ratingText = rating
        val satisfactionText = satisfaction
        val titleText = postTitle
        val bodyText = postBody
        val tagsText = postTags
        val photoBytes = photos
        scope.launch {
            busy = true
            message = null
            try {
                withContext(Dispatchers.IO) {
                    if (currentTab == 0) {
                        val newRating = parseScore(ratingText, 0.0, "Rating")
                        val newSatisfaction = parseScore(satisfactionText, 1.0, "Satisfaction")
                        require(newRating != null || newSatisfaction != null) {
                            "Type a new rating or satisfaction, or close this window to keep the current ones"
                        }
                        api.saveRating(id, newRating, newSatisfaction)
                    } else {
                        require(titleText.isNotBlank()) { "Post title is required" }
                        api.createPost(id, titleText.trim(), bodyText.trim(), parseTags(tagsText), photoBytes)
                    }
                }
                context.toast(if (currentTab == 0) "Rating saved" else "Post published")
                onDismissRequest()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                message = e.message ?: "Something went wrong"
            } finally {
                busy = false
            }
        }
    }

    val palette = dragonPalette
    AlertDialog(
        onDismissRequest = { if (!busy) onDismissRequest() },
        containerColor = palette.surf,
        title = {
            Text(
                text = title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (loading) {
                    Text(text = "Loading...")
                } else if (entryId != null) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            colors = chipColors,
                            border = chipBorder,
                            label = { Text("Rate") },
                        )
                        FilterChip(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            colors = chipColors,
                            border = chipBorder,
                            label = { Text("Post") },
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (tab == 0) {
                        OutlinedTextField(
                            value = rating,
                            onValueChange = { rating = it },
                            label = { Text("Rating (0 to 10)") },
                            placeholder = { currentRating?.let { Text(it) } },
                            supportingText = {
                                Text(
                                    currentRating?.let { "Current on website: $it (leave empty to keep)" }
                                        ?: "Not rated yet",
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = satisfaction,
                            onValueChange = { satisfaction = it },
                            label = { Text("Satisfaction (1 to 10)") },
                            placeholder = { currentSatisfaction?.let { Text(it) } },
                            supportingText = {
                                Text(
                                    currentSatisfaction?.let { "Current on website: $it (leave empty to keep)" }
                                        ?: "No satisfaction yet",
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = postTitle,
                            onValueChange = { postTitle = it },
                            label = { Text("Post title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = postBody,
                            onValueChange = { postBody = it },
                            label = { Text("Write something") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = postTags,
                            onValueChange = { postTags = it },
                            label = { Text("Tags, separated by commas") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { picker.launch("image/*") },
                                enabled = !busy && photos.size < MAX_PHOTOS && cropRequest == null,
                            ) {
                                Text(text = "Add photos")
                            }
                            if (photos.isNotEmpty()) {
                                TextButton(onClick = { photos = emptyList() }, enabled = !busy) {
                                    Text(text = "Clear")
                                }
                            }
                        }
                        Text(
                            text = if (photos.isEmpty()) {
                                "No photos (up to $MAX_PHOTOS)"
                            } else {
                                "${photos.size} photo(s) ready (up to $MAX_PHOTOS)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                message?.let {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = !loading && !busy && entryId != null) {
                Text(text = if (tab == 0) "Save rating" else "Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !busy) {
                Text(text = "Close")
            }
        },
    )

    cropRequest?.let { request ->
        HikiCropDialog(bitmap = request.bitmap, onDone = { request.result.complete(it) })
    }
}

private class CropRequest(val bitmap: Bitmap, val result: CompletableDeferred<Bitmap?>)

private const val MAX_PHOTOS = 4

/** Reads a picked image and shrinks it to at most 1400 px on the long side. */
private fun decodePhoto(context: Context, uri: Uri): Bitmap {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Could not read the selected image")

    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > 2800) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Could not read the selected image")

    val scale = min(1f, 1400f / max(decoded.width, decoded.height))
    return if (scale < 1f) {
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    } else {
        decoded
    }
}

private fun encodeJpeg(bitmap: Bitmap): ByteArray {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
    return out.toByteArray()
}

private fun formatScore(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

/** Accepts a dot or a comma as the decimal separator and keeps one decimal. Empty means no value. */
private fun parseScore(text: String, min: Double, name: String): Double? {
    val clean = text.trim().replace(',', '.')
    if (clean.isEmpty()) return null
    val value = clean.toDoubleOrNull() ?: throw IllegalArgumentException("$name must be a number")
    if (value < min || value > 10.0) throw IllegalArgumentException("$name must be from ${min.toInt()} to 10")
    return Math.round(value * 10) / 10.0
}

private fun parseTags(text: String): List<String> {
    return text.split(',')
        .map { it.trim().lowercase().removePrefix("#") }
        .filter { it.isNotEmpty() }
        .distinct()
}
