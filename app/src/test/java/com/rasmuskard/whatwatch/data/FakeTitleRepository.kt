package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel

/**
 * Answers each [randomTitles] call with the next result passed to [respond], each [matchCount] call
 * with the next result passed to [respondCount], and each [plexUrl] and [trailerUrl] call with the
 * result passed to [respondPlex] or [respondTrailer] for its id. Each [notSuggestedIds],
 * [setNotSuggested] and [titlesById] call gets the next result passed to [respondNotSuggested],
 * [respondWrite] or [respondTitlesById].
 */
class FakeTitleRepository : TitleRepository {
  private val batches = Channel<ApiResult<List<Title>>>(Channel.UNLIMITED)
  private val counts = Channel<ApiResult<Int>>(Channel.UNLIMITED)
  private val plexUrls = mutableMapOf<TitleId, CompletableDeferred<ApiResult<String?>>>()
  private val trailerUrls = mutableMapOf<TitleId, CompletableDeferred<ApiResult<String?>>>()
  private val notSuggestedLists = Channel<ApiResult<List<TitleId>>>(Channel.UNLIMITED)
  private val writes = Channel<ApiResult<Unit>>(Channel.UNLIMITED)
  private val titlesById = Channel<ApiResult<List<Title>>>(Channel.UNLIMITED)

  val batchRequests = mutableListOf<BatchRequest>()

  val countRequests = mutableListOf<Filters>()

  val plexRequests = mutableListOf<TitleId>()

  val trailerRequests = mutableListOf<TitleId>()

  /** Each Don't suggest again write: the title and the mark asked for. */
  val writeRequests = mutableListOf<Pair<TitleId, Boolean>>()

  val titlesByIdRequests = mutableListOf<Collection<TitleId>>()

  fun respond(result: ApiResult<List<Title>>) {
    batches.trySend(result)
  }

  fun respondCount(result: ApiResult<Int>) {
    counts.trySend(result)
  }

  fun respondPlex(id: TitleId, result: ApiResult<String?>) {
    plexUrls.getOrPut(id) { CompletableDeferred() }.complete(result)
  }

  fun respondTrailer(id: TitleId, result: ApiResult<String?>) {
    trailerUrls.getOrPut(id) { CompletableDeferred() }.complete(result)
  }

  fun respondNotSuggested(result: ApiResult<List<TitleId>>) {
    notSuggestedLists.trySend(result)
  }

  fun respondWrite(result: ApiResult<Unit>) {
    writes.trySend(result)
  }

  fun respondTitlesById(result: ApiResult<List<Title>>) {
    titlesById.trySend(result)
  }

  override suspend fun randomTitles(
      filters: Filters,
      excluding: Set<TitleId>,
  ): ApiResult<List<Title>> {
    batchRequests += BatchRequest(filters, excluding)
    return batches.receive()
  }

  override suspend fun matchCount(filters: Filters): ApiResult<Int> {
    countRequests += filters
    return counts.receive()
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> {
    plexRequests += id
    return plexUrls.getOrPut(id) { CompletableDeferred() }.await()
  }

  override suspend fun trailerUrl(id: TitleId): ApiResult<String?> {
    trailerRequests += id
    return trailerUrls.getOrPut(id) { CompletableDeferred() }.await()
  }

  override suspend fun notSuggestedIds(): ApiResult<List<TitleId>> = notSuggestedLists.receive()

  override suspend fun setNotSuggested(id: TitleId, notSuggested: Boolean): ApiResult<Unit> {
    writeRequests += id to notSuggested
    return writes.receive()
  }

  override suspend fun titlesById(ids: Collection<TitleId>): ApiResult<List<Title>> {
    titlesByIdRequests += ids
    return titlesById.receive()
  }
}

data class BatchRequest(val filters: Filters, val excluding: Set<TitleId>)

fun fakeTitle(
    index: Int,
    name: String = "Title $index",
    plexUrl: String? = null,
    trailerUrl: String? = null,
) =
    Title(
        id = TitleId("tt$index"),
        name = name,
        type = TitleType.Movie,
        year = 2000,
        runtimeMinutes = null,
        rating = 7.0,
        votes = 1000,
        genres = listOf(Genre.Drama),
        plot = null,
        posterUrl = null,
        plexUrl = plexUrl,
        trailerUrl = trailerUrl,
    )
