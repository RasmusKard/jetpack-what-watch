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

  private fun repository(url: HttpUrl? = server.url("/releases")) =
      GitHubReleaseRepository(DataModule.okHttpClient(), DataModule.json(), url, running)

  @Test
  fun `one release behind gives its version, its apk asset's URL and its notes`() = runTest {
    server.enqueue(
        MockResponse()
            .setBody(
                releases(
                    release(
                        "v0.2.0",
                        notes("Add trailers", "Fix the count"),
                        "notes.txt" to "https://example.com/notes.txt",
                        "what-watch.apk" to "https://example.com/what-watch.apk",
                    ),
                    release("v0.1.0", notes("Add the filters", "Fix the start"), APK),
                ),
            ),
    )

    assertEquals(
        ApiResult.Success(
            NewerRelease(
                Release(AppVersion(0, 2, 0), "https://example.com/what-watch.apk".toHttpUrl()),
                installed = running,
                ReleaseNotes(new = listOf("Add trailers"), fixed = listOf("Fix the count")),
            ),
        ),
        repository().newerRelease(),
    )
    assertEquals("/releases", server.takeRequest().path)
  }

  @Test
  fun `three releases behind gives the latest, with every newer release's notes, newest first`() =
      runTest {
        server.enqueue(
            MockResponse()
                .setBody(
                    releases(
                        release("v0.3.0", notes("Add C", "Fix C"), APK),
                        release("v0.4.0", notes("Add D", "Fix D"), LATEST_APK),
                        release("v0.1.0", notes("Add A", "Fix A"), APK),
                        release("v0.2.0", notes("Add B", "Fix B"), APK),
                    ),
                ),
        )

        val newer = (repository().newerRelease() as ApiResult.Success).value

        assertEquals(Release(AppVersion(0, 4, 0), LATEST_APK.second.toHttpUrl()), newer?.latest)
        assertEquals(
            ReleaseNotes(
                new = listOf("Add D", "Add C", "Add B"),
                fixed = listOf("Fix D", "Fix C", "Fix B"),
            ),
            newer?.notes,
        )
      }

  @Test
  fun `drafts, prereleases and tags that are no version are skipped`() = runTest {
    server.enqueue(
        MockResponse()
            .setBody(
                releases(
                    release("v0.5.0", notes("Add E", "Fix E"), APK, draft = true),
                    release("v0.4.0", notes("Add D", "Fix D"), APK, prerelease = true),
                    release("nightly", notes("Add N", "Fix N"), APK),
                    release("v0.2.0", notes("Add B", "Fix B"), LATEST_APK),
                ),
            ),
    )

    val newer = (repository().newerRelease() as ApiResult.Success).value

    assertEquals(AppVersion(0, 2, 0), newer?.latest?.version)
    assertEquals(ReleaseNotes(listOf("Add B"), listOf("Fix B")), newer?.notes)
  }

  @Test
  fun `only the same or older releases give no release`() = runTest {
    server.enqueue(MockResponse().setBody(releases(release("v0.1.0", "", APK))))
    server.enqueue(MockResponse().setBody(releases(release("v0.0.9", "", APK))))
    server.enqueue(MockResponse().setBody(releases()))

    assertEquals(List(3) { ApiResult.Success(null) }, List(3) { repository().newerRelease() })
  }

  @Test
  fun `no feed URL gives no release and sends no request`() = runTest {
    assertEquals(ApiResult.Success(null), repository(url = null).newerRelease())
    assertEquals(0, server.requestCount)
  }

  @Test
  fun `404 gives no release`() = runTest {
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
  fun `another error status, no apk on the latest release or an unreadable body are unexpected`() =
      runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(
            MockResponse()
                .setBody(
                    releases(
                        release("v0.3.0", "", "notes.txt" to "https://example.com/n"),
                        release("v0.2.0", "", APK),
                    ),
                ),
        )
        server.enqueue(MockResponse().setBody(release("v0.2.0", "", APK)))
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
private val LATEST_APK = "app-release.apk" to "https://example.com/latest/app-release.apk"

private fun releases(vararg releases: String) = releases.joinToString(",", "[", "]")

private fun release(
    tag: String,
    body: String,
    vararg assets: Pair<String, String>,
    draft: Boolean = false,
    prerelease: Boolean = false,
) =
    """
    {
      "tag_name": "$tag",
      "body": ${DataModule.json().encodeToString(body)},
      "draft": $draft,
      "prerelease": $prerelease,
      "assets": [${assets.joinToString(",") { (name, url) ->
        """{"name": "$name", "size": 1734728, "browser_download_url": "$url"}"""
      }}]
    }
    """

private fun notes(feature: String, fix: String) =
    "## 1.0.0\n\n### Features\n\n* $feature ([abc1234](https://x/c))\n\n### Bug Fixes\n\n* $fix\n"
