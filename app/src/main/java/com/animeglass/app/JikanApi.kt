package com.animeglass.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Thin client for the free Jikan v4 API (unofficial MyAnimeList API). */
object JikanApi {
    private const val BASE = "https://api.jikan.moe/v4"
    private const val LIMIT = 24

    private suspend fun get(path: String): JSONObject = withContext<JSONObject>(Dispatchers.IO) {
        for (attempt in 0..3) {
            val conn = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code == 429) {            // Jikan rate limit: wait and retry
                    delay(1200L * (attempt + 1))
                    continue
                }
                if (code !in 200..299) throw IOException("Server error (HTTP $code)")
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                return@withContext JSONObject(text)
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("Too many requests - please try again in a moment")
    }

    private fun parseList(json: JSONObject): Pair<List<Anime>, Boolean> {
        val arr = json.optJSONArray("data")
        val list = if (arr == null) emptyList() else
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toAnime() }
        val hasNext = json.optJSONObject("pagination")?.optBoolean("has_next_page") ?: false
        return list to hasNext
    }

    suspend fun list(path: String, page: Int): Pair<List<Anime>, Boolean> {
        val sep = if (path.contains('?')) '&' else '?'
        return parseList(get("$path${sep}page=$page&limit=$LIMIT&sfw=true"))
    }

    suspend fun search(query: String, page: Int): Pair<List<Anime>, Boolean> {
        val q = URLEncoder.encode(query, "UTF-8")
        return parseList(get("/anime?q=$q&order_by=members&sort=desc&sfw=true&page=$page&limit=$LIMIT"))
    }

    suspend fun characters(id: Int): List<Character> {
        val arr = get("/anime/$id/characters").optJSONArray("data") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val c = o.optJSONObject("character") ?: return@mapNotNull null
            val voices = o.optJSONArray("voice_actors")
            var va: String? = null
            if (voices != null) {
                for (j in 0 until voices.length()) {
                    val v = voices.optJSONObject(j) ?: continue
                    if (v.optString("language") == "Japanese") {
                        va = v.optJSONObject("person")?.str("name"); break
                    }
                }
            }
            Character(
                name = c.str("name") ?: "?",
                role = o.str("role") ?: "",
                image = c.optJSONObject("images")?.optJSONObject("jpg")?.str("image_url"),
                voice = va
            )
        }.sortedBy { if (it.role == "Main") 0 else 1 }.take(16)
    }
}
