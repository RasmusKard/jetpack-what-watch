package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre

enum class FilterIcon(@DrawableRes val drawable: Int) {
  Rating(R.drawable.ic_filter_rating),
  Year(R.drawable.ic_filter_year),
  Votes(R.drawable.ic_filter_votes),
  Movies(R.drawable.ic_filter_movies),
  Shows(R.drawable.ic_filter_shows),
  AnyGenre(R.drawable.ic_filter_any_genre),
}

/**
 * The icon of [genre]. An exhaustive `when` rather than a map, so a new genre does not compile
 * until it has an icon; its one branch per genre is what the complexity rule counts.
 */
@Suppress("CyclomaticComplexMethod")
@DrawableRes
fun genreIcon(genre: Genre): Int =
    when (genre) {
      Genre.Action -> R.drawable.ic_genre_action
      Genre.Adventure -> R.drawable.ic_genre_adventure
      Genre.Animation -> R.drawable.ic_genre_animation
      Genre.Biography -> R.drawable.ic_genre_biography
      Genre.Comedy -> R.drawable.ic_genre_comedy
      Genre.Crime -> R.drawable.ic_genre_crime
      Genre.Documentary -> R.drawable.ic_genre_documentary
      Genre.Drama -> R.drawable.ic_genre_drama
      Genre.Family -> R.drawable.ic_genre_family
      Genre.Fantasy -> R.drawable.ic_genre_fantasy
      Genre.FilmNoir -> R.drawable.ic_genre_film_noir
      Genre.GameShow -> R.drawable.ic_genre_game_show
      Genre.History -> R.drawable.ic_genre_history
      Genre.Horror -> R.drawable.ic_genre_horror
      Genre.Music -> R.drawable.ic_genre_music
      Genre.Musical -> R.drawable.ic_genre_musical
      Genre.Mystery -> R.drawable.ic_genre_mystery
      Genre.News -> R.drawable.ic_genre_news
      Genre.RealityTv -> R.drawable.ic_genre_reality_tv
      Genre.Romance -> R.drawable.ic_genre_romance
      Genre.SciFi -> R.drawable.ic_genre_sci_fi
      Genre.Short -> R.drawable.ic_genre_short
      Genre.Sport -> R.drawable.ic_genre_sport
      Genre.TalkShow -> R.drawable.ic_genre_talk_show
      Genre.Thriller -> R.drawable.ic_genre_thriller
      Genre.War -> R.drawable.ic_genre_war
      Genre.Western -> R.drawable.ic_genre_western
    }
