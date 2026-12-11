package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class Mark {
  Watchlist,
  NotSuggested,
}

/** The titles on the watchlist and those marked Don't suggest again, each newest first. */
data class Marks(
    val watchlist: List<TitleId> = emptyList(),
    val notSuggested: List<TitleId> = emptyList(),
) {
  fun of(mark: Mark): List<TitleId> =
      when (mark) {
        Mark.Watchlist -> watchlist
        Mark.NotSuggested -> notSuggested
      }
}

/**
 * The marks the viewer puts on titles. The watchlist is kept on this device through
 * [watchlistStore]; Don't suggest again is kept on the server, which then leaves those titles out
 * of rolls and match counts. Server writes run in [scope], so they outlive the screen that started
 * them.
 */
class MarksRepository(
    private val titles: TitleRepository,
    private val watchlistStore: WatchlistStore,
    private val scope: CoroutineScope,
) {
  private val state = MutableStateFlow(Marks(watchlist = watchlistStore.watchlist()))
  val marks: StateFlow<Marks> = state.asStateFlow()
  private val serverLock = Mutex()

  /**
   * Puts [mark] on the title [id], or takes it off when it is on, and shows that at once. A Don't
   * suggest again change reaches the server after every change made before it, and is taken back
   * when the server refuses it.
   */
  fun toggle(mark: Mark, id: TitleId) {
    val updated = state.updateAndGet { it.marked(mark, id, on = id !in it.of(mark)) }
    when (mark) {
      Mark.Watchlist -> watchlistStore.save(updated.watchlist)
      Mark.NotSuggested ->
          scope.launch(start = CoroutineStart.UNDISPATCHED) { serverLock.withLock { send(id) } }
    }
  }

  /**
   * Loads the Don't suggest again marks from the server. Marks changed while it loads keep their
   * change.
   */
  suspend fun refreshNotSuggested(): ApiResult<Unit> = serverLock.withLock {
    val before = state.value.notSuggested.toSet()
    when (val result = titles.notSuggestedIds()) {
      is ApiResult.Failure -> result
      is ApiResult.Success -> {
        state.update { it.copy(notSuggested = merged(result.value, before, it.notSuggested)) }
        ApiResult.Success(Unit)
      }
    }
  }

  private suspend fun send(id: TitleId) {
    val wanted = id in state.value.notSuggested
    if (titles.setNotSuggested(id, wanted) is ApiResult.Failure) {
      state.update { it.marked(Mark.NotSuggested, id, on = !wanted) }
    }
  }
}

private fun Marks.marked(mark: Mark, id: TitleId, on: Boolean): Marks {
  val ids = of(mark)
  val updated =
      when {
        !on -> ids - id
        id in ids -> ids
        else -> listOf(id) + ids
      }
  return when (mark) {
    Mark.Watchlist -> copy(watchlist = updated)
    Mark.NotSuggested -> copy(notSuggested = updated)
  }
}

/**
 * The [server] list, with the titles marked or unmarked between [before] and [now] as [now] has
 * them.
 */
private fun merged(
    server: List<TitleId>,
    before: Set<TitleId>,
    now: List<TitleId>,
): List<TitleId> {
  val added = now.filterNot { it in before }
  val removed = before - now.toSet()
  return added + server.filterNot { it in removed || it in added }
}
