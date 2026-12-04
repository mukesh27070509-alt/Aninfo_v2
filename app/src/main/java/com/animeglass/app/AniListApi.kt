package com.animeglass.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException

/** Thin client for the AniList GraphQL API (https://anilist.gitbook.io/anilist-apiv2-docs). No API key needed. */
object AniListApi {
    private const val ENDPOINT = "https://graphql.anilist.co"
    private const val PER_PAGE = 24

    /** Kotlin raw strings treat '$' as interpolation, so queries are written with '@' and converted here. */
    private fun gql(s: String): String = s.replace('@', '$')

    private const val MEDIA = """
        id
        title { romaji english native }
        coverImage { large extraLarge }
        averageScore
        popularity
        episodes
        status
        format
        season
        seasonYear
        duration
        source
        description(asHtml: false)
        genres
        tags { name rank isMediaSpoiler }
        studios(isMain: true) { nodes { name } }
        trailer { id site }
        startDate { year month day }
        endDate { year month day }
        rankings { rank type allTime }
    """

    private val LIST_QUERY = gql(
        """
        query (@page: Int, @perPage: Int, @search: String, @sort: [MediaSort], @status: MediaStatus, @minPop: Int) {
          Page(page: @page, perPage: @perPage) {
            pageInfo { hasNextPage }
            media(type: ANIME, isAdult: false, format_not_in: [MUSIC], search: @search, sort: @sort, status: @status, popularity_greater: @minPop) {
              $MEDIA
            }
          }
        }
        """
    )

    private val CHARACTERS_QUERY = gql(
        """
        query (@id: Int) {
          Media(id: @id, type: ANIME) {
            characters(sort: [ROLE, RELEVANCE], perPage: 16) {
              edges {
                role
                node { name { userPreferred } image { large } }
                voiceActors(language: JAPANESE) { name { userPreferred } }
              }
            }
          }
        }
        """
    )

    private suspend fun post(query: String, variables: JSONObject): JSONObject =
        withContext<JSONObject>(Dispatchers.IO) {
            var failure = "Couldn't reach AniList. Please try again."
            for (attempt in 0..2) {
                try {
                    val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 12_000
                        readTimeout = 15_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Accept", "application/json")
                    }
                    try {
                        val body = JSONObject().put("query", query).put("variables", variables).toString()
                        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                        val code = conn.responseCode

                        if (code == 429) {                       // rate limited: wait, then retry
                            val wait = conn.getHeaderField("Retry-After")?.toLongOrNull() ?: 2L
                            failure = "AniList is busy right now. Please try again in a moment."
                            delay(wait.coerceIn(1L, 5L) * 1000L)
                            continue
                        }
                        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        if (code in 500..599) {
                            failure = "AniList server error (HTTP $code). Please try again."
                            delay(800L * (attempt + 1))
                            continue
                        }
                        val json = try {
                            JSONObject(text)
                        } catch (e: JSONException) {
                            throw IOException("Unexpected response from AniList (HTTP $code)")
                        }
                        val errors = json.optJSONArray("errors")
                        if (code !in 200..299 || (errors != null && json.isNull("data"))) {
                            val msg = errors?.optJSONObject(0)?.optString("message")
                            throw ApiException(msg?.takeIf { it.isNotBlank() } ?: "Request failed (HTTP $code)")
                        }
                        return@withContext json
                    } finally {
                        conn.disconnect()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: UnknownHostException) {
                    throw IOException("No internet connection")
                } catch (e: ConnectException) {
                    throw IOException("No internet connection")
                } catch (e: IOException) {
                    failure = e.message?.takeIf { it.startsWith("Unexpected") }
                        ?: "The connection timed out. Please try again."
                    delay(600L * (attempt + 1))
                }
            }
            throw IOException(failure)
        }

    class ApiException(message: String) : RuntimeException(message)

    private fun parseList(json: JSONObject): Pair<List<Anime>, Boolean> {
        try {
            val page = json.getJSONObject("data").getJSONObject("Page")
            val arr = page.optJSONArray("media")
            val list = if (arr == null) emptyList() else
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toAnime() }
            val next = page.optJSONObject("pageInfo")?.optBoolean("hasNextPage") ?: false
            return list to (next && list.isNotEmpty())
        } catch (e: JSONException) {
            throw IOException("Unexpected response from AniList")
        }
    }

    suspend fun browse(category: Category, page: Int): Pair<List<Anime>, Boolean> {
        val vars = JSONObject()
            .put("page", page)
            .put("perPage", PER_PAGE)
            .put("sort", JSONArray().put(category.sort))
        category.status?.let { vars.put("status", it) }
        category.minPopularity?.let { vars.put("minPop", it) }
        return parseList(post(LIST_QUERY, vars))
    }

    suspend fun search(query: String, page: Int): Pair<List<Anime>, Boolean> {
        val vars = JSONObject()
            .put("page", page)
            .put("perPage", PER_PAGE)
            .put("search", query)
            .put("sort", JSONArray().put("SEARCH_MATCH"))
        return parseList(post(LIST_QUERY, vars))
    }

    suspend fun characters(id: Int): List<Character> {
        val json = post(CHARACTERS_QUERY, JSONObject().put("id", id))
        try {
            val edges = json.getJSONObject("data").optJSONObject("Media")
                ?.optJSONObject("characters")?.optJSONArray("edges") ?: return emptyList()
            return (0 until edges.length()).mapNotNull { i ->
                val e = edges.optJSONObject(i) ?: return@mapNotNull null
                val node = e.optJSONObject("node") ?: return@mapNotNull null
                val va = e.optJSONArray("voiceActors")?.optJSONObject(0)
                    ?.optJSONObject("name")?.str("userPreferred")
                Character(
                    name = node.optJSONObject("name")?.str("userPreferred") ?: "?",
                    role = prettyEnum(e.str("role")) ?: "",
                    image = node.optJSONObject("image")?.str("large"),
                    voice = va
                )
            }
        } catch (e: JSONException) {
            throw IOException("Unexpected response from AniList")
        }
    }
}
