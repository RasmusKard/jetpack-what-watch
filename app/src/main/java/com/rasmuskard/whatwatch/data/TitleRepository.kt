package com.rasmuskard.whatwatch.data

import java.io.IOException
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

  /** How many titles match [filters] for this device, titles already shown here not counted. */
  suspend fun matchCount(filters: Filters): ApiResult<MatchCount>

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
    val titles = baseUrl.titles(filters)
    val above = fetch(titles, "gt.$r", BATCH_SIZE)
    val missing = BATCH_SIZE - above.size
    val below =
        if (missing > 0) fetch(titles, "lte.$r", maxOf(missing, MIN_LIMIT)).take(missing)
        else emptyList()
    (above + below).shuffled()
  }

  override suspend fun matchCount(filters: Filters): ApiResult<MatchCount> = apiResult {
    val url = baseUrl.titles(filters)
    callAuthorized(Response::matchCount) { token ->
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
      val body = json.body(listOf(WatchedTitle(id)))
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
    json.decodeFromString<String?>(client.post(url, json.body(TitleLinkRequest(id))))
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
    val body = json.body(DeviceLoginRequest(credentials.deviceId()))
    val response = client.post(url, body)
    val token = AuthToken(json.decodeFromString<String>(response))
    credentials.setToken(token)
    return token
  }
}

/** Posts [body] to [url] and returns the response body as text. */
private suspend fun OkHttpClient.post(url: HttpUrl, body: RequestBody): String =
    call(Request.Builder().url(url).post(body).build(), Response::text)

private suspend fun <T> OkHttpClient.call(request: Request, read: (Response) -> T): T =
    withContext(Dispatchers.IO) {
      newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw HttpStatusException(response.code)
        read(response)
      }
    }

private fun Response.text(): String = checkNotNull(body).string()

/** PostgREST's `count=estimated` counts exactly up to its db-max-rows and estimates above it. */
private fun Response.matchCount(): MatchCount {
  val total =
      requireNotNull(header("Content-Range")) { "No Content-Range" }.substringAfterLast('/').toInt()
  return if (total <= SERVER_MAX_ROWS) MatchCount.Exact(total) else MatchCount.Estimate(total)
}

@Serializable private data class TitleLinkRequest(@SerialName("p_tconst") val id: TitleId)

@Serializable
private data class DeviceLoginRequest(@SerialName("p_device_id") val deviceId: DeviceId)

@Serializable private data class WatchedTitle(@SerialName("tconst") val id: TitleId)

private inline fun <reified T> Json.body(value: T): RequestBody =
    encodeToString(value).toRequestBody(JsonMediaType)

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

private const val BATCH_SIZE = 20
private const val MIN_LIMIT = 2
/** The API's `PGRST_DB_MAX_ROWS`, set in RasmusKard/what-watch-postgre. */
private const val SERVER_MAX_ROWS = 200
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_TOO_MANY_REQUESTS = 429
private val JsonMediaType = "application/json".toMediaType()

private class HttpStatusException(val code: Int) : Exception("HTTP $code")
