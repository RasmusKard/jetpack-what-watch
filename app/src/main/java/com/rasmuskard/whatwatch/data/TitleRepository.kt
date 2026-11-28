package com.rasmuskard.whatwatch.data

import java.io.IOException
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

interface TitleRepository {
  /** Up to 20 random titles in random order. */
  suspend fun randomTitles(): ApiResult<List<Title>>
}

class ApiTitleRepository
@Inject
constructor(
    private val client: OkHttpClient,
    private val json: Json,
    private val baseUrl: HttpUrl,
) : TitleRepository {

  override suspend fun randomTitles(): ApiResult<List<Title>> =
      try {
        val r = Random.nextDouble().toBigDecimal().toPlainString()
        val above = fetch("gt.$r", BATCH_SIZE)
        val missing = BATCH_SIZE - above.size
        val below =
            if (missing > 0) fetch("lte.$r", maxOf(missing, MIN_LIMIT)).take(missing)
            else emptyList()
        ApiResult.Success((above + below).shuffled())
      } catch (_: IOException) {
        ApiResult.Failure(ApiError.Unreachable)
      } catch (e: HttpStatusException) {
        ApiResult.Failure(
            if (e.code == HTTP_TOO_MANY_REQUESTS) ApiError.RateLimited else ApiError.Unexpected,
        )
      } catch (_: IllegalArgumentException) {
        ApiResult.Failure(ApiError.Unexpected)
      }

  private suspend fun fetch(rnd: String, limit: Int): List<Title> {
    val url =
        baseUrl
            .newBuilder()
            .addPathSegment("title_full")
            .addQueryParameter("rnd", rnd)
            .addQueryParameter("order", "rnd")
            .addQueryParameter("limit", limit.toString())
            .build()
    val body =
        withContext(Dispatchers.IO) {
          client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw HttpStatusException(response.code)
            checkNotNull(response.body).string()
          }
        }
    return json.decodeFromString(ListSerializer(Title.serializer()), body)
  }
}

private const val BATCH_SIZE = 20
private const val MIN_LIMIT = 2
private const val HTTP_TOO_MANY_REQUESTS = 429

private class HttpStatusException(val code: Int) : Exception("HTTP $code")
