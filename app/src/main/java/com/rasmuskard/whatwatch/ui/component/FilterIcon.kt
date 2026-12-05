package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.theme.FilterColors

/**
 * Each filter's icon, and its [hue]: the colour of the icon, and of the value while the filter
 * narrows the roll, on its reel and in the dialog that edits it.
 */
enum class FilterIcon(@DrawableRes val drawable: Int, val hue: Color) {
  Rating(R.drawable.ic_filter_rating, FilterColors.Rating),
  Year(R.drawable.ic_filter_year, FilterColors.Year),
  Votes(R.drawable.ic_filter_votes, FilterColors.Votes),
  Movies(R.drawable.ic_filter_movies, FilterColors.Type),
  Shows(R.drawable.ic_filter_shows, FilterColors.Type),
  Genres(R.drawable.ic_filter_genres, FilterColors.Genres),
}

val FilterIconSize = 20.dp

/** A filter or genre icon at [FilterIconSize], drawn in the text colour around it. */
@Composable
internal fun ValueIcon(@DrawableRes drawable: Int, modifier: Modifier = Modifier) {
  Icon(painterResource(drawable), contentDescription = null, modifier.size(FilterIconSize))
}
