package com.rasmuskard.whatwatch.data

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class Release(val version: AppVersion, val apkUrl: HttpUrl)

/**
 * The latest release, newer than [installed], with the notes of every release after [installed].
 */
data class NewerRelease(val latest: Release, val installed: AppVersion, val notes: ReleaseNotes)

/** What changed: release-please's Features as [new] and its Bug Fixes as [fixed]. */
data class ReleaseNotes(
    val new: List<String> = emptyList(),
    val fixed: List<String> = emptyList(),
) {
  operator fun plus(other: ReleaseNotes) = ReleaseNotes(new + other.new, fixed + other.fixed)

  companion object {
    /**
     * Reads the items of a release-please body's Features and Bug Fixes sections, without their
     * links and commit hashes. Other sections, and a body with neither, give no items.
     */
    fun parse(body: String): ReleaseNotes {
      val sections = mutableMapOf<String, MutableList<String>>()
      var heading = ""
      for (line in body.lines()) {
        when {
          line.startsWith("#") -> heading = line.trimStart('#').trim()
          line.startsWith(ITEM) -> sections.getOrPut(heading) { mutableListOf() } += item(line)
        }
      }
      return ReleaseNotes(sections[FEATURES].orEmpty(), sections[BUG_FIXES].orEmpty())
    }

    private fun item(line: String) =
        line.removePrefix(ITEM).replace(LinkInParentheses, "").replace(Link, "$1").trim()
  }
}

interface ReleaseRepository {
  /**
   * The latest release when it is newer than this build; success with null when not, or when update
   * checks are off.
   */
  suspend fun newerRelease(): ApiResult<NewerRelease?>
}

/**
 * Reads GitHub's releases from [releasesUrl], its list of releases, and compares them with
 * [current]. Drafts, prereleases and tags that are no version are skipped. The notes gather every
 * newer release on the list's first page, newest first. A null [releasesUrl] turns update checks
 * off.
 */
class GitHubReleaseRepository(
    private val client: OkHttpClient,
    private val json: Json,
    private val releasesUrl: HttpUrl?,
    private val current: AppVersion,
) : ReleaseRepository {
  override suspend fun newerRelease(): ApiResult<NewerRelease?> {
    val url = releasesUrl ?: return ApiResult.Success(null)
    return try {
      withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
          when (response.code) {
            HTTP_NOT_FOUND -> ApiResult.Success(null)
            HTTP_FORBIDDEN,
            HTTP_TOO_MANY_REQUESTS -> ApiResult.Failure(ApiError.RateLimited)
            else ->
                if (response.isSuccessful) newerIn(checkNotNull(response.body).string())
                else ApiResult.Failure(ApiError.Unexpected)
          }
        }
      }
    } catch (_: IOException) {
      ApiResult.Failure(ApiError.Unreachable)
    }
  }

  private fun newerIn(body: String): ApiResult<NewerRelease?> {
    val releases =
        try {
          json.decodeFromString<List<GitHubRelease>>(body)
        } catch (_: IllegalArgumentException) {
          null
        }
    return if (releases == null) ApiResult.Failure(ApiError.Unexpected) else newerAmong(releases)
  }

  private fun newerAmong(releases: List<GitHubRelease>): ApiResult<NewerRelease?> {
    val newer =
        releases
            .filterNot { it.draft || it.prerelease }
            .mapNotNull { release -> AppVersion.parse(release.tagName)?.let { it to release } }
            .filter { (version, _) -> version > current }
            .sortedByDescending { (version, _) -> version }
    val (version, latest) = newer.firstOrNull() ?: return ApiResult.Success(null)
    val apkUrl =
        latest.assets.firstOrNull { it.name.endsWith(".apk") }?.downloadUrl?.toHttpUrlOrNull()
    val notes =
        newer.fold(ReleaseNotes()) { notes, (_, release) ->
          notes + ReleaseNotes.parse(release.body.orEmpty())
        }
    return if (apkUrl == null) ApiResult.Failure(ApiError.Unexpected)
    else ApiResult.Success(NewerRelease(Release(version, apkUrl), current, notes))
  }
}

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<ReleaseAsset> = emptyList(),
)

@Serializable
private data class ReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
)

private const val ITEM = "* "
private const val FEATURES = "Features"
private const val BUG_FIXES = "Bug Fixes"
private val LinkInParentheses = Regex("""\s*\(\[[^\]]*]\([^)]*\)\)""")
private val Link = Regex("""\[([^\]]*)]\([^)]*\)""")

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
