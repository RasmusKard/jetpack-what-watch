package com.rasmuskard.whatwatch.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Mark
import com.rasmuskard.whatwatch.data.Marks
import com.rasmuskard.whatwatch.data.MarksRepository
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.data.getOrNull
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ResultPage {
  data class Showing(val title: Title) : ResultPage

  sealed interface Status : ResultPage

  data object Loading : Status

  data object NoMatch : Status

  data class Failed(val error: ApiError) : Status

  /** The session has shown as many titles as a batch request can leave out. */
  data object SessionFull : Status
}

/**
 * The rolls that found a title, oldest first, then [last], the latest roll when it found none, the
 * [index] of the page on screen, [upcomingPosterUrl], the poster of the title the next roll shows
 * when that title is known, and the [marks] the viewer has put on titles.
 */
data class ResultUiState(
    val shown: List<ResultPage.Showing>,
    val last: ResultPage.Status?,
    val index: Int,
    val upcomingPosterUrl: String?,
    val marks: Marks = Marks(),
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
    private val marksRepository: MarksRepository,
) : ViewModel() {
  private val state =
      MutableStateFlow(
          ResultUiState(emptyList(), ResultPage.Loading, index = 0, upcomingPosterUrl = null),
      )
  val uiState: StateFlow<ResultUiState> = state.asStateFlow()

  private var unshown = emptyList<ResultPage.Showing>()
  private var refill: Job? = null

  init {
    viewModelScope.launch {
      marksRepository.marks.collect { marks -> state.update { it.copy(marks = marks) } }
    }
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

  fun toggle(mark: Mark, id: TitleId) = marksRepository.toggle(mark, id)

  /** Moves [by] pages through the history, back when negative, staying within it. */
  fun step(by: Int) = state.update {
    it.copy(index = (it.index + by).coerceIn(0, it.lastIndex))
  }

  private fun roll() {
    viewModelScope.launch {
      refill?.join()
      if (unshown.isEmpty()) {
        val excluded = state.value.shownIds()
        if (excluded.size >= MAX_EXCLUDED_TITLES) return@launch finishRoll(ResultPage.SessionFull)
        when (val result = repository.randomTitles(filters, excluded)) {
          is ApiResult.Failure -> return@launch finishRoll(ResultPage.Failed(result.error))
          is ApiResult.Success -> queue(result.value.map(ResultPage::Showing))
        }
      }
      val page = unshown.firstOrNull() ?: return@launch finishRoll(ResultPage.NoMatch)
      finishRoll(page)
      queue(unshown.drop(1))
      if (unshown.isEmpty()) startRefill()
    }
  }

  private fun finishRoll(page: ResultPage) = state.update {
    when (page) {
      is ResultPage.Showing -> it.copy(shown = it.shown + page, last = null)
      is ResultPage.Status -> it.copy(last = page)
    }
  }

  private fun startRefill() {
    val excluded = state.value.shownIds()
    if (excluded.size >= MAX_EXCLUDED_TITLES) return
    refill = viewModelScope.launch {
      repository.randomTitles(filters, excluded).getOrNull()?.let {
        queue(it.map(ResultPage::Showing))
      }
    }
  }

  private fun queue(pages: List<ResultPage.Showing>) {
    unshown = pages
    state.update { it.copy(upcomingPosterUrl = pages.firstOrNull()?.title?.posterUrl) }
    pages.firstOrNull()?.title?.let(::lookUpLinks)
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
      apply: Title.(url: String) -> Title,
  ) {
    val found = find(id).getOrNull() ?: return
    fun List<ResultPage.Showing>.withLink() = map {
      if (it.title.id == id) ResultPage.Showing(it.title.apply(found)) else it
    }
    unshown = unshown.withLink()
    state.update { it.copy(shown = it.shown.withLink()) }
  }

  @AssistedFactory
  interface Factory {
    fun create(filters: Filters): ResultViewModel
  }
}

private fun ResultUiState.shownIds() = shown.mapTo(HashSet()) { it.title.id }

private const val MAX_EXCLUDED_TITLES = 1000
