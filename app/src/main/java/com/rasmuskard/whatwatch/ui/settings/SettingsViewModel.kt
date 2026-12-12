package com.rasmuskard.whatwatch.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasmuskard.whatwatch.data.ApiResult
import com.rasmuskard.whatwatch.data.MarksRepository
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleRepository
import com.rasmuskard.whatwatch.ui.WhileUiSubscribed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val marksRepository: MarksRepository,
    private val titles: TitleRepository,
) : ViewModel() {
  private val details = MutableStateFlow<ApiResult<Map<TitleId, Title>>?>(null)

  val lists: StateFlow<SavedLists> =
      combine(marksRepository.marks, details) { marks, details ->
            when (details) {
              null -> SavedLists.Loading
              is ApiResult.Failure -> SavedLists.Failed(details.error)
              is ApiResult.Success ->
                  SavedLists.Loaded(
                      watchlist = marks.watchlist.mapNotNull(details.value::get),
                      notSuggested = marks.notSuggested.mapNotNull(details.value::get),
                  )
            }
          }
          .stateIn(viewModelScope, WhileUiSubscribed, SavedLists.Loading)

  init {
    viewModelScope.launch { details.value = loadDetails() }
  }

  private suspend fun loadDetails(): ApiResult<Map<TitleId, Title>> {
    val refreshed = marksRepository.refreshNotSuggested()
    if (refreshed is ApiResult.Failure) return refreshed
    val marks = marksRepository.marks.value
    return when (val found = titles.titlesById((marks.watchlist + marks.notSuggested).distinct())) {
      is ApiResult.Failure -> found
      is ApiResult.Success -> ApiResult.Success(found.value.associateBy { it.id })
    }
  }
}
