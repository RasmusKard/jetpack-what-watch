package com.rasmuskard.whatwatch.ui.component

import android.content.res.Resources
import android.icu.text.CompactDecimalFormat
import android.icu.text.NumberFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds

private const val GENRE_NAMES_SHOWN = 2

private val IconPlaceholder = Placeholder(1.em, 1.em, PlaceholderVerticalAlign.TextCenter)

private val IconContent: Map<String, InlineTextContent> =
    FilterIcon.entries.associate { icon ->
      icon.name to
          InlineTextContent(IconPlaceholder) {
            Icon(painterResource(icon.drawable), contentDescription = null, Modifier.fillMaxSize())
          }
    }

/**
 * Names [filters] on one line by what they change from [Filters.Default], in this order: included
 * genres, type, rating, year, votes, excluded genres. Rating, year and votes show their
 * [FilterIcon] in place of their name, and a screen reader hears the name. Excluded genres are
 * struck through, and a screen reader hears them as excluded. As wide as the name, it drops whole
 * parts from the end until the rest fits the width it is given. Takes its colour and text style
 * from `LocalContentColor` and `LocalTextStyle`, like `Text`.
 */
@Composable
fun PresetName(filters: Filters, modifier: Modifier = Modifier) {
  val resources = LocalResources.current
  val parts = remember(filters, resources) { presetNameParts(filters, resources) }
  val separator = stringResource(R.string.preset_name_separator)
  val style = LocalTextStyle.current
  val measurer = rememberTextMeasurer()
  BoxWithConstraints(modifier) {
    val maxWidth = constraints.maxWidth
    val shown =
        remember(parts, separator, style, measurer, maxWidth) {
          fittingParts(parts, separator, maxWidth, measurer, style)
        }
    val spoken = remember(shown, separator, resources) { resources.spokenName(shown, separator) }
    Text(
        nameText(shown, separator).text,
        Modifier.semantics { contentDescription = spoken },
        inlineContent = IconContent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
  }
}

internal sealed interface NamePart {
  data class Words(val text: String, val struck: Boolean = false) : NamePart

  /**
   * A filter's [value] after its [icon], which stands in for its [name]. A screen reader hears
   * [spoken].
   */
  data class Measure(
      val icon: FilterIcon,
      val name: String,
      val value: String,
      val spoken: String,
  ) : NamePart
}

/** The parts of [filters]' name, most important first, or "Default filters" when none differ. */
internal fun presetNameParts(filters: Filters, resources: Resources): List<NamePart> {
  val default = Filters.Default
  val compactVotes =
      CompactDecimalFormat.getInstance(
          resources.configuration.locales[0],
          CompactDecimalFormat.CompactStyle.SHORT,
      )
  val wholeVotes = NumberFormat.getIntegerInstance(resources.configuration.locales[0])
  val votes = filters.minVotes.takeIf { it > 0 }
  val parts =
      listOfNotNull(
          resources.genreList(filters, GenreChoice.Included)?.let { NamePart.Words(it) },
          kindsName(filters.kinds)?.let { NamePart.Words(resources.getString(it)) },
          resources
              .measure(
                  FilterIcon.Rating,
                  R.string.filters_rating,
                  resources.boundsText(filters.ratingTenths, ::ratingText),
                  R.string.preset_name_any_rating,
              )
              .takeIf { filters.ratingTenths != default.ratingTenths },
          resources
              .measure(
                  FilterIcon.Year,
                  R.string.filters_year,
                  resources.boundsText(filters.years, Int::toString, R.string.range_or_earlier),
                  R.string.preset_name_any_year,
              )
              .takeIf { filters.years != default.years },
          resources
              .measure(
                  FilterIcon.Votes,
                  R.string.filters_votes,
                  votes?.let {
                    resources.getString(R.string.preset_name_votes, compactVotes.format(it))
                  },
                  R.string.preset_name_any_votes,
                  spokenValue =
                      votes?.let {
                        resources.getString(R.string.preset_name_votes, wholeVotes.format(it))
                      },
              )
              .takeIf { filters.minVotes != default.minVotes },
          resources.genreList(filters, GenreChoice.Excluded)?.let {
            NamePart.Words(it, struck = true)
          },
      )
  return parts.ifEmpty { listOf(NamePart.Words(resources.getString(R.string.preset_name_default))) }
}

private fun fittingParts(
    parts: List<NamePart>,
    separator: String,
    maxWidth: Int,
    measurer: TextMeasurer,
    style: TextStyle,
): List<NamePart> =
    (parts.size downTo 2)
        .asSequence()
        .map { parts.take(it) }
        .firstOrNull { nameText(it, separator).width(measurer, style) <= maxWidth } ?: parts.take(1)

private fun Resources.spokenName(parts: List<NamePart>, separator: String): String =
    parts.joinToString(separator) { part ->
      when (part) {
        is NamePart.Words ->
            if (part.struck) getString(R.string.genre_picker_excluded, part.text) else part.text
        is NamePart.Measure -> part.spoken
      }
    }

private data class NameText(
    val text: AnnotatedString,
    val placeholders: List<AnnotatedString.Range<Placeholder>>,
)

private fun NameText.width(measurer: TextMeasurer, style: TextStyle): Int =
    measurer
        .measure(text, style, softWrap = false, maxLines = 1, placeholders = placeholders)
        .size
        .width

private fun nameText(parts: List<NamePart>, separator: String): NameText {
  val placeholders = mutableListOf<AnnotatedString.Range<Placeholder>>()
  val text = buildAnnotatedString {
    parts.forEachIndexed { index, part ->
      if (index > 0) append(separator)
      when (part) {
        is NamePart.Words ->
            if (part.struck) {
              withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                append(part.text)
              }
            } else {
              append(part.text)
            }
        is NamePart.Measure -> {
          val start = length
          appendInlineContent(part.icon.name, part.name)
          placeholders += AnnotatedString.Range(IconPlaceholder, start, length)
          append(" ")
          append(part.value)
        }
      }
    }
  }
  return NameText(text, placeholders)
}

