package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import com.rasmuskard.whatwatch.R

enum class FilterIcon(@DrawableRes val drawable: Int) {
  Rating(R.drawable.ic_filter_rating),
  Year(R.drawable.ic_filter_year),
  Votes(R.drawable.ic_filter_votes),
  Movies(R.drawable.ic_filter_movies),
  Shows(R.drawable.ic_filter_shows),
  AnyGenre(R.drawable.ic_filter_any_genre),
}

/** The size filter and genre icons show at in the filter rows. */
val FilterIconSize = 20.dp

/** A filter or genre icon at [FilterIconSize], drawn in the text colour around it. */
@Composable
internal fun ValueIcon(@DrawableRes drawable: Int, modifier: Modifier = Modifier) {
  Icon(painterResource(drawable), contentDescription = null, modifier.size(FilterIconSize))
}
