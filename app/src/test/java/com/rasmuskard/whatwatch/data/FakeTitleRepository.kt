package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel

/**
 * Answers each [randomTitles] call with the next result passed to [respond], each [matchCount] call
 * with the next result passed to [respondCount], each [plexUrl] call with the next result passed to
 * [respondPlex], each [trailerUrl] call with the result passed to [respondTrailer] for its id, and
 * each [markSeen] call with the next result passed to [respondSeen], or success when none is
 * queued. Records every [markSeen] id in order. [holdSeen] makes the next [markSeen] calls suspend
 * until [releaseSeen].
 */
class FakeTitleRepository : TitleRepository {
  private val batches = Channel<ApiResult<List<Title>>>(Channel.UNLIMITED)
  private val counts = Channel<ApiResult<MatchCount>>(Channel.UNLIMITED)
  private val plexUrls = Channel<ApiResult<String?>>(Channel.UNLIMITED)
  private val trailerUrls = mutableMapOf<TitleId, CompletableDeferred<ApiResult<String?>>>()
  private val seenResults = ArrayDeque<ApiResult<Unit>>()
  private var seenGate: CompletableDeferred<Unit>? = null

  val batchRequests = mutableListOf<Filters>()

  val countRequests = mutableListOf<Filters>()

  val plexRequests = mutableListOf<TitleId>()

  val trailerRequests = mutableListOf<TitleId>()

  val seenRequests = mutableListOf<TitleId>()

  fun respond(result: ApiResult<List<Title>>) {
    batches.trySend(result)
  }

  fun respondCount(result: ApiResult<MatchCount>) {
    counts.trySend(result)
  }

  fun respondPlex(result: ApiResult<String?>) {
    plexUrls.trySend(result)
  }

  fun respondTrailer(id: TitleId, result: ApiResult<String?>) {
    trailerUrls.getOrPut(id) { CompletableDeferred() }.complete(result)
  }

  fun respondSeen(result: ApiResult<Unit>) {
    seenResults.addLast(result)
  }

  fun holdSeen() {
    seenGate = CompletableDeferred()
  }

  fun releaseSeen() {
    seenGate?.complete(Unit)
    seenGate = null
  }

  override suspend fun randomTitles(filters: Filters): ApiResult<List<Title>> {
    batchRequests += filters
    return batches.receive()
  }

  override suspend fun matchCount(filters: Filters): ApiResult<MatchCount> {
    countRequests += filters
    return counts.receive()
  }

  override suspend fun plexUrl(id: TitleId): ApiResult<String?> {
    plexRequests += id
    return plexUrls.receive()
  }

  override suspend fun trailerUrl(id: TitleId): ApiResult<String?> {
    trailerRequests += id
    return trailerUrls.getOrPut(id) { CompletableDeferred() }.await()
  }

  override suspend fun markSeen(id: TitleId): ApiResult<Unit> {
    seenRequests += id
    seenGate?.await()
    return seenResults.removeFirstOrNull() ?: ApiResult.Success(Unit)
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
        genres = listOf(Genre.Drama),
        plot = null,
        posterUrl = null,
        plexUrl = plexUrl,
    )
