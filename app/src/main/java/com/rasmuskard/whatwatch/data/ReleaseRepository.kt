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

interface ReleaseRepository {
  /**
   * The latest release when it is newer than this build; success with null when not, or when update
   * checks are off.
   */
  suspend fun newerRelease(): ApiResult<Release?>
}

/**
 * Reads GitHub's latest release from [releasesUrl] and compares it with [current]. A null
 * [releasesUrl] turns update checks off.
 */
class GitHubReleaseRepository(
    private val client: OkHttpClient,
    private val json: Json,
    private val releasesUrl: HttpUrl?,
    private val current: AppVersion,
) : ReleaseRepository {
  override suspend fun newerRelease(): ApiResult<Release?> {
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

  private fun newerIn(body: String): ApiResult<Release?> {
    val release =
        try {
          json.decodeFromString<LatestRelease>(body).toRelease()
        } catch (_: IllegalArgumentException) {
          null
        }
    return if (release == null) ApiResult.Failure(ApiError.Unexpected)
    else ApiResult.Success(release.takeIf { it.version > current })
  }
}

/** Null when the tag is not a version or no `.apk` asset has a valid URL. */
private fun LatestRelease.toRelease(): Release? {
  val version = AppVersion.parse(tagName)
  val apkUrl = assets.firstOrNull { it.name.endsWith(".apk") }?.downloadUrl?.toHttpUrlOrNull()
  return if (version == null || apkUrl == null) null else Release(version, apkUrl)
}

@Serializable
private data class LatestRelease(
    @SerialName("tag_name") val tagName: String,
    val assets: List<ReleaseAsset>,
)

@Serializable
private data class ReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
)

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TOO_MANY_REQUESTS = 429
