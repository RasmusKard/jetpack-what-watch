package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import com.rasmuskard.whatwatch.R

enum class FilterIcon(@DrawableRes val drawable: Int) {
  Rating(R.drawable.ic_filter_rating),
  Year(R.drawable.ic_filter_year),
  Votes(R.drawable.ic_filter_votes),
  Movies(R.drawable.ic_filter_movies),
  Shows(R.drawable.ic_filter_shows),
  AnyGenre(R.drawable.ic_filter_any_genre),
}

private val GenreIcons =
    mapOf(
        "Action" to R.drawable.ic_genre_action,
        "Adventure" to R.drawable.ic_genre_adventure,
        "Animation" to R.drawable.ic_genre_animation,
        "Biography" to R.drawable.ic_genre_biography,
        "Comedy" to R.drawable.ic_genre_comedy,
        "Crime" to R.drawable.ic_genre_crime,
        "Documentary" to R.drawable.ic_genre_documentary,
        "Drama" to R.drawable.ic_genre_drama,
        "Family" to R.drawable.ic_genre_family,
        "Fantasy" to R.drawable.ic_genre_fantasy,
        "Film-Noir" to R.drawable.ic_genre_film_noir,
        "Game-Show" to R.drawable.ic_genre_game_show,
        "History" to R.drawable.ic_genre_history,
        "Horror" to R.drawable.ic_genre_horror,
        "Music" to R.drawable.ic_genre_music,
        "Musical" to R.drawable.ic_genre_musical,
        "Mystery" to R.drawable.ic_genre_mystery,
        "News" to R.drawable.ic_genre_news,
        "Reality-TV" to R.drawable.ic_genre_reality_tv,
        "Romance" to R.drawable.ic_genre_romance,
        "Sci-Fi" to R.drawable.ic_genre_sci_fi,
        "Short" to R.drawable.ic_genre_short,
        "Sport" to R.drawable.ic_genre_sport,
        "Talk-Show" to R.drawable.ic_genre_talk_show,
        "Thriller" to R.drawable.ic_genre_thriller,
        "War" to R.drawable.ic_genre_war,
        "Western" to R.drawable.ic_genre_western,
    )

/** The icon of an API [genre], or [FilterIcon.AnyGenre]'s for a name it does not know. */
@DrawableRes fun genreIcon(genre: String): Int = GenreIcons[genre] ?: FilterIcon.AnyGenre.drawable
