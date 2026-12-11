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

class MarksRepository(
    private val titles: TitleRepository,
    private val watchlistStore: WatchlistStore,
    private val scope: CoroutineScope,
) {
  private val state = MutableStateFlow(Marks(watchlist = watchlistStore.watchlist()))
  val marks: StateFlow<Marks> = state.asStateFlow()
  private val serverLock = Mutex()

  /**
   * Puts [mark] on the title [id], or takes it off when it is on. A Don't suggest again change is
   * taken back when the server refuses it.
   */
  fun toggle(mark: Mark, id: TitleId) {
    val updated = state.updateAndGet { it.marked(mark, id, on = id !in it.of(mark)) }
    when (mark) {
      Mark.Watchlist -> watchlistStore.save(updated.watchlist)
      Mark.NotSuggested ->
          scope.launch(start = CoroutineStart.UNDISPATCHED) { serverLock.withLock { send(id) } }
    }
  }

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

private fun merged(
    server: List<TitleId>,
    before: Set<TitleId>,
    now: List<TitleId>,
): List<TitleId> {
  val added = now.filterNot { it in before }
  val removed = before - now.toSet()
  return added + server.filterNot { it in removed || it in added }
}
