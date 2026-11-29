package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

/** Shows are TV series and TV mini-series. Every other title type is a movie. */
enum class TitleKinds {
  Movies,
  Shows,
  Both,
}

/** Inclusive bounds. A null bound is unbounded. */
@Serializable data class Bounds(val min: Int?, val max: Int?)

/** A genre missing from [genres] is off. */
@Serializable
data class Filters(
    val kinds: TitleKinds,
    val ratingTenths: Bounds,
    val years: Bounds,
    val minVotes: Int,
    val genres: Map<String, GenreChoice>,
) {
  companion object {
    val Default =
        Filters(
            kinds = TitleKinds.Both,
            ratingTenths = Bounds(min = 50, max = null),
            years = Bounds(min = 1965, max = null),
            minVotes = 5_000,
            genres = emptyMap(),
        )
  }
}

internal fun Filters.withoutOffGenres(): Filters =
    copy(genres = genres.filterValues { it != GenreChoice.Off })

/** The API's genres. */
val AllGenres =
    listOf(
        "Action",
        "Adventure",
        "Animation",
        "Biography",
        "Comedy",
        "Crime",
        "Documentary",
        "Drama",
        "Family",
        "Fantasy",
        "Film-Noir",
        "Game-Show",
        "History",
        "Horror",
        "Music",
        "Musical",
        "Mystery",
        "News",
        "Reality-TV",
        "Romance",
        "Sci-Fi",
        "Short",
        "Sport",
        "Talk-Show",
        "Thriller",
        "War",
        "Western",
    )
