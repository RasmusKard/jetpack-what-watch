package com.rasmuskard.whatwatch.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleRepository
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
  data object Loading : ResultPage

  /** [plexUrl] and [trailerUrl] are null while no such link for [title] is known. */
  data class Showing(val title: Title, val plexUrl: String?, val trailerUrl: String?) : ResultPage

  data object NoMatch : ResultPage

  data class Failed(val error: ApiError) : ResultPage
}

/**
 * Every roll so far, oldest first, and the [index] of the one on screen. Only the last page can be
 * other than [ResultPage.Showing].
 */
data class ResultUiState(val pages: List<ResultPage>, val index: Int) {
  val page: ResultPage
    get() = pages[index]

  val hasPrevious: Boolean
    get() = index > 0

  val hasNext: Boolean
    get() = index < pages.lastIndex
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel
@AssistedInject
constructor(
    @Assisted private val filters: Filters,
    private val repository: TitleRepository,
) : ViewModel() {
  private val state = MutableStateFlow(ResultUiState(listOf(ResultPage.Loading), index = 0))
  val uiState: StateFlow<ResultUiState> = state.asStateFlow()

  private var unshown = emptyList<Title>()

  init {
    roll()
  }

  /** Shows the roll in progress, or starts a new one at the end of the history. */
  fun rollAgain() {
    val current = state.value
    if (current.pages.last() == ResultPage.Loading) {
      state.value = current.copy(index = current.pages.lastIndex)
      return
    }
    val shown = current.pages.filterIsInstance<ResultPage.Showing>()
    state.value = ResultUiState(shown + ResultPage.Loading, index = shown.size)
    roll()
  }

  fun showPrevious() = step(-1)

  fun showNext() = step(1)

  private fun step(by: Int) = state.update {
    it.copy(index = (it.index + by).coerceIn(it.pages.indices))
  }

  private fun roll() {
    viewModelScope.launch {
      if (unshown.isEmpty()) {
        when (val result = repository.randomTitles(filters)) {
          is ApiResult.Failure -> return@launch finishRoll(ResultPage.Failed(result.error))
          is ApiResult.Success -> unshown = result.value
        }
      }
      val title = unshown.firstOrNull() ?: return@launch finishRoll(ResultPage.NoMatch)
      unshown = unshown.drop(1)
      val recorded = repository.markSeen(title.id)
      if (recorded is ApiResult.Failure) return@launch finishRoll(ResultPage.Failed(recorded.error))
      finishRoll(ResultPage.Showing(title, title.plexUrl, trailerUrl = null))
      lookUpLinks(title)
    }
  }

  private fun finishRoll(page: ResultPage) = state.update {
    it.copy(pages = it.pages.dropLast(1) + page)
  }

  private fun lookUpLinks(title: Title) {
    if (title.plexUrl == null) {
      viewModelScope.launch { lookUp(title.id, repository::plexUrl) { copy(plexUrl = it) } }
    }
    viewModelScope.launch { lookUp(title.id, repository::trailerUrl) { copy(trailerUrl = it) } }
  }

  private suspend fun lookUp(
      id: TitleId,
      find: suspend (TitleId) -> ApiResult<String?>,
      apply: ResultPage.Showing.(url: String) -> ResultPage.Showing,
  ) {
    val found = (find(id) as? ApiResult.Success)?.value ?: return
    state.update { current ->
      current.copy(
          pages =
              current.pages.map {
                if (it is ResultPage.Showing && it.title.id == id) it.apply(found) else it
              },
      )
    }
  }

  @AssistedFactory
  interface Factory {
    fun create(filters: Filters): ResultViewModel
  }
}
