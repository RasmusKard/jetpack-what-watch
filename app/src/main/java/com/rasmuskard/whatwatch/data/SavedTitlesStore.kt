package com.rasmuskard.whatwatch.data

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The titles on the watchlist and those marked Don't suggest again, each newest first. */
data class SavedTitles(
    val watchlist: List<Title> = emptyList(),
    val notSuggested: List<Title> = emptyList(),
)

/** Keeps [SavedTitles] in memory only, for now. */
@Singleton
class SavedTitlesStore @Inject constructor() {
  private val state = MutableStateFlow(SavedTitles())
  val titles: StateFlow<SavedTitles> = state.asStateFlow()

  /** Puts [title] first on the watchlist, or takes it off when it is on. */
  fun toggleWatchlist(title: Title) = state.update {
    it.copy(watchlist = it.watchlist.toggled(title))
  }

  /** Marks [title] Don't suggest again, newest first, or takes the mark off when it has it. */
  fun toggleNotSuggested(title: Title) = state.update {
    it.copy(notSuggested = it.notSuggested.toggled(title))
  }
}

private fun List<Title>.toggled(title: Title) =
    if (any { it.id == title.id }) filterNot { it.id == title.id } else listOf(title) + this
