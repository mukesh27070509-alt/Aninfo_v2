package com.animeglass.app

import org.json.JSONObject

data class Anime(
    val id: Int,
    val title: String,
    val romaji: String?,
    val image: String,        // medium cover, used in the grid
    val imageLarge: String,   // large cover, used on the detail screen
    val score: Double?,       // 0..10
    val rank: Int?,           // all-time rated rank
    val popularity: Int?,     // all-time popularity rank
    val members: Int?,        // number of users with it on their list
    val episodes: Int?,
    val status: String?,
    val type: String?,
    val year: Int?,
    val season: String?,
    val duration: String?,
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

/** "LIGHT_NOVEL" -> "Light Novel"; TV / OVA / ONA stay upper-case. */
fun prettyEnum(s: String?): String? {
    if (s.isNullOrBlank()) return null
    if (s == "TV" || s == "OVA" || s == "ONA") return s
    return s.lowercase().split('_').joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } }
}

private fun prettyStatus(s: String?): String? = when (s) {
    "RELEASING" -> "Currently Airing"
    "FINISHED" -> "Finished Airing"
    "NOT_YET_RELEASED" -> "Not Yet Aired"
    else -> prettyEnum(s)
}

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun fmtDate(o: JSONObject?): String? {
    if (o == null) return null
    val y = o.int("year") ?: return null
    val m = o.int("month")
    val d = o.int("day")
    return when {
        m == null || m !in 1..12 -> "$y"
        d == null -> "${MONTHS[m - 1]} $y"
        else -> "${MONTHS[m - 1]} $d, $y"
    }
}

private val BR = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val TAG = Regex("<[^>]+>")
private val BLANKS = Regex("\n{3,}")

private fun cleanDescription(s: String?): String? = s
    ?.replace(BR, "\n")
    ?.replace(TAG, "")
    ?.replace("&quot;", "\"")
    ?.replace("&amp;", "&")
    ?.replace("&#039;", "'")
    ?.replace(BLANKS, "\n\n")
    ?.trim()
    ?.takeIf { it.isNotBlank() }

fun JSONObject.toAnime(): Anime? {
    val id = optInt("id")
    if (id == 0) return null

    val t = optJSONObject("title")
    val english = t?.str("english")
    val romaji = t?.str("romaji")
    val title = english ?: romaji ?: t?.str("native") ?: "Unknown"

    val cover = optJSONObject("coverImage")
    val large = cover?.str("large") ?: cover?.str("extraLarge") ?: ""
    val xl = cover?.str("extraLarge") ?: large

    var rank: Int? = null
    var popRank: Int? = null
    val rankings = optJSONArray("rankings")
    if (rankings != null) {
        for (i in 0 until rankings.length()) {
            val r = rankings.optJSONObject(i) ?: continue
            if (!r.optBoolean("allTime")) continue
            val n = r.int("rank")
            when (r.optString("type")) {
                "RATED" -> if (rank == null) rank = n
                "POPULAR" -> if (popRank == null) popRank = n
            }
        }
    }

    val genres = ArrayList<String>()
    optJSONArray("genres")?.let { a ->
        for (i in 0 until a.length()) a.optString(i).takeIf { it.isNotBlank() }?.let { genres.add(it) }
    }
    val tagList = ArrayList<Pair<String, Int>>()
    optJSONArray("tags")?.let { a ->
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            if (o.optBoolean("isMediaSpoiler")) continue
            val name = o.str("name") ?: continue
            val tagRank = o.optInt("rank")
            if (tagRank >= 60) tagList.add(name to tagRank)
        }
    }
    val tags = tagList.sortedByDescending { it.second }.map { it.first }.take(4)

    val studios = ArrayList<String>()
    optJSONObject("studios")?.optJSONArray("nodes")?.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.str("name")?.let { studios.add(it) }
    }

    val tr = optJSONObject("trailer")
    val trailerId = tr?.str("id")
    val trailer = when (tr?.str("site")) {
        "youtube" -> trailerId?.let { "https://www.youtube.com/watch?v=$it" }
        "dailymotion" -> trailerId?.let { "https://www.dailymotion.com/video/$it" }
        else -> null
    }

    val statusRaw = str("status")
    val start = fmtDate(optJSONObject("startDate"))
    val end = fmtDate(optJSONObject("endDate"))
    val aired = when {
        start == null -> null
        end == null -> if (statusRaw == "RELEASING") "$start – ?" else start
        end == start -> start
        else -> "$start – $end"
    }

    val episodes = int("episodes")
    val duration = int("duration")?.let { "$it min" + if (episodes != 1) " per ep" else "" }

    return Anime(
        id = id,
        title = title,
        romaji = if (english != null && romaji != null && romaji != english) romaji else null,
        image = large,
        imageLarge = xl,
        score = int("averageScore")?.let { it / 10.0 },
        rank = rank,
        popularity = popRank,
        members = int("popularity"),
        episodes = episodes,
        status = prettyStatus(statusRaw),
        type = prettyEnum(str("format")),
        year = int("seasonYear"),
        season = prettyEnum(str("season")),
        duration = duration,
        aired = aired,
        source = prettyEnum(str("source")),
        synopsis = cleanDescription(str("description")),
        genres = (genres + tags).distinct(),
        studios = studios,
        trailerUrl = trailer
    )
}

fun compact(n: Int): String = when {
    n >= 1_000_000 -> String.format("%.1fM", n / 1_000_000f)
    n >= 1_000 -> String.format("%.1fK", n / 1_000f)
    else -> n.toString()
}
