package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ApiTitleRepositoryTest {
  @get:Rule val server = MockWebServer()

  private val repository by lazy {
    ApiTitleRepository(DataModule.okHttpClient(), DataModule.json(), server.url("/"))
  }

  private val titleLinks =
      mapOf<String, suspend ApiTitleRepository.(TitleId) -> ApiResult<String?>>(
          "/rpc/plex_url" to { plexUrl(it) },
          "/rpc/trailer_url" to { trailerUrl(it) },
      )

  @Test
  fun `parses recorded production rows`() = runTest {
    server.enqueue(MockResponse().setBody(recordedRows()))
    server.enqueue(MockResponse().setBody("[]"))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles().sortedBy { it.id.value }

    assertEquals(
        listOf(
            Title(
                id = TitleId("tt0041116"),
                name = "Amazon Quest",
                type = TitleType.Movie,
                year = 1949,
                runtimeMinutes = 75,
                rating = 6.0,
                votes = 52,
                genres = listOf(Genre.Action, Genre.Adventure, Genre.Drama),
                plot =
                    "Thomas Dekker is a diamond cutter attempting to reclaim his right to a " +
                        "portion of a rubber empire in the early part of the twentieth century. " +
                        "Tom travels to Brazil to uncover the fate of his father and along the " +
                        "way meets Teresa, a local girl who offers to be his guide in the " +
                        "jungle. Eventually, they encounter three armed men who take them to " +
                        "Lobato, a bandit who knew his father. Once convinced that Tom is his " +
                        "friend's son, Lobato tells him a lengthy story which culminates with " +
                        "his meeting Tom's father, who rescued him from drowning. With the help " +
                        "of \"flashbacks\" from an obscure South American feature, Tom learns " +
                        "what really became of his father.",
                posterUrl = "https://image.tmdb.org/t/p/w500/pYBoeSm1JSzp4PJ3mnsTsbcIGKZ.jpg",
                plexUrl = null,
            ),
            Title(
                id = TitleId("tt1743283"),
                name = "Severnyy sfinks",
                type = TitleType.TvSeries,
                year = 2003,
                runtimeMinutes = null,
                rating = 7.7,
                votes = 11,
                genres = listOf(Genre.History),
                plot = null,
                posterUrl = null,
                plexUrl = null,
            ),
        ),
        titles,
    )
  }

  @Test
  fun `first request asks for 20 rows above a random value`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles()

    val request = server.takeRequest()
    assertNull(request.getHeader("Authorization"))
    val url = checkNotNull(request.requestUrl)
    assertEquals("/title_full", url.encodedPath)
    assertEquals("rnd", url.queryParameter("order"))
    assertEquals("20", url.queryParameter("limit"))
    val rnd = url.param("rnd")
    assertTrue(rnd, rnd.startsWith("gt."))
    assertTrue(rnd, rnd.removePrefix("gt.").toDouble().let { it >= 0 && it < 1 })
    assertEquals(1, server.requestCount)
    assertEquals(20, titles.size)
  }

  @Test
  fun `a short first batch wraps around below the same value`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 5)))
    server.enqueue(MockResponse().setBody(rows(ids = 5 until 20)))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles()

    val first = takeRequestUrl()
    val second = takeRequestUrl()
    val r = first.param("rnd").removePrefix("gt.")
    assertEquals("lte.$r", second.queryParameter("rnd"))
    assertEquals("rnd", second.queryParameter("order"))
    assertEquals("15", second.queryParameter("limit"))
    assertEquals((0 until 20).map { "tt$it" }.toSet(), titles.map { it.id.value }.toSet())
  }

  @Test
  fun `one missing row is fetched with limit 2 and the extra row dropped`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 19)))
    server.enqueue(MockResponse().setBody(rows(ids = 19 until 21)))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles()

    server.takeRequest()
    assertEquals("2", takeRequestUrl().queryParameter("limit"))
    assertEquals(20, titles.size)
    assertTrue(titles.map { it.id.value }.containsAll((0 until 19).map { "tt$it" }))
  }

  @Test
  fun `unbounded filters add nothing to the query`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))

    repository.randomTitles(unfiltered, emptySet())

    assertEquals(setOf("rnd", "order", "limit"), takeRequestUrl().queryParameterNames)
  }

  @Test
  fun `both batch requests carry every filter and leave out the excluded titles`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 5)))
    server.enqueue(MockResponse().setBody(rows(ids = 5 until 20)))

    repository.randomTitles(
        Filters(
            kinds = TitleKinds.Movies,
            ratingTenths = Bounds(min = 50, max = 85),
            years = Bounds(min = 1965, max = 1999),
            minVotes = 5_000,
            genres =
                mapOf(
                    Genre.Drama to GenreChoice.Included,
                    Genre.Horror to GenreChoice.Excluded,
                    Genre.SciFi to GenreChoice.Included,
                ),
        ),
        excluding = setOf(TitleId("tt1"), TitleId("tt22")),
    )

    repeat(2) {
      val query = checkNotNull(takeRequestUrl().encodedQuery)
      assertEquals(
          listOf(
                  "titleType=not.in.%28tvSeries%2CtvMiniSeries%29",
                  "averageRating=gte.5.0",
                  "averageRating=lte.8.5",
                  "startYear=gte.1965",
                  "startYear=lte.1999",
                  "numVotes=gte.5000",
                  "genres=ov.%7BDrama%2CSci-Fi%7D",
                  "genres=not.ov.%7BHorror%7D",
                  "tconst=not.in.%28tt1%2Ctt22%29",
              )
              .sorted(),
          query
              .split("&")
              .filterNot { it.substringBefore("=") in setOf("rnd", "order", "limit") }
              .sorted(),
      )
    }
  }

  @Test
  fun `shows ask for TV series and mini-series, open bounds only their set end`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))

    repository.randomTitles(
        unfiltered.copy(
            kinds = TitleKinds.Shows,
            ratingTenths = Bounds(min = null, max = 72),
            years = Bounds(min = 2001, max = null),
        ),
        emptySet(),
    )

    val url = takeRequestUrl()
    assertEquals(listOf("in.(tvSeries,tvMiniSeries)"), url.queryParameterValues("titleType"))
    assertEquals(listOf("lte.7.2"), url.queryParameterValues("averageRating"))
    assertEquals(listOf("gte.2001"), url.queryParameterValues("startYear"))
  }

  @Test
  fun `429 gives RateLimited`() =
      assertFailure(ApiError.RateLimited, MockResponse().setResponseCode(429))

  @Test
  fun `a failed wrap-around request fails the whole batch`() =
      assertFailure(
          ApiError.RateLimited,
          MockResponse().setBody(rows(ids = 0 until 5)),
          MockResponse().setResponseCode(429),
      )

  @Test
  fun `500 gives Unexpected`() =
      assertFailure(ApiError.Unexpected, MockResponse().setResponseCode(500))

  @Test
  fun `a dropped connection gives Unreachable`() =
      assertFailure(
          ApiError.Unreachable,
          *Array(3) { MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST) },
      )

  @Test
  fun `a body that is not a title array gives Unexpected`() =
      assertFailure(ApiError.Unexpected, MockResponse().setBody("""{"message":"not rows"}"""))

  @Test
  fun `a row with an invalid tconst gives Unexpected`() =
      assertFailure(ApiError.Unexpected, MockResponse().setBody("[${row(tconst = "nm0000001")}]"))

  @Test
  fun `a row with an unknown titleType gives Unexpected`() =
      assertFailure(
          ApiError.Unexpected,
          MockResponse().setBody("[${row(tconst = "tt1", titleType = "videoGame")}]"),
      )

  @Test
  fun `reads the trailer link a row carries`() = runTest {
    val trailer = "https://www.youtube.com/watch?v=a"
    server.enqueue(MockResponse().setBody("[${row(tconst = "tt1", trailerUrl = trailer)}]"))
    server.enqueue(MockResponse().setBody("[]"))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles()

    assertEquals(listOf(trailer), titles.map { it.trailerUrl })
  }

  @Test
  fun `plexUrl and trailerUrl post the title id and return the link`() = runTest {
    titleLinks.forEach { (path, link) ->
      server.enqueue(MockResponse().setBody("\"https://example.com/link\""))

      val result = repository.link(TitleId("tt0111161"))

      val request = server.takeRequest()
      assertEquals("POST", request.method)
      assertEquals(path, request.path)
      assertEquals("""{"p_tconst":"tt0111161"}""", request.body.readUtf8())
      assertTrue(checkNotNull(request.getHeader("Content-Type")).startsWith("application/json"))
      assertEquals(ApiResult.Success("https://example.com/link"), result)
    }
  }

  @Test
  fun `plexUrl and trailerUrl give null when there is no link`() = runTest {
    titleLinks.forEach { (path, link) ->
      server.enqueue(MockResponse().setBody("null"))

      assertEquals(path, ApiResult.Success(null), repository.link(TitleId("tt1743283")))
    }
  }

  @Test
  fun `plexUrl and trailerUrl 429 give RateLimited`() = runTest {
    titleLinks.forEach { (path, link) ->
      server.enqueue(MockResponse().setResponseCode(429))

      assertEquals(
          path,
          ApiResult.Failure(ApiError.RateLimited),
          repository.link(TitleId("tt1743283")),
      )
    }
  }

  @Test
  fun `first authenticated request logs the device in, then sends its token`() = runTest {
    server.enqueue(MockResponse().setBody("\"login-token\""))
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))
    val credentials = FakeDeviceCredentials()

    authenticated(credentials).randomTitles(unfiltered, emptySet()).titles()

    val login = server.takeRequest()
    assertEquals("POST", login.method)
    assertEquals("/rpc/device_login", login.path)
    assertEquals("""{"p_device_id":"$DEVICE_ID"}""", login.body.readUtf8())
    val titles = server.takeRequest()
    assertEquals("GET", titles.method)
    assertEquals("Bearer login-token", titles.getHeader("Authorization"))
    assertEquals("login-token", credentials.storedToken)
    assertEquals(2, server.requestCount)
  }

  @Test
  fun `a stored token is sent without logging in`() = runTest {
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))

    authenticated(FakeDeviceCredentials(storedToken = "stored"))
        .randomTitles(unfiltered, emptySet())
        .titles()

    val request = server.takeRequest()
    assertEquals("Bearer stored", request.getHeader("Authorization"))
    assertEquals(1, server.requestCount)
  }

  @Test
  fun `a 401 on a title request logs in again and retries once`() = runTest {
    val credentials = enqueueExpiredTokenRenewal()
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))

    authenticated(credentials).randomTitles(unfiltered, emptySet()).titles()

    assertEquals("GET", takeRenewedRetry(credentials).method)
  }

  @Test
  fun `a second 401 is Unexpected and is not retried again`() = runTest {
    server.enqueue(MockResponse().setResponseCode(401))
    server.enqueue(MockResponse().setBody("\"renewed\""))
    server.enqueue(MockResponse().setResponseCode(401))

    val result =
        authenticated(FakeDeviceCredentials(storedToken = "expired"))
            .randomTitles(unfiltered, emptySet())

    assertEquals(ApiResult.Failure(ApiError.Unexpected), result)
    assertEquals(3, server.requestCount)
  }

  @Test
  fun `a token another caller replaced is retried instead of logging in again`() = runTest {
    server.dispatcher =
        object : Dispatcher() {
          override fun dispatch(request: RecordedRequest): MockResponse =
              if (request.getHeader("Authorization") == "Bearer expired") {
                MockResponse().setResponseCode(401)
              } else {
                MockResponse().setBody(rows(ids = 0 until 20))
              }
        }

    authenticated(ReplacedTokenCredentials()).randomTitles(unfiltered, emptySet()).titles()

    assertEquals("Bearer expired", server.takeRequest().getHeader("Authorization"))
    assertEquals("Bearer replaced", server.takeRequest().getHeader("Authorization"))
    assertEquals(2, server.requestCount)
  }

  @Test
  fun `a rate-limited login gives RateLimited`() = runTest {
    server.enqueue(MockResponse().setResponseCode(429))

    assertEquals(
        ApiResult.Failure(ApiError.RateLimited),
        authenticated(FakeDeviceCredentials()).randomTitles(unfiltered, emptySet()),
    )
  }

  @Test
  fun `a failed login gives Unexpected`() = runTest {
    server.enqueue(MockResponse().setResponseCode(500))

    assertEquals(
        ApiResult.Failure(ApiError.Unexpected),
        authenticated(FakeDeviceCredentials()).randomTitles(unfiltered, emptySet()),
    )
  }

  @Test
  fun `a dropped login connection gives Unreachable`() = runTest {
    repeat(3) {
      server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
    }

    assertEquals(
        ApiResult.Failure(ApiError.Unreachable),
        authenticated(FakeDeviceCredentials()).randomTitles(unfiltered, emptySet()),
    )
  }

  @Test
  fun `matchCount reads the total from Content-Range`() = runTest {
    listOf("0-199/20974" to 20974, "*/0" to 0).forEach { (range, total) ->
      server.enqueue(MockResponse().setResponseCode(206).setHeader("Content-Range", range))

      assertEquals(range, ApiResult.Success(total), repository.matchCount(unfiltered))
    }
  }

  @Test
  fun `matchCount asks for an exact count of the same filters with the device token`() = runTest {
    val filters =
        Filters(
            kinds = TitleKinds.Shows,
            ratingTenths = Bounds(min = 50, max = 85),
            years = Bounds(min = 1965, max = null),
            minVotes = 5_000,
            genres =
                mapOf(
                    Genre.Drama to GenreChoice.Included,
                    Genre.Horror to GenreChoice.Excluded,
                ),
        )
    val repository = authenticated(FakeDeviceCredentials(storedToken = "jwt"))
    server.enqueue(MockResponse().setBody(rows(ids = 0 until 20)))
    repository.randomTitles(filters, emptySet())
    val rolled = server.takeRequest().filterQuery()
    server.enqueue(MockResponse().setHeader("Content-Range", "0-199/20974"))

    repository.matchCount(filters)

    val request = server.takeRequest()
    assertEquals("HEAD", request.method)
    assertEquals("/title_full", checkNotNull(request.requestUrl).encodedPath)
    assertEquals("count=exact", request.getHeader("Prefer"))
    assertEquals("Bearer jwt", request.getHeader("Authorization"))
    assertTrue(rolled.isNotEmpty())
    assertEquals(rolled, request.filterQuery())
    assertEquals(2, server.requestCount)
  }

  @Test
  fun `matchCount fails on a missing or unreadable Content-Range and on errors`() = runTest {
    val failures =
        mapOf(
            ApiError.Unexpected to
                listOf(
                    MockResponse(),
                    MockResponse().setHeader("Content-Range", "0-199/*"),
                    MockResponse().setHeader("Content-Range", "garbage"),
                    MockResponse().setResponseCode(500),
                ),
            ApiError.RateLimited to listOf(MockResponse().setResponseCode(429)),
            ApiError.Unreachable to
                List(3) { MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST) },
        )

    failures.forEach { (error, responses) ->
      responses.forEach { response ->
        server.enqueue(response)

        assertEquals(ApiResult.Failure(error), repository.matchCount(unfiltered))
        server.takeRequest()
      }
    }
  }

  @Test
  fun `notSuggestedIds pages through the watched list 200 rows at a time with the device token`() =
      runTest {
        server.enqueue(MockResponse().setBody(watchedRows(0 until 200)))
        server.enqueue(MockResponse().setBody(watchedRows(200 until 400)))
        server.enqueue(MockResponse().setBody(watchedRows(400 until 405)))

        val ids = authenticated(FakeDeviceCredentials(storedToken = "jwt")).notSuggestedIds()

        assertEquals(ApiResult.Success((0 until 405).map { TitleId("tt$it") }), ids)
        val requests = List(3) { server.takeRequest() }
        requests.forEach { request ->
          assertEquals("GET", request.method)
          assertEquals("Bearer jwt", request.getHeader("Authorization"))
          val url = checkNotNull(request.requestUrl)
          assertEquals("/watched", url.encodedPath)
          assertEquals("tconst", url.queryParameter("select"))
          assertEquals("created_at.desc,tconst", url.queryParameter("order"))
          assertEquals("200", url.queryParameter("limit"))
        }
        assertEquals(
            listOf("0", "200", "400"),
            requests.map { checkNotNull(it.requestUrl).queryParameter("offset") },
        )
        assertEquals(3, server.requestCount)
      }

  @Test
  fun `notSuggestedIds stops at an empty page after a full one`() = runTest {
    server.enqueue(MockResponse().setBody(watchedRows(0 until 200)))
    server.enqueue(MockResponse().setBody("[]"))

    val ids = repository.notSuggestedIds()

    assertEquals(200, ids.getOrNull()?.size)
    assertEquals(2, server.requestCount)
  }

  @Test
  fun `notSuggestedIds fails when any page fails`() = runTest {
    server.enqueue(MockResponse().setBody(watchedRows(0 until 200)))
    server.enqueue(MockResponse().setResponseCode(429))

    assertEquals(ApiResult.Failure(ApiError.RateLimited), repository.notSuggestedIds())
  }

  @Test
  fun `setNotSuggested adds the title, ignoring a duplicate, with the device token`() = runTest {
    server.enqueue(MockResponse().setResponseCode(201))

    val result =
        authenticated(FakeDeviceCredentials(storedToken = "jwt"))
            .setNotSuggested(TitleId("tt0111161"), notSuggested = true)

    assertEquals(ApiResult.Success(Unit), result)
    val request = server.takeRequest()
    assertEquals("POST", request.method)
    assertEquals("/watched", request.path)
    assertEquals("""{"tconst":"tt0111161"}""", request.body.readUtf8())
    assertEquals("resolution=ignore-duplicates", request.getHeader("Prefer"))
    assertEquals("Bearer jwt", request.getHeader("Authorization"))
  }

  @Test
  fun `setNotSuggested false deletes the title with the device token`() = runTest {
    server.enqueue(MockResponse().setResponseCode(204))

    val result =
        authenticated(FakeDeviceCredentials(storedToken = "jwt"))
            .setNotSuggested(TitleId("tt0111161"), notSuggested = false)

    assertEquals(ApiResult.Success(Unit), result)
    val request = server.takeRequest()
    assertEquals("DELETE", request.method)
    assertEquals("eq.tt0111161", checkNotNull(request.requestUrl).queryParameter("tconst"))
    assertEquals("/watched", checkNotNull(request.requestUrl).encodedPath)
    assertEquals("Bearer jwt", request.getHeader("Authorization"))
  }

  @Test
  fun `setNotSuggested fails on an error status`() = runTest {
    server.enqueue(MockResponse().setResponseCode(500))

    assertEquals(
        ApiResult.Failure(ApiError.Unexpected),
        repository.setNotSuggested(TitleId("tt1"), notSuggested = true),
    )
  }

  @Test
  fun `titlesById asks for at most 200 ids a request, without the device token`() = runTest {
    repeat(3) { server.enqueue(MockResponse().setBody(rows(ids = 0 until 1))) }
    val ids = (0 until 450).map { TitleId("tt$it") }

    val titles = authenticated(FakeDeviceCredentials(storedToken = "jwt")).titlesById(ids).titles()

    assertEquals(3, titles.size)
    val requested =
        List(3) {
          val request = server.takeRequest()
          assertNull(request.getHeader("Authorization"))
          val url = checkNotNull(request.requestUrl)
          assertEquals("/title_full", url.encodedPath)
          val tconst = url.param("tconst")
          assertTrue(tconst, tconst.startsWith("in.(") && tconst.endsWith(")"))
          tconst.removeSurrounding("in.(", ")").split(",")
        }
    assertEquals(listOf(200, 200, 50), requested.map { it.size })
    assertEquals(ids.map { it.value }, requested.flatten())
    assertEquals(3, server.requestCount)
  }

  @Test
  fun `titlesById of no ids sends nothing`() = runTest {
    assertEquals(ApiResult.Success(emptyList<Title>()), repository.titlesById(emptyList()))
    assertEquals(0, server.requestCount)
  }

  private fun assertFailure(expected: ApiError, vararg responses: MockResponse) = runTest {
    responses.forEach(server::enqueue)

    assertEquals(ApiResult.Failure(expected), repository.randomTitles(unfiltered, emptySet()))
  }

  private val unfiltered =
      Filters(TitleKinds.Both, Bounds(null, null), Bounds(null, null), 0, emptyMap())

  private fun recordedRows() =
      checkNotNull(javaClass.getResource("/data/title_full.json")).readText()

  private fun RecordedRequest.filterQuery() =
      checkNotNull(requestUrl)
          .encodedQuery
          .orEmpty()
          .split("&")
          .filterNot {
            it.substringBefore("=") in setOf("rnd", "order", "limit")
          }
          .sorted()

  private fun takeRequestUrl() = checkNotNull(server.takeRequest().requestUrl)

  private fun authenticated(credentials: DeviceCredentialsStore) =
      ApiTitleRepository(DataModule.okHttpClient(), DataModule.json(), server.url("/"), credentials)

  private fun enqueueExpiredTokenRenewal(): FakeDeviceCredentials {
    server.enqueue(MockResponse().setResponseCode(401))
    server.enqueue(MockResponse().setBody("\"renewed\""))
    return FakeDeviceCredentials(storedToken = "expired")
  }

  /** Checks the rejected request, the login, and the retried request; returns the retry. */
  private fun takeRenewedRetry(credentials: FakeDeviceCredentials): RecordedRequest {
    assertEquals("Bearer expired", server.takeRequest().getHeader("Authorization"))
    val login = server.takeRequest()
    assertEquals("/rpc/device_login", login.path)
    assertEquals("""{"p_device_id":"$DEVICE_ID"}""", login.body.readUtf8())
    val retried = server.takeRequest()
    assertEquals("Bearer renewed", retried.getHeader("Authorization"))
    assertEquals("renewed", credentials.storedToken)
    assertEquals(3, server.requestCount)
    return retried
  }

  @Test
  fun `keeps a title with a genre this build does not know, leaving that genre out`() = runTest {
    val unknown = row(tconst = "tt1", genres = """["Drama","Not-A-Genre","Sci-Fi"]""")
    server.enqueue(MockResponse().setBody("[$unknown]"))
    server.enqueue(MockResponse().setBody("[]"))

    val titles = repository.randomTitles(unfiltered, emptySet()).titles()

    assertEquals(listOf(listOf(Genre.Drama, Genre.SciFi)), titles.map { it.genres })
  }

  private fun HttpUrl.param(name: String) = checkNotNull(queryParameter(name))

  private fun rows(ids: IntRange) = ids.joinToString(",", "[", "]") { row(tconst = "tt$it") }

  private fun watchedRows(ids: IntRange) =
      ids.joinToString(",", "[", "]") { """{"tconst":"tt$it"}""" }

  private fun row(
      tconst: String,
      titleType: String = "movie",
      genres: String = "[]",
      trailerUrl: String? = null,
  ) =
      """{"tconst":"$tconst","primaryTitle":"A title","titleType":"$titleType",""" +
          """"startYear":2000,""" +
          """"runtimeMinutes":90,"averageRating":7.5,"numVotes":100,"genres":$genres,""" +
          """"rnd":0.5,""" +
          """"plot":null,"posterUrl":null,"plexUrl":null""" +
          (trailerUrl?.let { ""","trailerUrl":"$it"""" } ?: "") +
          "}"

  private fun ApiResult<List<Title>>.titles(): List<Title> {
    assertTrue("Expected Success, got $this", this is ApiResult.Success)
    return (this as ApiResult.Success).value
  }
}

private const val DEVICE_ID = "0123456789abcdef0123456789abcdef"

private class FakeDeviceCredentials(
    private val id: String = DEVICE_ID,
    var storedToken: String? = null,
) : DeviceCredentialsStore {
  override fun deviceId(): DeviceId = DeviceId(id)

  override fun token(): AuthToken? = storedToken?.let(::AuthToken)

  override fun setToken(token: AuthToken?) {
    storedToken = token?.value
  }
}

/**
 * Returns "expired" to the request and "replaced" to the refresh, as if another caller logged in.
 */
private class ReplacedTokenCredentials : DeviceCredentialsStore {
  private var reads = 0

  override fun deviceId(): DeviceId = DeviceId(DEVICE_ID)

  override fun token(): AuthToken = AuthToken(if (reads++ == 0) "expired" else "replaced")

  override fun setToken(token: AuthToken?) {
    error("Must reuse the stored token")
  }
}
