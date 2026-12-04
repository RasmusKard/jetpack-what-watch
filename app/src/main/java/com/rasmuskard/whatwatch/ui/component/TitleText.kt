package com.rasmuskard.whatwatch.ui.component

import android.icu.text.CompactDecimalFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
private const val MINUTES_PER_HOUR = 60
private const val NO_BREAK_SPACE = '\u00A0'

/**
 * Shows [title] as one left-aligned column at most 600 dp wide: the name, then a line of short
 * facts (rating, year, type, runtime and votes), a line of genres, and the plot. The longer the
 * name, the smaller its display style. A missing runtime, plot or genre list leaves its part out.
 * The name is cut to three lines and the plot to four, each ending in an ellipsis. When [modifier]
 * limits the height, the plot loses lines first. A screen reader hears the facts as one sentence.
 */
@Composable
fun TitleText(title: Title, modifier: Modifier = Modifier) {
  val typography = MaterialTheme.typography
  val colors = MaterialTheme.colorScheme
  Column(modifier.widthIn(max = MaxWidth)) {
    Text(
        title.name,
        style = nameStyle(title.name),
        maxLines = NAME_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(Spacing.xs))
    val spokenFacts = spokenFacts(title)
    Text(
        joined(
            facts(title),
            first = SpanStyle(color = colors.onSurface, fontWeight = FontWeight.SemiBold),
        ),
        modifier = Modifier.semantics { contentDescription = spokenFacts },
        style = typography.bodyMedium,
        color = colors.onSurfaceVariant,
    )
    if (title.genres.isNotEmpty()) {
      Spacer(Modifier.height(Spacing.xxs))
      val resources = LocalResources.current
      val genreNames = title.genres.map { resources.getString(it.label) }
      val spokenGenres = genreNames.joinToString(", ")
      Text(
          joined(genreNames),
          modifier = Modifier.semantics { contentDescription = spokenGenres },
          style = typography.bodyMedium,
          color = colors.onSurfaceVariant,
      )
    }
    title.plot?.let {
      Spacer(Modifier.height(Spacing.lg))
      Text(
          it,
          modifier = Modifier.weight(1f, fill = false),
          style = typography.bodyLarge,
          maxLines = PLOT_MAX_LINES,
          overflow = TextOverflow.Ellipsis,
      )
    }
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
private fun facts(title: Title): List<String> {
  val votes =
      CompactDecimalFormat.getInstance(
              LocalConfiguration.current.locales[0],
              CompactDecimalFormat.CompactStyle.SHORT,
          )
          .format(title.votes)
  return listOfNotNull(
      stringResource(R.string.title_rating, title.rating),
      title.year.toString(),
      stringResource(title.type.label),
      title.runtimeMinutes?.let { runtime(it) },
      pluralStringResource(R.plurals.title_votes_compact, title.votes, votes),
  )
}

@Composable
private fun runtime(minutes: Int): String {
  val hours = minutes / MINUTES_PER_HOUR
  val rest = minutes % MINUTES_PER_HOUR
  return when {
    hours == 0 -> stringResource(R.string.title_runtime_minutes, rest)
    rest == 0 -> stringResource(R.string.title_runtime_hours, hours)
    else -> stringResource(R.string.title_runtime_hours_minutes, hours, rest)
  }
}

@Composable
private fun joined(items: List<String>, first: SpanStyle = SpanStyle()): AnnotatedString {
  val separator = stringResource(R.string.title_fact_separator)
  val separatorStyle = SpanStyle(color = MaterialTheme.colorScheme.border)
  return buildAnnotatedString {
    items.forEachIndexed { index, item ->
      if (index > 0) withStyle(separatorStyle) { append(separator) }
      withStyle(if (index == 0) first else SpanStyle()) {
        append(item.replace(' ', NO_BREAK_SPACE))
      }
    }
  }
}

@Composable
private fun spokenFacts(title: Title): String {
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
