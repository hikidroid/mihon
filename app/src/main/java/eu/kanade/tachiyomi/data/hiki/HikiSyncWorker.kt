package eu.kanade.tachiyomi.data.hiki

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.jsonMime
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import okhttp3.CacheControl
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.history.interactor.GetHistory
import tachiyomi.domain.manga.interactor.GetFavorites
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaStatus
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Pushes the library (favorites) to the Supabase "library" table of the personal website.
 *
 * - New titles are inserted with a guessed type, a status derived from reading progress and the cover URL.
 * - Titles that already exist only get their last read chapter and status updated, so ratings, notes,
 *   satisfaction and manual edits made on the website are never overwritten. Statuses "dropped" and "hold"
 *   set on the website are kept as they are.
 */
class HikiSyncWorker(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var preferences: HikiSyncPreferences

    @Inject private lateinit var getFavorites: GetFavorites

    @Inject private lateinit var getChaptersByMangaId: GetChaptersByMangaId

    @Inject private lateinit var getHistory: GetHistory

    @Inject private lateinit var networkHelper: NetworkHelper

    @Inject private lateinit var json: Json

    private data class Existing(val id: Long?, val status: String?, val chapter: String?)

    override suspend fun doWork(): Result {
        graph.inject(this)

        return try {
            val summary = withContext(Dispatchers.IO) { sync() }
            preferences.lastSync.set("${now()}: $summary")
            Result.success()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
            preferences.lastSync.set("${now()}: failed (${e.message})")
            Result.failure()
        }
    }

    private suspend fun sync(): String {
        val baseUrl = preferences.supabaseUrl.get().trim().trimEnd('/')
        val key = preferences.supabaseKey.get().trim()
        val email = preferences.email.get().trim()
        val password = preferences.password.get()
        if (baseUrl.isEmpty() || key.isEmpty() || email.isEmpty() || password.isEmpty()) {
            throw IOException("fill in URL, key, email and password first")
        }

        val token = login(baseUrl, key, email, password)
        val existing = fetchExisting(baseUrl, key, token)

        val newRows = mutableListOf<JsonObject>()
        var updated = 0

        val favorites = getFavorites.await()
        val chaptersByManga = mutableMapOf<Long, List<Chapter>>()

        for (manga in favorites) {
            val chapters = getChaptersByMangaId.await(manga.id)
            chaptersByManga[manga.id] = chapters
            val readCount = chapters.count { it.read }
            val unreadCount = chapters.size - readCount
            val lastRead = chapters
                .filter { it.read && it.isRecognizedNumber }
                .maxOfOrNull { it.chapterNumber }
            val chapterText = lastRead?.let { "Ch " + formatChapter(it) }

            val derivedStatus = when {
                readCount == 0 -> "plan"
                unreadCount == 0 &&
                    (manga.status == MangaStatus.Completed || manga.status == MangaStatus.PublishingFinished) -> "done"
                else -> "continue"
            }

            val current = existing[manga.id]
            if (current == null) {
                newRows += buildJsonObject {
                    put("mihon_id", manga.id)
                    put("title", manga.title)
                    put("type", guessType(manga))
                    put("status", derivedStatus)
                    put("chapter", chapterText)
                    put("cover_url", manga.thumbnailUrl?.takeIf { it.startsWith("http") })
                }
            } else {
                val keepStatus = current.status == "dropped" || current.status == "hold"
                val status = if (keepStatus) current.status.orEmpty() else derivedStatus
                val chapterChanged = chapterText != null && chapterText != current.chapter
                if (status != current.status || chapterChanged) {
                    patch(baseUrl, key, token, manga.id, status, if (chapterChanged) chapterText else null)
                    updated++
                }
            }
        }

        newRows.chunked(100).forEach { insert(baseUrl, key, token, it) }

        // Reading time and per-chapter history. A failure here must not hide the library sync above.
        val libraryRows = if (newRows.isEmpty()) existing else fetchExisting(baseUrl, key, token)
        val historySummary = try {
            syncHistory(baseUrl, key, token, favorites, chaptersByManga, libraryRows)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
            "history failed (${e.message})"
        }
        return "synced (${newRows.size} new, $updated updated), $historySummary"
    }

    private suspend fun login(baseUrl: String, key: String, email: String, password: String): String {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString().toRequestBody(jsonMime)
        val request = builder("$baseUrl/auth/v1/token?grant_type=password", key).post(body).build()
        val text = try {
            call(request)
        } catch (e: IOException) {
            throw IOException("login failed, check email and password: ${e.message}")
        }
        return json.parseToJsonElement(text).jsonObject["access_token"]?.jsonPrimitive?.contentOrNull
            ?: throw IOException("login failed, no access token")
    }

    private suspend fun fetchExisting(baseUrl: String, key: String, token: String): Map<Long, Existing> {
        val result = mutableMapOf<Long, Existing>()
        var offset = 0
        while (true) {
            val url = "$baseUrl/rest/v1/library?select=id,mihon_id,status,chapter" +
                "&mihon_id=not.is.null&order=mihon_id&limit=$PAGE_SIZE&offset=$offset"
            val rows = json.parseToJsonElement(call(builder(url, key, token).get().build())).jsonArray
            for (row in rows) {
                val obj = row.jsonObject
                val id = obj["mihon_id"]?.jsonPrimitive?.longOrNull ?: continue
                result[id] = Existing(
                    id = obj["id"]?.jsonPrimitive?.longOrNull,
                    status = obj["status"]?.jsonPrimitive?.contentOrNull,
                    chapter = obj["chapter"]?.jsonPrimitive?.contentOrNull,
                )
            }
            if (rows.size < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return result
    }

    /**
     * Sends Mihon's reading history to Supabase:
     * - "reading_log": one row per title per day (chapters read, minutes, chapter range), replaced on every sync.
     * - "reading_history": one row per chapter with the time spent on it, upserted on every sync.
     * Mihon keeps one history entry per chapter (last read time + total time spent), so a chapter that was read
     * over several days is counted on the day it was last read.
     */
    private suspend fun syncHistory(
        baseUrl: String,
        key: String,
        token: String,
        favorites: List<Manga>,
        chaptersByManga: Map<Long, List<Chapter>>,
        libraryRows: Map<Long, Existing>,
    ): String {
        class Day(val libraryId: Long, val date: String, val totalChapters: Int) {
            var chapters = 0
            var millis = 0L
            val numbers = mutableListOf<Double>()
        }

        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val days = linkedMapOf<String, Day>()
        val chapterRows = mutableListOf<JsonObject>()

        for (manga in favorites) {
            val libraryId = libraryRows[manga.id]?.id ?: continue
            val chapters = chaptersByManga[manga.id].orEmpty()
            val byId = chapters.associateBy { it.id }
            for (history in getHistory.await(manga.id)) {
                val millis = history.readAt?.toEpochMilliseconds() ?: continue
                if (millis <= 0) continue
                val chapter = byId[history.chapterId] ?: continue
                val date = dayFormat.format(Date(millis))
                val day = days.getOrPut("${manga.id}|$date") { Day(libraryId, date, chapters.size) }
                day.chapters++
                day.millis += history.readDuration
                if (chapter.isRecognizedNumber) day.numbers += chapter.chapterNumber
                chapterRows += buildJsonObject {
                    put("library_id", libraryId)
                    put("mihon_chapter_id", history.chapterId)
                    put("chapter_number", if (chapter.isRecognizedNumber) chapter.chapterNumber else null)
                    put("chapter_name", chapter.name)
                    put("read_at", isoFormat.format(Date(millis)))
                    put("seconds", (history.readDuration / 1000).toInt())
                }
            }
        }

        val dayRows = days.map { (dayKey, day) ->
            buildJsonObject {
                put("mihon_key", "mihon:$dayKey")
                put("library_id", day.libraryId)
                put("chapters", day.chapters)
                put("minutes", ((day.millis + 30_000) / 60_000).toInt())
                put("read_on", day.date)
                put("chapter_read", chapterRange(day.numbers))
                put("total_chapters", day.totalChapters)
            }
        }

        // Never wipe earlier synced days when this device has no history at all.
        if (dayRows.isNotEmpty()) {
            val delete = builder("$baseUrl/rest/v1/reading_log?mihon_key=not.is.null", key, token)
                .header("Prefer", "return=minimal")
                .delete()
                .build()
            call(delete)
            dayRows.chunked(500).forEach { postRows(baseUrl, key, token, "reading_log", "return=minimal", it) }
        }
        chapterRows.chunked(500).forEach {
            postRows(
                baseUrl,
                key,
                token,
                "reading_history?on_conflict=mihon_chapter_id",
                "resolution=merge-duplicates,return=minimal",
                it,
            )
        }
        return "history: ${dayRows.size} days, ${chapterRows.size} chapters"
    }

    private suspend fun postRows(
        baseUrl: String,
        key: String,
        token: String,
        path: String,
        prefer: String,
        rows: List<JsonObject>,
    ) {
        val request = builder("$baseUrl/rest/v1/$path", key, token)
            .header("Prefer", prefer)
            .post(JsonArray(rows).toString().toRequestBody(jsonMime))
            .build()
        call(request)
    }

    private fun chapterRange(numbers: List<Double>): String? {
        if (numbers.isEmpty()) return null
        val low = numbers.min()
        val high = numbers.max()
        return if (low == high) "Ch ${formatChapter(low)}" else "Ch ${formatChapter(low)}-${formatChapter(high)}"
    }

    private suspend fun insert(baseUrl: String, key: String, token: String, rows: List<JsonObject>) {
        val request = builder("$baseUrl/rest/v1/library?on_conflict=mihon_id", key, token)
            .header("Prefer", "resolution=ignore-duplicates,return=minimal")
            .post(JsonArray(rows).toString().toRequestBody(jsonMime))
            .build()
        call(request)
    }

    private suspend fun patch(
        baseUrl: String,
        key: String,
        token: String,
        mangaId: Long,
        status: String,
        chapter: String?,
    ) {
        val body = buildJsonObject {
            put("status", status)
            if (chapter != null) put("chapter", chapter)
        }
        val request = builder("$baseUrl/rest/v1/library?mihon_id=eq.$mangaId", key, token)
            .header("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMime))
            .build()
        call(request)
    }

    private fun builder(url: String, key: String, token: String? = null): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("apikey", key)
            .cacheControl(CacheControl.FORCE_NETWORK)
        if (token != null) builder.header("Authorization", "Bearer $token")
        return builder
    }

    private suspend fun call(request: Request): String {
        networkHelper.client.newCall(request).await().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} ${text.take(200)}")
            return text
        }
    }

    private fun guessType(manga: Manga): String {
        val genres = manga.genre.orEmpty().map { it.lowercase() }
        return when {
            genres.any { it.contains("novel") } -> "novel"
            genres.any { it.contains("manhua") } -> "manhua"
            genres.any { it.contains("manhwa") || it.contains("webtoon") || it.contains("long strip") } -> "manhwa"
            else -> "manga"
        }
    }

    private fun formatChapter(number: Double): String {
        return if (number % 1.0 == 0.0) number.toLong().toString() else number.toString()
    }

    private fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

    companion object {
        private const val PAGE_SIZE = 1000
        private const val TAG_AUTO = "HikiSync"
        private const val TAG_MANUAL = "$TAG_AUTO:manual"

        private val constraints = Constraints(requiredNetworkType = NetworkType.CONNECTED)

        fun setupTask(context: Context, prefInterval: Int? = null) {
            val interval = prefInterval ?: context.appGraph.hikiSyncPreferences.intervalHours.get()
            if (interval > 0) {
                val request = PeriodicWorkRequestBuilder<HikiSyncWorker>(
                    interval.toLong(),
                    TimeUnit.HOURS,
                    10,
                    TimeUnit.MINUTES,
                )
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
                    .addTag(TAG_AUTO)
                    .setConstraints(constraints)
                    .build()
                context.workManager.enqueueUniquePeriodicWork(TAG_AUTO, ExistingPeriodicWorkPolicy.UPDATE, request)
            } else {
                context.workManager.cancelUniqueWork(TAG_AUTO)
            }
        }

        fun startNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<HikiSyncWorker>()
                .addTag(TAG_MANUAL)
                .setConstraints(constraints)
                .build()
            context.workManager.enqueueUniqueWork(TAG_MANUAL, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
