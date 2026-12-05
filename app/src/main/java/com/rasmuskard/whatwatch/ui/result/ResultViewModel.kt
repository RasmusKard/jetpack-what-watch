package com.rasmuskard.whatwatch.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.getOrNull
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ResultPage {
  /** [plexUrl] and [trailerUrl] are null while no such link for [title] is known. */
  data class Showing(val title: Title, val plexUrl: String?, val trailerUrl: String?) : ResultPage

  sealed interface Status : ResultPage

  data object Loading : Status

  data object NoMatch : Status

  data class Failed(val error: ApiError) : Status

  /** The session has shown as many titles as a batch request can leave out. */
  data object SessionFull : Status
}

/**
 * The rolls that found a title, oldest first, then [last], the latest roll when it found none, and
 * the [index] of the page on screen.
 */
data class ResultUiState(
    val shown: List<ResultPage.Showing>,
    val last: ResultPage.Status?,
    val index: Int,
) {
  val lastIndex: Int
    get() = if (last == null) shown.lastIndex else shown.size

  val page: ResultPage
    get() = shown.getOrNull(index) ?: checkNotNull(last)

  val hasPrevious: Boolean
    get() = index > 0

  val hasNext: Boolean
    get() = index < lastIndex
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel
@AssistedInject
constructor(
    @Assisted private val filters: Filters,
    private val repository: TitleRepository,
) : ViewModel() {
  private val state = MutableStateFlow(ResultUiState(emptyList(), ResultPage.Loading, index = 0))
  val uiState: StateFlow<ResultUiState> = state.asStateFlow()

  private var unshown = emptyList<Title>()

  init {
    roll()
  }

  /** Shows the roll in progress, or starts a new one at the end of the history. */
  fun rollAgain() {
    val current = state.value
    if (current.last == ResultPage.Loading) {
      state.value = current.copy(index = current.lastIndex)
      return
    }
    state.value = current.copy(last = ResultPage.Loading, index = current.shown.size)
    roll()
  }

  fun showPrevious() = step(-1)

  fun showNext() = step(1)

  private fun step(by: Int) = state.update {
    it.copy(index = (it.index + by).coerceIn(0, it.lastIndex))
  }

  private fun roll() {
    viewModelScope.launch {
      if (unshown.isEmpty()) {
        val excluded = state.value.shown.mapTo(HashSet()) { it.title.id }
        if (excluded.size >= MAX_EXCLUDED_TITLES) return@launch finishRoll(ResultPage.SessionFull)
        when (val result = repository.randomTitles(filters, excluded)) {
          is ApiResult.Failure -> return@launch finishRoll(ResultPage.Failed(result.error))
          is ApiResult.Success -> unshown = result.value
        }
      }
      val title = unshown.firstOrNull() ?: return@launch finishRoll(ResultPage.NoMatch)
      unshown = unshown.drop(1)
      finishRoll(ResultPage.Showing(title, title.plexUrl, title.trailerUrl))
      lookUpLinks(title)
    }
  }

  private fun finishRoll(page: ResultPage) = state.update {
    when (page) {
      is ResultPage.Showing -> it.copy(shown = it.shown + page, last = null)
      is ResultPage.Status -> it.copy(last = page)
    }
  }

  private fun lookUpLinks(title: Title) {
    if (title.plexUrl == null) {
      viewModelScope.launch { lookUp(title.id, repository::plexUrl) { copy(plexUrl = it) } }
    }
    if (title.trailerUrl == null) {
      viewModelScope.launch { lookUp(title.id, repository::trailerUrl) { copy(trailerUrl = it) } }
    }
  }

  private suspend fun lookUp(
      id: TitleId,
      find: suspend (TitleId) -> ApiResult<String?>,
      apply: ResultPage.Showing.(url: String) -> ResultPage.Showing,
  ) {
    val found = find(id).getOrNull() ?: return
    state.update { current ->
      current.copy(shown = current.shown.map { if (it.title.id == id) it.apply(found) else it })
    }
  }

  @AssistedFactory
  interface Factory {
    fun create(filters: Filters): ResultViewModel
  }
}

private const val MAX_EXCLUDED_TITLES = 1000
