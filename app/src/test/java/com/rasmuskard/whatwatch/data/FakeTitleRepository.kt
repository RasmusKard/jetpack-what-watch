package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CompletableDeferred

/** Suspends every [randomTitles] call until the test passes a result to [respond]. */
class FakeTitleRepository : TitleRepository {
  private val result = CompletableDeferred<ApiResult<List<Title>>>()

  fun respond(result: ApiResult<List<Title>>) {
    this.result.complete(result)
  }

  override suspend fun randomTitles(filters: Filters): ApiResult<List<Title>> = result.await()
}

fun fakeTitle(index: Int, name: String = "Title $index") =
    Title(
        id = TitleId("tt$index"),
        name = name,
        type = TitleType.Movie,
        year = 2000,
        runtimeMinutes = null,
        rating = 7.0,
        votes = 1000,
        genres = listOf("Drama"),
        plot = null,
        posterUrl = null,
        plexUrl = null,
    )
