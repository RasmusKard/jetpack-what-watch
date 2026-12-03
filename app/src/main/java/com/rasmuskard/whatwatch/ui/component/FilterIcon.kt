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
