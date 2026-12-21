package eu.kanade.tachiyomi.data.hiki

import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.jsonMime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.CacheControl
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID

/**
 * Small client for the website's Supabase tables, used to rate a title and to write a post
 * from inside the app. It logs in with the admin account saved in the Hiki's Library sync settings.
 */
class HikiApi(
    private val network: NetworkHelper,
    private val json: Json,
    private val preferences: HikiSyncPreferences,
) {

    data class Entry(val id: Long, val rating: Double?, val satisfaction: Double?)

    private class Config(val baseUrl: String, val key: String, val email: String, val password: String)

    private fun config(): Config {
        val config = Config(
            baseUrl = preferences.supabaseUrl.get().trim().trimEnd('/'),
            key = preferences.supabaseKey.get().trim(),
            email = preferences.email.get().trim(),
            password = preferences.password.get(),
        )
        if (config.baseUrl.isEmpty() || config.key.isEmpty() || config.email.isEmpty() || config.password.isEmpty()) {
            throw IOException("Fill in the Hiki's Library sync settings first (Settings > Data and storage)")
        }
        return config
    }

    /** Finds the website entry of a title: exact name first, then ignoring upper/lower case. Novels are skipped. */
    suspend fun findEntry(title: String): Entry? {
        val config = config()
        val token = login(config)
        val clean = title.trim()
        val filters = listOf("eq.$clean", "ilike." + clean.replace('%', '*').replace('_', '*'))
        for (filter in filters) {
            val url = config.baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("rest/v1/library")
                .addQueryParameter("select", "id,rating,satisfaction")
                .addQueryParameter("title", filter)
                .addQueryParameter("type", "neq.novel")
                .addQueryParameter("order", "id.asc")
                .addQueryParameter("limit", "1")
                .build()
            val rows = json.parseToJsonElement(call(builder(url, config.key, token).get().build())).jsonArray
            val row = rows.firstOrNull()?.jsonObject ?: continue
            val id = row["id"]?.jsonPrimitive?.longOrNull ?: continue
            return Entry(
                id = id,
                rating = row["rating"]?.jsonPrimitive?.doubleOrNull,
                satisfaction = row["satisfaction"]?.jsonPrimitive?.doubleOrNull,
            )
        }
        return null
    }

    suspend fun saveRating(entryId: Long, rating: Double?, satisfaction: Double?) {
        val config = config()
        val token = login(config)
        // Only the fields that were filled in are changed; a rating of 0 clears the rating.
        val body = buildJsonObject {
            if (rating != null) put("rating", if (rating > 0.0) rating else null)
            if (satisfaction != null) put("satisfaction", satisfaction)
        }
        if (body.isEmpty()) return
        val url = config.baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("rest/v1/library")
            .addQueryParameter("id", "eq.$entryId")
            .build()
        val request = builder(url, config.key, token)
            .header("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMime))
            .build()
        call(request)
    }

    /** Uploads the photos (already shrunk JPEG bytes) to the "images" bucket, then writes the post. */
    suspend fun createPost(
        entryId: Long,
        title: String,
        body: String,
        tags: List<String>,
        images: List<ByteArray> = emptyList(),
    ) {
        val config = config()
        val token = login(config)
        val urls = images.map { upload(config, token, it) }
        val payload = buildJsonObject {
            put("library_id", entryId)
            put("title", title)
            put("body", body)
            put("tags", JsonArray(tags.map { JsonPrimitive(it) }))
            put("images", JsonArray(urls.map { JsonPrimitive(it) }))
        }
        val url = config.baseUrl.toHttpUrl().newBuilder().addPathSegments("rest/v1/posts").build()
        val request = builder(url, config.key, token)
            .header("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody(jsonMime))
            .build()
        call(request)
    }

    private suspend fun upload(config: Config, token: String, bytes: ByteArray): String {
        val name = UUID.randomUUID().toString() + ".jpg"
        val url = config.baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("storage/v1/object/images/$name")
            .build()
        val request = builder(url, config.key, token)
            .post(bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()
        call(request)
        return "${config.baseUrl}/storage/v1/object/public/images/$name"
    }

    private suspend fun login(config: Config): String {
        val body = buildJsonObject {
            put("email", config.email)
            put("password", config.password)
        }.toString().toRequestBody(jsonMime)
        val url = config.baseUrl.toHttpUrl().newBuilder()
            .addPathSegments("auth/v1/token")
            .addQueryParameter("grant_type", "password")
            .build()
        val text = try {
            call(builder(url, config.key, null).post(body).build())
        } catch (e: IOException) {
            throw IOException("Login failed, check email and password: ${e.message}")
        }
        return json.parseToJsonElement(text).jsonObject["access_token"]?.jsonPrimitive?.contentOrNull
            ?: throw IOException("Login failed, no access token")
    }

    private fun builder(url: HttpUrl, key: String, token: String?): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("apikey", key)
            .cacheControl(CacheControl.FORCE_NETWORK)
        if (token != null) builder.header("Authorization", "Bearer $token")
        return builder
    }

    private suspend fun call(request: Request): String {
        network.client.newCall(request).await().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} ${text.take(200)}")
            return text
        }
    }
}
