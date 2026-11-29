package com.rasmuskard.whatwatch.data

import java.io.IOException
import java.math.BigDecimal
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

interface TitleRepository {
  /** Up to 20 random titles that match [filters], in random order. */
  suspend fun randomTitles(filters: Filters): ApiResult<List<Title>>

  /**
   * How many titles match [filters] for this device, titles already shown here not counted.
   * Approximate for a large pool, but zero is exact.
   */
  suspend fun matchCount(filters: Filters): ApiResult<Int>

  /**
   * Asks Plex for a link to the title [id]. Takes about a second, so ask only for the title on
   * screen. Success with null means Plex has no link now.
   */
  suspend fun plexUrl(id: TitleId): ApiResult<String?>

  /** Asks for a YouTube link to the trailer of the title [id]. Success with null means none. */
  suspend fun trailerUrl(id: TitleId): ApiResult<String?>

  /**
   * Records the title [id] as shown on this device, so the server leaves it out of later rolls.
   * Must succeed before the title is shown. Fails with [ApiError.Unexpected] without device
   * credentials.
   */
  suspend fun markSeen(id: TitleId): ApiResult<Unit>
}

class ApiTitleRepository
@Inject
constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: HttpUrl,
    private val credentials: DeviceCredentialsStore? = null,
) : TitleRepository {

  private val loginLock = Mutex()

  override suspend fun randomTitles(filters: Filters): ApiResult<List<Title>> = apiResult {
    val r = Random.nextDouble().toBigDecimal().toPlainString()
    val titles = titlesUrl(filters)
    val above = fetch(titles, "gt.$r", BATCH_SIZE)
    val missing = BATCH_SIZE - above.size
    val below =
        if (missing > 0) fetch(titles, "lte.$r", maxOf(missing, MIN_LIMIT)).take(missing)
        else emptyList()
    (above + below).shuffled()
  }

  override suspend fun matchCount(filters: Filters): ApiResult<Int> = apiResult {
    val url = titlesUrl(filters)
    callAuthorized(Response::total) { token ->
      Request.Builder().url(url).head().header("Prefer", "count=estimated").bearer(token).build()
    }
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> = titleLink("rpc/plex_url", id)

  override suspend fun trailerUrl(id: TitleId): ApiResult<String?> =
      titleLink("rpc/trailer_url", id)

  override suspend fun markSeen(id: TitleId): ApiResult<Unit> {
    if (credentials == null) return ApiResult.Failure(ApiError.Unexpected)
    return apiResult {
      val url = baseUrl.newBuilder().addPathSegment("watched").build()
      val body = jsonBody(listOf(WatchedTitle(id)))
      callAuthorized(Response::text) { token ->
        Request.Builder()
            .url(url)
            .post(body)
            .header("Prefer", "resolution=ignore-duplicates")
            .bearer(token)
            .build()
      }
      return@apiResult Unit
    }
  }

  private suspend fun titleLink(rpc: String, id: TitleId): ApiResult<String?> = apiResult {
    val url = baseUrl.newBuilder().addPathSegments(rpc).build()
    json.decodeFromString<String?>(client.call(postRequest(url, jsonBody(TitleLinkRequest(id)))))
  }

  private fun titlesUrl(filters: Filters): HttpUrl =
      baseUrl.newBuilder().addPathSegment("title_full").addFilters(filters).build()

  private inline fun <reified T> jsonBody(value: T): RequestBody =
      json.encodeToString(value).toRequestBody(JsonMediaType)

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
        callAuthorized(Response::text) { token ->
          Request.Builder().url(url).bearer(token).build()
        },
    )
  }

  /** Runs [build] with this device's token, replacing the token once when the server rejects it. */
  private suspend fun <T> callAuthorized(
      read: (Response) -> T,
      build: (AuthToken?) -> Request,
  ): T {
    val credentials = credentials ?: return client.call(build(null), read)
    val current = token(credentials, rejected = null)
    return try {
      client.call(build(current), read)
    } catch (e: HttpStatusException) {
      if (e.code != HTTP_UNAUTHORIZED) throw e
      client.call(build(token(credentials, rejected = current)), read)
    }
  }

  private suspend fun token(credentials: DeviceCredentialsStore, rejected: AuthToken?): AuthToken =
      loginLock.withLock {
        credentials.token()?.takeIf { it != rejected } ?: login(credentials)
      }

  private suspend fun login(credentials: DeviceCredentialsStore): AuthToken {
    val url = baseUrl.newBuilder().addPathSegments("rpc/device_login").build()
    val body = jsonBody(DeviceLoginRequest(credentials.deviceId()))
    val response = client.call(postRequest(url, body))
    val token = AuthToken(json.decodeFromString<String>(response))
    credentials.setToken(token)
    return token
  }
}

private suspend fun OkHttpClient.call(request: Request): String = call(request, Response::text)

private suspend fun <T> OkHttpClient.call(request: Request, read: (Response) -> T): T =
    withContext(Dispatchers.IO) {
      newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw HttpStatusException(response.code)
        read(response)
      }
    }

private fun Response.text(): String = checkNotNull(body).string()

private fun Response.total(): Int =
    requireNotNull(header("Content-Range")) { "No Content-Range" }.substringAfterLast('/').toInt()

@Serializable private data class TitleLinkRequest(@SerialName("p_tconst") val id: TitleId)

@Serializable
private data class DeviceLoginRequest(@SerialName("p_device_id") val deviceId: DeviceId)

@Serializable private data class WatchedTitle(@SerialName("tconst") val id: TitleId)

private fun postRequest(url: HttpUrl, body: RequestBody): Request =
    Request.Builder().url(url).post(body).build()

private fun Request.Builder.bearer(token: AuthToken?) = apply {
  if (token != null) header("Authorization", "Bearer ${token.value}")
}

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
    genres: Map<Genre, GenreChoice>,
    choice: GenreChoice,
) {
  val chosen = genres.filterValues { it == choice }.keys
  if (chosen.isNotEmpty()) {
    addQueryParameter("genres", chosen.joinToString(",", "$operator.{", "}") { it.apiName })
  }
}

private const val SHOW_TYPES = "(tvSeries,tvMiniSeries)"
private const val BATCH_SIZE = 20
private const val MIN_LIMIT = 2
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_TOO_MANY_REQUESTS = 429
private val JsonMediaType = "application/json".toMediaType()

private class HttpStatusException(val code: Int) : Exception("HTTP $code")
