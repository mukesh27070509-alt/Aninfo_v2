package com.animeglass.app

import org.json.JSONObject

data class Anime(
    val id: Int,
    val title: String,
    val romaji: String?,
    val image: String,
    val score: Double?,
    val rank: Int?,
    val popularity: Int?,
    val members: Int?,
    val episodes: Int?,
    val status: String?,
    val type: String?,
    val year: Int?,
    val season: String?,
    val duration: String?,
    val rating: String?,
    val aired: String?,
    val source: String?,
    val synopsis: String?,
    val genres: List<String>,
    val studios: List<String>,
    val trailerUrl: String?
)

data class Character(
    val name: String,
    val role: String,
    val image: String?,
    val voice: String?
)

internal fun JSONObject.str(k: String): String? =
    if (isNull(k)) null else optString(k).takeIf { it.isNotBlank() }

internal fun JSONObject.int(k: String): Int? = if (isNull(k)) null else optInt(k)

internal fun JSONObject.dbl(k: String): Double? =
    if (isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }

internal fun JSONObject.names(k: String): List<String> {
    val a = optJSONArray(k) ?: return emptyList()
    return (0 until a.length()).mapNotNull { a.optJSONObject(it)?.str("name") }
}

fun JSONObject.toAnime(): Anime {
    val jpg = optJSONObject("images")?.optJSONObject("jpg")
    val image = jpg?.str("large_image_url") ?: jpg?.str("image_url") ?: ""
    val main = str("title") ?: "Unknown"
    val en = str("title_english")
    return Anime(
        id = optInt("mal_id"),
        title = en ?: main,
        romaji = if (en != null && en != main) main else null,
        image = image,
        score = dbl("score"),
        rank = int("rank"),
        popularity = int("popularity"),
        members = int("members"),
        episodes = int("episodes"),
        status = str("status"),
        type = str("type"),
        year = int("year"),
        season = str("season")?.replaceFirstChar { it.uppercase() },
        duration = str("duration"),
        rating = str("rating"),
        aired = optJSONObject("aired")?.str("string"),
        source = str("source"),
        synopsis = str("synopsis")?.replace("[Written by MAL Rewrite]", "")?.trim(),
        genres = names("genres") + names("themes"),
        studios = names("studios"),
        trailerUrl = optJSONObject("trailer")?.str("url")
    )
}

fun compact(n: Int): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format("%.1fK", n / 1_000f)
    else -> n.toString()
}