private fun Resources.genreList(filters: Filters, choice: GenreChoice): String? {
  val names = Genre.entries.filter { filters.genres[it] == choice }.map { getString(it.label) }
  if (names.isEmpty()) return null
  val shown = names.take(GENRE_NAMES_SHOWN).joinToString(getString(R.string.preset_name_separator))
  return if (names.size > GENRE_NAMES_SHOWN) {
    getString(R.string.preset_name_more, shown, names.size - GENRE_NAMES_SHOWN)
  } else {
    shown
  }
}

@StringRes
private fun kindsName(kinds: TitleKinds): Int? =
    when (kinds) {
      TitleKinds.Movies -> R.string.filters_movies
      TitleKinds.Shows -> R.string.filters_tv_shows
      TitleKinds.Both -> null
    }

/**
 * [value] heard after its filter's [name] (as [spokenValue] when that differs from what is shown),
 * or the [any] text alone when [value] is null.
 */
private fun Resources.measure(
    icon: FilterIcon,
    @StringRes name: Int,
    value: String?,
    @StringRes any: Int,
    spokenValue: String? = value,
): NamePart.Measure {
  val filterName = getString(name)
  if (value == null) return getString(any).let { NamePart.Measure(icon, filterName, it, it) }
  return NamePart.Measure(icon, filterName, value, "$filterName $spokenValue")
}

/** [bounds] as text, or null when they are unbounded. */
private fun Resources.boundsText(
    bounds: Bounds,
    value: (Int) -> String,
    @StringRes atMost: Int = R.string.preset_name_at_most,
): String? =
    when {
      bounds.min != null && bounds.max != null ->
          if (bounds.min == bounds.max) {
            value(bounds.min)
          } else {
            getString(R.string.preset_name_between, value(bounds.min), value(bounds.max))
          }
      bounds.min != null -> getString(R.string.preset_name_at_least, value(bounds.min))
      bounds.max != null -> getString(atMost, value(bounds.max))
      else -> null
    }
