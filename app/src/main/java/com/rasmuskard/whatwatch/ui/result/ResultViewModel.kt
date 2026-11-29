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
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ResultUiState {
  data object Loading : ResultUiState

  /** [plexUrl] and [trailerUrl] are null while no such link for [title] is known. */
  data class Showing(val title: Title, val plexUrl: String?, val trailerUrl: String?) :
      ResultUiState

  data object NoMatch : ResultUiState

  data class Failed(val error: ApiError) : ResultUiState
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel
@AssistedInject
constructor(
    @Assisted private val filters: Filters,
    private val repository: TitleRepository,
) : ViewModel() {
  private val state = MutableStateFlow<ResultUiState>(ResultUiState.Loading)
  val uiState: StateFlow<ResultUiState> = state.asStateFlow()

  private var unshown = emptyList<Title>()
  private var roll: Job? = null

  init {
    rollAgain()
  }

  fun rollAgain() {
    if (roll?.isActive == true && state.value == ResultUiState.Loading) return
    roll?.cancel()
    state.value = ResultUiState.Loading
    roll = viewModelScope.launch {
      if (unshown.isEmpty()) {
        when (val result = repository.randomTitles(filters)) {
          is ApiResult.Failure -> {
            state.value = ResultUiState.Failed(result.error)
            return@launch
          }
          is ApiResult.Success -> unshown = result.value
        }
      }
      val title = unshown.firstOrNull()
      if (title == null) {
        state.value = ResultUiState.NoMatch
        return@launch
      }
      unshown = unshown.drop(1)
      show(title)
    }
  }

  private suspend fun show(title: Title) {
    val recorded = repository.markSeen(title.id)
    if (recorded is ApiResult.Failure) {
      state.value = ResultUiState.Failed(recorded.error)
      return
    }
    state.value = ResultUiState.Showing(title, title.plexUrl, trailerUrl = null)
    coroutineScope {
      if (title.plexUrl == null) {
        launch { lookUp(title, repository::plexUrl) { copy(plexUrl = it) } }
      }
      launch { lookUp(title, repository::trailerUrl) { copy(trailerUrl = it) } }
    }
  }

  private suspend fun lookUp(
      title: Title,
      find: suspend (TitleId) -> ApiResult<String?>,
      apply: ResultUiState.Showing.(url: String) -> ResultUiState.Showing,
  ) {
    val found = (find(title.id) as? ApiResult.Success)?.value ?: return
    state.update { if (it is ResultUiState.Showing && it.title == title) it.apply(found) else it }
  }

  @AssistedFactory
  interface Factory {
    fun create(filters: Filters): ResultViewModel
  }
}
