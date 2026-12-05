package com.rasmuskard.whatwatch.ui.component

import android.icu.text.CompactDecimalFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.theme.AppTextStyles
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val LONG_NAME_MIN_LENGTH = 31
private const val NAME_MAX_LINES = 3
private const val MINUTES_PER_HOUR = 60
private val FactGap = 40.dp
private val FactValueHeight = 36.dp
private val FactPlaceholderSize = DpSize(64.dp, 16.dp)

/**
 * Shows [title] as one left-aligned column: its type (Movie or TV show), the name, its facts
 * (rating, year, runtime and votes) as captioned columns, its genres with their icons, and the
 * plot. Names over 30 characters take a smaller style, and are cut to three lines. A missing
 * runtime, plot or genre list leaves its part out. When [modifier] limits the height, the plot
 * keeps only the lines that fit, ending in an ellipsis. A screen reader hears the facts as one
 * sentence, then the genres as a list.
 */
@Composable
fun TitleText(title: Title, modifier: Modifier = Modifier) {
  val typography = MaterialTheme.typography
  Column(modifier) {
    QuietLine {
      ValueIcon(title.type.icon)
      Text(stringResource(title.type.label))
    }
    Text(
        title.name,
        style = titleNameStyle(title.name),
        maxLines = NAME_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(Spacing.md))
    val spokenFacts = spokenFacts(title)
    Facts(
        facts(title),
        Modifier.semantics(mergeDescendants = true) { contentDescription = spokenFacts },
    )
    if (title.genres.isNotEmpty()) {
      Spacer(Modifier.height(Spacing.sm))
      val resources = LocalResources.current
      val spokenGenres = title.genres.joinToString(", ") { resources.getString(it.label) }
      QuietLine(
          Modifier.semantics(mergeDescendants = true) { contentDescription = spokenGenres },
          gap = Spacing.md,
      ) {
        title.genres.forEach { genre ->
          Row(
              horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
              verticalAlignment = Alignment.CenterVertically,
          ) {
            ValueIcon(genre.icon)
            Text(stringResource(genre.label))
          }
        }
      }
    }
    title.plot?.let {
      Spacer(Modifier.height(Spacing.sm))
      Text(
          it,
          modifier = Modifier.weight(1f, fill = false),
          style = typography.bodyLarge,
          overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** The style of a title's [name] shown on its own: a smaller one for names over 30 characters. */
@Composable
@ReadOnlyComposable
internal fun titleNameStyle(name: String): TextStyle =
    if (name.length >= LONG_NAME_MIN_LENGTH) MaterialTheme.typography.displaySmall
    else MaterialTheme.typography.displayMedium

/** The captions of [TitleText]'s facts over blank bars, for while no title is known yet. */
@Composable
fun TitleFactsPlaceholder(modifier: Modifier = Modifier) {
  val window = MaterialTheme.colorScheme.surfaceVariant
  Facts(
      FactCaptions.map { caption ->
        Fact(caption) { Box(Modifier.size(FactPlaceholderSize).background(window, CircleShape)) }
      },
      modifier,
  )
}

private val FactCaptions =
    listOf(
        R.string.title_fact_rating,
        R.string.title_fact_year,
        R.string.title_fact_runtime,
        R.string.title_fact_votes,
    )

private class Fact(@StringRes val caption: Int, val value: @Composable () -> Unit)

@Composable
private fun Facts(facts: List<Fact>, modifier: Modifier = Modifier) {
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(FactGap)) {
    facts.forEach { fact ->
      Column {
        Text(
            stringResource(fact.caption),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier.heightIn(min = FactValueHeight),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          fact.value()
        }
      }
    }
  }
}

@Composable
private fun facts(title: Title): List<Fact> {
  val votes =
      CompactDecimalFormat.getInstance(
              LocalConfiguration.current.locales[0],
              CompactDecimalFormat.CompactStyle.SHORT,
          )
          .format(title.votes)
  val runtime = title.runtimeMinutes?.let { runtime(it) }
  return listOfNotNull(
      Fact(R.string.title_fact_rating) {
        ValueIcon(FilterIcon.Rating.drawable)
        FactValue(stringResource(R.string.title_rating, title.rating))
      },
      Fact(R.string.title_fact_year) { FactValue(title.year.toString()) },
      runtime?.let { Fact(R.string.title_fact_runtime) { FactValue(it) } },
      Fact(R.string.title_fact_votes) { FactValue(votes) },
  )
}

@Composable
private fun FactValue(text: String) {
  Text(text, style = AppTextStyles.factValue)
}

@Composable
private fun QuietLine(
    modifier: Modifier = Modifier,
    gap: Dp = Spacing.xxs,
    content: @Composable () -> Unit,
) {
  CompositionLocalProvider(
      LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
      LocalTextStyle provides MaterialTheme.typography.titleSmall,
  ) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
      content()
    }
  }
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
private fun spokenFacts(title: Title): String {
  val type = stringResource(title.type.label)
  val votes = pluralStringResource(R.plurals.votes, title.votes, title.votes)
  return title.runtimeMinutes?.let {
    stringResource(R.string.title_facts, title.year, type, it, title.rating, votes)
  } ?: stringResource(R.string.title_facts_no_runtime, title.year, type, title.rating, votes)
}

private val TitleType.isShow: Boolean
  get() =
      when (this) {
        TitleType.TvSeries,
        TitleType.TvMiniSeries -> true
        TitleType.Movie,
        TitleType.TvMovie,
        TitleType.TvSpecial -> false
      }

private val TitleType.label: Int
  @StringRes get() = if (isShow) R.string.title_type_tv_show else R.string.title_type_movie

private val TitleType.icon: Int
  @DrawableRes get() = if (isShow) FilterIcon.Shows.drawable else FilterIcon.Movies.drawable
