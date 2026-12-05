package com.rasmuskard.whatwatch.data

import okhttp3.HttpUrl.Companion.toHttpUrl

class FakeReleaseRepository(
    private val result: ApiResult<NewerRelease?> = ApiResult.Success(null),
) : ReleaseRepository {
  override suspend fun newerRelease(): ApiResult<NewerRelease?> = result
}

fun fakeRelease(
    version: String,
    installed: String = "0.1.0",
    notes: ReleaseNotes = ReleaseNotes(),
) =
    NewerRelease(
        Release(
            checkNotNull(AppVersion.parse(version)),
            "https://example.com/v$version/app-release.apk".toHttpUrl(),
        ),
        checkNotNull(AppVersion.parse(installed)),
        notes,
    )
