package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val MaxWidth = 600.dp
private const val SHORT_NAME_MAX_LENGTH = 14
private const val USUAL_NAME_MAX_LENGTH = 40
private const val NAME_MAX_LINES = 3
private const val PLOT_MAX_LINES = 4

/**
 * Shows [title] as one left-aligned column at most 600 dp wide: the name, then the year, type,
 * runtime, rating and votes, the genres, the plot and the IMDb id. The longer the name, the smaller
 * its display style. A missing runtime, plot or genre list leaves its part out. The name is cut to
 * three lines and the plot to four, each ending in an ellipsis.
 */
@Composable
fun TitleText(title: Title, modifier: Modifier = Modifier) {
  val typography = MaterialTheme.typography
  val secondary = MaterialTheme.colorScheme.onSurfaceVariant
  Column(modifier.widthIn(max = MaxWidth)) {
    Text(
        title.name,
        style = nameStyle(title.name),
        maxLines = NAME_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(Spacing.xs))
    Text(facts(title), style = typography.bodySmall, color = secondary)
    if (title.genres.isNotEmpty()) {
      Spacer(Modifier.height(Spacing.xxs))
      Text(title.genres.joinToString(", "), style = typography.bodySmall, color = secondary)
    }
    title.plot?.let {
      Spacer(Modifier.height(Spacing.lg))
      Text(
          it,
          style = typography.bodyLarge,
          maxLines = PLOT_MAX_LINES,
          overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(Modifier.height(Spacing.sm))
    Text(
        stringResource(R.string.title_imdb_id, title.id.value),
        style = typography.bodySmall,
        color = secondary,
    )
  }
}

@Composable
@ReadOnlyComposable
private fun nameStyle(name: String): TextStyle =
    with(MaterialTheme.typography) {
      when {
        name.length <= SHORT_NAME_MAX_LENGTH -> displayLarge
        name.length <= USUAL_NAME_MAX_LENGTH -> displayMedium
        else -> displaySmall
      }
    }

@Composable
private fun facts(title: Title): String {
  val type = stringResource(title.type.label)
  val votes = pluralStringResource(R.plurals.votes, title.votes, title.votes)
  return title.runtimeMinutes?.let {
    stringResource(R.string.title_facts, title.year, type, it, title.rating, votes)
  } ?: stringResource(R.string.title_facts_no_runtime, title.year, type, title.rating, votes)
}

internal val TitleType.label: Int
  @StringRes
  get() =
      when (this) {
        TitleType.Movie -> R.string.title_type_movie
        TitleType.TvSeries -> R.string.title_type_tv_series
        TitleType.TvMovie -> R.string.title_type_tv_movie
        TitleType.TvMiniSeries -> R.string.title_type_tv_mini_series
        TitleType.TvSpecial -> R.string.title_type_tv_special
      }
