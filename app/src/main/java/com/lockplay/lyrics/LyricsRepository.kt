package com.lockplay.lyrics

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "LyricsRepository"

private const val ConnectTimeoutMs = 5_000
private const val ReadTimeoutMs = 5_000

/** Not an HTTP code: what [httpGet] reports when the request never produced one. Maps to [LyricsStatus.Offline]. */
private const val TransportFailureCode = -1

/** LRCLIB has no `get` match; the one fallback is a `search` for the same track. */
private const val LrclibSearchBase = "https://lrclib.net/api/search"

// ponytail: fixed 20-entry cap with oldest-inserted eviction, not LRU — swap for a real LRU only
// if users report re-fetching tracks they just flipped away from.
private const val CacheCapacity = 20

/** RAM-only lookup cache. Each open sheet owns its cancellable request and displayed result. */
object LyricsRepository {
    private val cache = LinkedHashMap<LyricsLookup, Lyrics>()
    private var cacheGeneration = 0L

    internal suspend fun request(context: Context, lookup: LyricsLookup, enabled: Boolean): Lyrics {
        val (title, artist, album, durationMs, folderUri) = lookup
        if (!shouldFetch(enabled, title, artist)) return Lyrics.EMPTY
        val generation = synchronized(cache) {
            cache[lookup]?.let { return it }
            cacheGeneration
        }

        val result = withContext(Dispatchers.IO) {
            val local = LocalLyricsSource.lookup(
                context.applicationContext,
                title,
                artist,
                durationMs,
                folderUri.takeIf { it.isNotBlank() }?.let(Uri::parse),
            )
            currentCoroutineContext().ensureActive()
            if (local.status == LyricsStatus.Synced || local.status == LyricsStatus.Plain) {
                local.copy(source = LyricsSource.Local)
            } else {
                fetch(title, artist, album, durationMs)
            }
        }

        if (result.status != LyricsStatus.Offline) {
            synchronized(cache) {
                if (cacheGeneration == generation) {
                    cache[lookup] = result
                    if (cache.size > CacheCapacity) cache.remove(cache.keys.first())
                }
            }
        }
        return result
    }

    fun clearCache() {
        synchronized(cache) {
            cacheGeneration++
            cache.clear()
        }
    }

    // --- Network ---

    private fun fetch(title: String, artist: String, album: String, durationMs: Long): Lyrics {
        val response = httpGet(lrclibGetUrl(title, artist, album, durationMs))
        return when (response.code) {
            HttpURLConnection.HTTP_OK -> lyricsFrom(response.body)
            HttpURLConnection.HTTP_NOT_FOUND -> search(title, artist, durationMs)
            else -> statusOnly(statusForHttpCode(response.code))
        }
    }

    /** The single `get`-missed fallback: first search result whose duration plausibly matches. */
    private fun search(title: String, artist: String, durationMs: Long): Lyrics {
        val response = httpGet(searchUrl(title, artist))
        if (response.code != HttpURLConnection.HTTP_OK) return statusOnly(statusForHttpCode(response.code))
        val results = try {
            JSONArray(response.body)
        } catch (e: JSONException) {
            Log.w(TAG, "lyrics search response was not a JSON array", e)
            return statusOnly(LyricsStatus.NotFound)
        }
        for (index in 0 until results.length()) {
            val item = results.optJSONObject(index) ?: continue
            // LRCLIB reports `duration` in seconds and may send it as a double, so read it as a
            // number; getLong would throw on 218.0.
            val durationSec = item.optDouble("duration", 0.0).toLong()
            if (!isAcceptableMatch(durationMs, durationSec)) continue
            val lyrics = lyricsFrom(item)
            if (lyrics.status != LyricsStatus.NotFound) return lyrics
        }
        return statusOnly(LyricsStatus.NotFound)
    }

    private fun searchUrl(title: String, artist: String): String =
        LrclibSearchBase + "?track_name=" + encode(title) + "&artist_name=" + encode(artist)

    /** URLEncoder emits `+` for a space, which is form encoding, not query-value encoding. */
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun httpGet(url: String): HttpResponse {
        val connection = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            Log.w(TAG, "lyrics request could not be opened", e)
            return HttpResponse(TransportFailureCode, "")
        }
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = ConnectTimeoutMs
            connection.readTimeout = ReadTimeoutMs
            val code = try {
                connection.responseCode
            } catch (e: IOException) {
                Log.w(TAG, "lyrics request failed before a response code", e)
                return HttpResponse(TransportFailureCode, "")
            }
            if (code != HttpURLConnection.HTTP_OK) return HttpResponse(code, "")
            val body = try {
                connection.inputStream.bufferedReader().use { it.readText() }
            } catch (e: IOException) {
                Log.w(TAG, "lyrics response body could not be read", e)
                return HttpResponse(TransportFailureCode, "")
            }
            return HttpResponse(code, body)
        } finally {
            connection.disconnect()
        }
    }

    // --- Body interpretation ---

    private fun lyricsFrom(body: String): Lyrics {
        val json = try {
            JSONObject(body)
        } catch (e: JSONException) {
            Log.w(TAG, "lyrics response was not a JSON object", e)
            return statusOnly(LyricsStatus.NotFound)
        }
        return lyricsFrom(json)
    }

    /**
     * A 200 only classifies the *code* as [LyricsStatus.Synced]; the body decides the real status.
     * Without this downgrade a plain-lyrics-only track renders as synced with zero lines.
     */
    private fun lyricsFrom(json: JSONObject): Lyrics {
        if (json.optBoolean("instrumental", false)) return statusOnly(LyricsStatus.NotFound)
        val plainText = text(json, "plainLyrics")
        val synced = text(json, "syncedLyrics")
        val lines = if (synced.isBlank()) emptyList() else parseLrc(synced)
        return when {
            lines.isNotEmpty() -> Lyrics(LyricsStatus.Synced, lines, plainText, LyricsSource.Lrclib)
            plainText.isNotBlank() -> Lyrics(LyricsStatus.Plain, emptyList(), plainText, LyricsSource.Lrclib)
            else -> statusOnly(LyricsStatus.NotFound)
        }
    }

    /** `getString` on a JSON `null` yields the literal string "null", which would render as a lyric. */
    private fun text(json: JSONObject, key: String): String =
        if (json.isNull(key)) "" else json.optString(key, "")

    private fun statusOnly(status: LyricsStatus): Lyrics = Lyrics(status, emptyList(), "")

    /** One HTTP exchange. [TransportFailureCode] means no response code was ever obtained. */
    private class HttpResponse(val code: Int, val body: String)
}
