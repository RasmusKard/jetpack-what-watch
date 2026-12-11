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
  /** Up to 20 random titles that match [filters] and are not in [excluding], in random order. */
  suspend fun randomTitles(filters: Filters, excluding: Set<TitleId>): ApiResult<List<Title>>

  /** How many titles match [filters]. */
  suspend fun matchCount(filters: Filters): ApiResult<Int>

  /**
   * Asks Plex for a link to the title [id]. Takes about a second, so ask only for the title on
   * screen. Success with null means Plex has no link now.
   */
  suspend fun plexUrl(id: TitleId): ApiResult<String?>

  /** Asks for a YouTube link to the trailer of the title [id]. Success with null means none. */
  suspend fun trailerUrl(id: TitleId): ApiResult<String?>

  /** The titles this device marked Don't suggest again, newest first. */
  suspend fun notSuggestedIds(): ApiResult<List<TitleId>>

  /**
   * Marks the title [id] Don't suggest again when [notSuggested], or takes the mark off. Asking for
   * the mark the title already has changes nothing.
   */
  suspend fun setNotSuggested(id: TitleId, notSuggested: Boolean): ApiResult<Unit>

  /**
   * The titles with [ids], in no set order, without any the server no longer has. Titles marked
   * Don't suggest again are included.
   */
  suspend fun titlesById(ids: Collection<TitleId>): ApiResult<List<Title>>
}

class ApiTitleRepository
@Inject
constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: HttpUrl,
    credentials: DeviceCredentialsStore? = null,
) : TitleRepository {
  private val login = DeviceLogin(client, json, baseUrl, credentials)

  override suspend fun randomTitles(
      filters: Filters,
      excluding: Set<TitleId>,
  ): ApiResult<List<Title>> = apiResult {
    val r = Random.nextDouble().toBigDecimal().toPlainString()
    val titles = baseUrl.titles(filters).excluding(excluding)
    val above = fetch(titles, "gt.$r", BATCH_SIZE)
    val missing = BATCH_SIZE - above.size
    val below =
        if (missing > 0) fetch(titles, "lte.$r", maxOf(missing, MIN_LIMIT)).take(missing)
        else emptyList()
    (above + below).shuffled()
  }

  override suspend fun matchCount(filters: Filters): ApiResult<Int> = apiResult {
    val url = baseUrl.titles(filters)
    login.callAuthorized(Response::total) { token ->
      Request.Builder().url(url).head().header("Prefer", "count=exact").bearer(token).build()
    }
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> = titleLink("rpc/plex_url", id)

  override suspend fun trailerUrl(id: TitleId): ApiResult<String?> =
      titleLink("rpc/trailer_url", id)

  override suspend fun notSuggestedIds(): ApiResult<List<TitleId>> = apiResult {
    val ids = mutableListOf<TitleId>()
    do {
      val page = notSuggestedPage(offset = ids.size)
      ids += page
    } while (page.size == MAX_ROWS)
    ids
  }

  override suspend fun setNotSuggested(id: TitleId, notSuggested: Boolean): ApiResult<Unit> =
      apiResult {
        login.callAuthorized({}) { token ->
          val request =
              if (notSuggested) {
                Request.Builder()
                    .url(baseUrl.watched().build())
                    .post(json.body(WatchedRow(id)))
                    .header("Prefer", "resolution=ignore-duplicates")
              } else {
                Request.Builder()
                    .url(baseUrl.watched().addQueryParameter("tconst", "eq.${id.value}").build())
                    .delete()
              }
          request.bearer(token).build()
        }
      }

  /**
   * Sent without the device's token, which would leave out the titles marked Don't suggest again.
   */
  override suspend fun titlesById(ids: Collection<TitleId>): ApiResult<List<Title>> = apiResult {
    ids.chunked(MAX_ROWS).flatMap { chunk ->
      val url =
          baseUrl
              .newBuilder()
              .addPathSegment("title_full")
              .addQueryParameter("tconst", chunk.joinToString(",", "in.(", ")") { it.value })
              .build()
      json.decodeFromString<List<Title>>(
          client.call(Request.Builder().url(url).build(), Response::text),
      )
    }
  }

  private suspend fun notSuggestedPage(offset: Int): List<TitleId> {
    val url =
        baseUrl
            .watched()
            .addQueryParameter("select", "tconst")
            .addQueryParameter("order", "created_at.desc,tconst")
            .addQueryParameter("limit", MAX_ROWS.toString())
            .addQueryParameter("offset", offset.toString())
            .build()
    val rows =
        login.callAuthorized(Response::text) { Request.Builder().url(url).bearer(it).build() }
    return json.decodeFromString<List<WatchedRow>>(rows).map { it.id }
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
        login.callAuthorized(Response::text) { token ->
          Request.Builder().url(url).bearer(token).build()
        },
    )
  }
}

/** Logs this device in to the title server at [baseUrl]. Without [credentials] it never logs in. */
private class DeviceLogin(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: HttpUrl,
    private val credentials: DeviceCredentialsStore?,
) {
  private val loginLock = Mutex()

  /** Runs [build] with this device's token, replacing the token once when the server rejects it. */
  suspend fun <T> callAuthorized(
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

private fun HttpUrl.watched() = newBuilder().addPathSegment("watched")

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

private fun Response.total(): Int =
    requireNotNull(header("Content-Range")) { "No Content-Range" }.substringAfterLast('/').toInt()

@Serializable private data class WatchedRow(@SerialName("tconst") val id: TitleId)

@Serializable private data class TitleLinkRequest(@SerialName("p_tconst") val id: TitleId)

@Serializable
private data class DeviceLoginRequest(@SerialName("p_device_id") val deviceId: DeviceId)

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

/** The most rows the server returns for one request. */
private const val MAX_ROWS = 200
private const val MIN_LIMIT = 2
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_TOO_MANY_REQUESTS = 429
private val JsonMediaType = "application/json".toMediaType()

private class HttpStatusException(val code: Int) : Exception("HTTP $code")
