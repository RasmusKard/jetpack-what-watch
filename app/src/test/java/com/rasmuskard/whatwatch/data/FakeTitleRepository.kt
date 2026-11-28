package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.channels.Channel

/**
 * Answers each [randomTitles] call with the next result passed to [respond], and each [plexUrl]
 * call with the next result passed to [respondPlex], suspending until one is there.
 */
class FakeTitleRepository : TitleRepository {
  private val batches = Channel<ApiResult<List<Title>>>(Channel.UNLIMITED)
  private val plexUrls = Channel<ApiResult<String?>>(Channel.UNLIMITED)

  val batchRequests = mutableListOf<Filters>()

  val plexRequests = mutableListOf<TitleId>()

  fun respond(result: ApiResult<List<Title>>) {
    batches.trySend(result)
  }

  fun respondPlex(result: ApiResult<String?>) {
    plexUrls.trySend(result)
  }

  override suspend fun randomTitles(filters: Filters): ApiResult<List<Title>> {
    batchRequests += filters
    return batches.receive()
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> {
    plexRequests += id
    return plexUrls.receive()
  }
}

fun fakeTitle(index: Int, name: String = "Title $index", plexUrl: String? = null) =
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
        plexUrl = plexUrl,
    )
