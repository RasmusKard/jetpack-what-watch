package com.rasmuskard.whatwatch.data

import okhttp3.HttpUrl.Companion.toHttpUrl

/** Answers every [newerRelease] call with [result]. */
class FakeReleaseRepository(private val result: ApiResult<Release?> = ApiResult.Success(null)) :
    ReleaseRepository {
  override suspend fun newerRelease(): ApiResult<Release?> = result
}

fun fakeRelease(version: String) =
    Release(
        checkNotNull(AppVersion.parse(version)),
        "https://example.com/v$version/app-release.apk".toHttpUrl(),
    )
