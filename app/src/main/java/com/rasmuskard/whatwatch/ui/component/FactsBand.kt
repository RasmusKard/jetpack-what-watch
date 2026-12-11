package com.rasmuskard.whatwatch.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val FactValueHeight = 36.dp
private val FactPlaceholderSize = DpSize(64.dp, 16.dp)
private val RuleWidth = 1.dp

/** [TitleText]'s facts band with blank bars for values, for while no title is known yet. */
@Composable
fun TitleFactsPlaceholder(modifier: Modifier = Modifier) {
  val bar = MaterialTheme.colorScheme.background
  FactsBand(
      FactKind.entries.map { kind ->
        Fact(kind) { Box(Modifier.size(FactPlaceholderSize).background(bar, CircleShape)) }
      },
      modifier,
  )
}

internal enum class FactKind(@StringRes val caption: Int, @DrawableRes val icon: Int) {
  Rating(R.string.title_fact_rating, FilterIcon.Rating.drawable),
  Year(R.string.title_fact_year, FilterIcon.Year.drawable),
  Runtime(R.string.title_fact_runtime, R.drawable.ic_fact_runtime),
  Votes(R.string.title_fact_votes, FilterIcon.Votes.drawable),
}

private val FactKind.hue: Color
  @Composable
  @ReadOnlyComposable
  get() =
      when (this) {
        FactKind.Rating -> FilterIcon.Rating.hue
        FactKind.Year -> FilterIcon.Year.hue
        FactKind.Runtime -> MaterialTheme.colorScheme.onSurfaceVariant
        FactKind.Votes -> FilterIcon.Votes.hue
      }

internal class Fact(val kind: FactKind, val value: @Composable () -> Unit)

@Composable
internal fun FactsBand(
    facts: List<Fact>,
    modifier: Modifier = Modifier,
    factsModifier: Modifier = Modifier,
    genres: List<Genre> = emptyList(),
) {
  val colors = MaterialTheme.colorScheme
  Column(
      modifier
          .fillMaxWidth()
          .background(colors.surface, MaterialTheme.shapes.medium)
          .padding(vertical = Spacing.sm),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    FactCells(facts, factsModifier)
    if (genres.isNotEmpty()) {
      Box(
          Modifier.padding(horizontal = Spacing.md)
              .fillMaxWidth()
              .height(RuleWidth)
              .background(colors.borderVariant),
      )
      Genres(genres, Modifier.padding(horizontal = Spacing.md))
    }
  }
}

/**
 * Lays [facts] out in one row between rules, in cells of equal width. A cell whose fact needs more
 * than that gets what it needs, and the others share the rest.
 */
@Composable
private fun FactCells(facts: List<Fact>, modifier: Modifier = Modifier) {
  val rule = MaterialTheme.colorScheme.borderVariant
  Layout(
      content = {
        facts.forEachIndexed { index, fact ->
          if (index > 0) Box(Modifier.background(rule))
          FactCell(fact)
        }
      },
      modifier = modifier,
  ) { measurables, constraints ->
    val cells = measurables.filterIndexed { index, _ -> index % 2 == 0 }
    val rules = measurables.filterIndexed { index, _ -> index % 2 == 1 }
    val ruleWidth = RuleWidth.roundToPx()
    val widths =
        shared(
            cells.map { it.maxIntrinsicWidth(constraints.maxHeight) },
            constraints.maxWidth - ruleWidth * rules.size,
        )
    val placedCells =
        cells.zip(widths) { cell, width -> cell.measure(Constraints.fixedWidth(width)) }
    val height = placedCells.maxOf { it.height }
    val placedRules = rules.map { it.measure(Constraints.fixed(ruleWidth, height)) }
    layout(constraints.maxWidth, height) {
      var x = 0
      placedCells.forEachIndexed { index, cell ->
        if (index > 0) {
          placedRules[index - 1].placeRelative(x, 0)
          x += ruleWidth
        }
        cell.placeRelative(x, 0)
        x += cell.width
      }
    }
  }
}

/**
 * The widest common width that cells needing [need] can share in [room], each cell taking more when
 * it needs more. When [room] can't hold every cell's need, they split it evenly.
 */
private fun shared(need: List<Int>, room: Int): List<Int> {
  if (need.sum() > room) return List(need.size) { room / need.size }
  var low = 0
  var high = room
  while (low < high) {
    val width = (low + high + 1) / 2
    if (need.sumOf { maxOf(it, width) } <= room) low = width else high = width - 1
  }
  return need.map { maxOf(it, low) }
}

@Composable
private fun FactCell(fact: Fact, modifier: Modifier = Modifier) {
  Column(modifier.padding(horizontal = Spacing.md)) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      CompositionLocalProvider(LocalContentColor provides fact.kind.hue) {
        ValueIcon(fact.kind.icon)
      }
      Text(
          stringResource(fact.kind.caption),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
      )
    }
    Box(Modifier.heightIn(min = FactValueHeight), contentAlignment = Alignment.CenterStart) {
      fact.value()
    }
  }
}

@Composable
private fun Genres(genres: List<Genre>, modifier: Modifier = Modifier) {
  val resources = LocalResources.current
  val spokenGenres = genres.joinToString(", ") { resources.getString(it.label) }
  FlowRow(
      modifier.semantics(mergeDescendants = true) { contentDescription = spokenGenres },
      horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
      itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    genres.forEach { genre ->
      Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        CompositionLocalProvider(LocalContentColor provides FilterIcon.Genres.hue) {
          ValueIcon(genre.icon)
        }
        Text(stringResource(genre.label), style = MaterialTheme.typography.titleSmall)
      }
    }
  }
}
