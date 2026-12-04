package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GitHubReleaseRepositoryTest {
  @get:Rule val server = MockWebServer()

  private val running = AppVersion(0, 1, 0)

  private fun repository(url: HttpUrl? = server.url("/releases/latest")) =
      GitHubReleaseRepository(DataModule.okHttpClient(), DataModule.json(), url, running)

  @Test
  fun `a newer tag gives its version and the apk asset's URL`() = runTest {
    server.enqueue(
        MockResponse()
            .setBody(
                release(
                    "v0.2.0",
                    "notes.txt" to "https://example.com/notes.txt",
                    "what-watch.apk" to "https://example.com/what-watch.apk",
                ),
            ),
    )

    assertEquals(
        ApiResult.Success(
            Release(AppVersion(0, 2, 0), "https://example.com/what-watch.apk".toHttpUrl()),
        ),
        repository().newerRelease(),
    )
    assertEquals("/releases/latest", server.takeRequest().path)
  }

  @Test
  fun `the same or an older tag gives no release`() = runTest {
    server.enqueue(MockResponse().setBody(release("v0.1.0", APK)))
    server.enqueue(MockResponse().setBody(release("v0.0.9", APK)))

    assertEquals(ApiResult.Success(null), repository().newerRelease())
    assertEquals(ApiResult.Success(null), repository().newerRelease())
  }

  @Test
  fun `no feed URL gives no release and sends no request`() = runTest {
    assertEquals(ApiResult.Success(null), repository(url = null).newerRelease())
    assertEquals(0, server.requestCount)
  }

  @Test
  fun `404, no release yet, gives no release`() = runTest {
    server.enqueue(MockResponse().setResponseCode(404))

    assertEquals(ApiResult.Success(null), repository().newerRelease())
  }

  @Test
  fun `403 and 429 are rate limits`() = runTest {
    server.enqueue(MockResponse().setResponseCode(403))
    server.enqueue(MockResponse().setResponseCode(429))

    assertEquals(ApiResult.Failure(ApiError.RateLimited), repository().newerRelease())
    assertEquals(ApiResult.Failure(ApiError.RateLimited), repository().newerRelease())
  }

  @Test
  fun `another error status, a bad tag, no apk asset or an unreadable body are unexpected`() =
      runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setBody(release("v0.2", APK)))
        server.enqueue(
            MockResponse().setBody(release("v0.2.0", "notes.txt" to "https://example.com/n")),
        )
        server.enqueue(MockResponse().setBody("<html>"))

        val results = List(4) { repository().newerRelease() }

        assertEquals(List(4) { ApiResult.Failure(ApiError.Unexpected) }, results)
      }

  @Test
  fun `a dropped connection is unreachable`() = runTest {
    server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

    assertEquals(ApiResult.Failure(ApiError.Unreachable), repository().newerRelease())
  }
}

private val APK = "app-release.apk" to "https://example.com/app-release.apk"

/** A latest-release body in the shape GitHub's API returns, trimmed to the fields that matter. */
private fun release(tag: String, vararg assets: Pair<String, String>) =
    """
    {
      "tag_name": "$tag",
      "draft": false,
      "prerelease": false,
      "assets": [${assets.joinToString(",") { (name, url) ->
        """{"name": "$name", "size": 1734728, "browser_download_url": "$url"}"""
      }}]
    }
    """
