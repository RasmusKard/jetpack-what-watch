package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

/** Shows are TV series and TV mini-series. Every other title type is a movie. */
enum class TitleKinds {
  Movies,
  Shows,
  Both,
}

/** Inclusive bounds. A null bound is unbounded. [min] is at most [max] when both are set. */
@Serializable
data class Bounds(val min: Int?, val max: Int?) {
  init {
    require(min == null || max == null || min <= max) { "min $min must not exceed max $max" }
  }
}

/**
 * [genres] holds only the genres that are [GenreChoice.Included] or [GenreChoice.Excluded]; a genre
 * missing from it is off. Set one with [withGenre].
 */
@Serializable
data class Filters(
    val kinds: TitleKinds,
    val ratingTenths: Bounds,
    val years: Bounds,
    val minVotes: Int,
    @Serializable(with = GenreChoicesSerializer::class) val genres: Map<Genre, GenreChoice>,
) {
  init {
    require(GenreChoice.Off !in genres.values) { "An off genre is left out, not stored: $genres" }
  }

  /** These filters with [genre] set to [choice], leaving it out when [choice] is off. */
  fun withGenre(genre: Genre, choice: GenreChoice): Filters =
      copy(genres = if (choice == GenreChoice.Off) genres - genre else genres + (genre to choice))

  companion object {
    val Default =
        Filters(
            kinds = TitleKinds.Movies,
            ratingTenths = Bounds(min = 70, max = null),
            years = Bounds(min = 1965, max = null),
            minVotes = 10_000,
            genres = emptyMap(),
        )
  }
}
