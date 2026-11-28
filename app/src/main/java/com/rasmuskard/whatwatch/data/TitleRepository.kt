package com.rasmuskard.whatwatch.data

import java.io.IOException
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

interface TitleRepository {
  /** Up to 20 random titles that match [filters], in random order. */
  suspend fun randomTitles(filters: Filters): ApiResult<List<Title>>

  /**
   * Asks Plex for a link to the title [id]. Takes about a second, so ask only for the title on
   * screen. Success with null means Plex has no link now.
   */
  suspend fun plexUrl(id: TitleId): ApiResult<String?>
}

class ApiTitleRepository
@Inject
constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: HttpUrl,
) : TitleRepository {

  override suspend fun randomTitles(filters: Filters): ApiResult<List<Title>> = apiResult {
    val r = Random.nextDouble().toBigDecimal().toPlainString()
    val titles = baseUrl.newBuilder().addPathSegment("title_full").addFilters(filters).build()
    val above = fetch(titles, "gt.$r", BATCH_SIZE)
    val missing = BATCH_SIZE - above.size
    val below =
        if (missing > 0) fetch(titles, "lte.$r", maxOf(missing, MIN_LIMIT)).take(missing)
        else emptyList()
    (above + below).shuffled()
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> = apiResult {
    val url = baseUrl.newBuilder().addPathSegments("rpc/plex_url").build()
    val body = json.encodeToString(PlexUrlRequest(id)).toRequestBody(JsonMediaType)
    json.decodeFromString<String?>(call(Request.Builder().url(url).post(body).build()))
  }

  private suspend fun fetch(titles: HttpUrl, rnd: String, limit: Int): List<Title> {
    val url =
        titles
            .newBuilder()
            .addQueryParameter("rnd", rnd)
            .addQueryParameter("order", "rnd")
            .addQueryParameter("limit", limit.toString())
            .build()
    return json.decodeFromString(
        ListSerializer(Title.serializer()),
        call(Request.Builder().url(url).build()),
    )
  }

  private suspend fun call(request: Request): String =
      withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) throw HttpStatusException(response.code)
          checkNotNull(response.body).string()
        }
      }
}

@Serializable private data class PlexUrlRequest(@SerialName("p_tconst") val id: TitleId)

private inline fun <T> apiResult(block: () -> T): ApiResult<T> =
    try {
      ApiResult.Success(block())
    } catch (_: IOException) {
      ApiResult.Failure(ApiError.Unreachable)
    } catch (e: HttpStatusException) {
      ApiResult.Failure(
          if (e.code == HTTP_TOO_MANY_REQUESTS) ApiError.RateLimited else ApiError.Unexpected,
      )
    } catch (_: IllegalArgumentException) {
      ApiResult.Failure(ApiError.Unexpected)
    }

private fun HttpUrl.Builder.addFilters(filters: Filters) = apply {
  when (filters.kinds) {
    TitleKinds.Movies -> addQueryParameter("titleType", "not.in.$SHOW_TYPES")
    TitleKinds.Shows -> addQueryParameter("titleType", "in.$SHOW_TYPES")
    TitleKinds.Both -> Unit
  }
  addBounds("averageRating", filters.ratingTenths) {
    BigDecimal.valueOf(it.toLong(), 1).toPlainString()
  }
  addBounds("startYear", filters.years, Int::toString)
  if (filters.minVotes > 0) addQueryParameter("numVotes", "gte.${filters.minVotes}")
  addGenres("ov", filters.genres, GenreChoice.Included)
  addGenres("not.ov", filters.genres, GenreChoice.Excluded)
}

private fun HttpUrl.Builder.addBounds(column: String, bounds: Bounds, text: (Int) -> String) {
  bounds.min?.let { addQueryParameter(column, "gte.${text(it)}") }
  bounds.max?.let { addQueryParameter(column, "lte.${text(it)}") }
}

private fun HttpUrl.Builder.addGenres(
    operator: String,
    genres: Map<String, GenreChoice>,
    choice: GenreChoice,
) {
  val chosen = genres.filterValues { it == choice }.keys
  if (chosen.isNotEmpty()) {
    addQueryParameter("genres", chosen.joinToString(",", "$operator.{", "}"))
  }
}

private const val SHOW_TYPES = "(tvSeries,tvMiniSeries)"
private const val BATCH_SIZE = 20
private const val MIN_LIMIT = 2
private const val HTTP_TOO_MANY_REQUESTS = 429
private val JsonMediaType = "application/json".toMediaType()

private class HttpStatusException(val code: Int) : Exception("HTTP $code")
