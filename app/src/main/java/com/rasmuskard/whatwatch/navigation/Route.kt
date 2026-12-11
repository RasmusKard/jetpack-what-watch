package com.rasmuskard.whatwatch.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
  @Serializable data object Filters : Route

  @Serializable data class Result(val filters: com.rasmuskard.whatwatch.data.Filters) : Route

  @Serializable data object Settings : Route

  /** A saved [title] on its own, with the marks it had in the list it was opened from. */
  @Serializable
  data class SavedTitle(
      val title: com.rasmuskard.whatwatch.data.Title,
      val watchlisted: Boolean,
      val notSuggested: Boolean,
  ) : Route

  @Serializable data class Trailer(val trailer: com.rasmuskard.whatwatch.ui.trailer.Trailer) : Route
}
