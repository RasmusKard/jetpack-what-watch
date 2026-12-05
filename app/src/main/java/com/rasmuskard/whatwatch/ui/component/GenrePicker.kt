package com.rasmuskard.whatwatch.ui.component

import android.icu.text.ListFormatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val GenreGap = Spacing.sm

/**
 * The genre filter: one focus stop that names the included genres on one line and the excluded
 * genres, struck through, on the line below, each with its icon. A line names as many genres as fit
 * and counts the rest, such as "+3". A centre press opens a dialog with a [GenreChip] for each of
 * [genres], in that order; "Done" or back closes it, and "Clear" calls [onClear] to turn every
 * genre off. A genre missing from [choices] is off. A screen reader hears the whole selection in
 * words.
 */
@Composable
fun GenrePicker(
    genres: List<Genre>,
    choices: Map<Genre, GenreChoice>,
    onChoiceChange: (genre: Genre, choice: GenreChoice) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val dialog = rememberDialogLauncher()
  GenreSummary(
      included = genres.filter { choices[it] == GenreChoice.Included },
      excluded = genres.filter { choices[it] == GenreChoice.Excluded },
      onClick = dialog::open,
      modifier = modifier.focusRequester(dialog.returnFocus),
  )
  if (dialog.isOpen) {
    GenreDialog(genres, choices, onChoiceChange, onClear, onClose = dialog::close)
  }
}

@Composable
private fun GenreSummary(
    included: List<Genre>,
    excluded: List<Genre>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val resources = LocalResources.current
  val description =
      stringResource(
          R.string.genre_picker_description,
          spokenSelection(
              included.map { resources.getString(it.label) },
              excluded.map { resources.getString(it.label) },
          ),
      )
  val anyGenre = included.isEmpty() && excluded.isEmpty()
  FilterValue(
      onClick,
      inEffect = !anyGenre,
      modifier.semantics { contentDescription = description },
  ) {
    if (anyGenre) {
      ValueIcon(FilterIcon.AnyGenre.drawable)
      Spacer(Modifier.width(Spacing.xs))
      ValueText(valueText(stringResource(R.string.genre_picker_any)))
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        GenreLine(included, textDecoration = null)
        GenreLine(excluded, TextDecoration.LineThrough)
      }
    }
  }
}

@Composable
private fun GenreLine(genres: List<Genre>, textDecoration: TextDecoration?) {
  if (genres.isEmpty()) return
  val style = MaterialTheme.typography.labelLarge
  val measurer = rememberTextMeasurer()
  val more = stringResource(R.string.genre_picker_more)
  val density = LocalDensity.current
  val resources = LocalResources.current
  BoxWithConstraints {
    val shown =
        with(density) {
          val iconWidth = (FilterIconSize + Spacing.xxs).roundToPx()
          shownCount(
              widths =
                  genres.map {
                    iconWidth + measurer.measure(resources.getString(it.label), style).size.width
                  },
              gap = GenreGap.roundToPx(),
              maxWidth = constraints.maxWidth,
              moreWidth = { hidden -> measurer.measure(more.format(hidden), style).size.width },
          )
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(GenreGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      genres.take(shown).forEach { genre ->
        GenreName(genre, style, textDecoration)
      }
      if (shown < genres.size) {
        Text(more.format(genres.size - shown), style = style, maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
private fun GenreName(genre: Genre, style: TextStyle, textDecoration: TextDecoration?) {
  Row(
      horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    ValueIcon(genre.icon)
    Text(
        stringResource(genre.label),
        style = style,
        textDecoration = textDecoration,
        maxLines = 1,
        softWrap = false,
    )
  }
}

/**
 * The most leading items, [widths] wide and [gap] apart, that fit in [maxWidth] together with the
 * count of the rest, [moreWidth] wide, when any are left out.
 */
private fun shownCount(
    widths: List<Int>,
    gap: Int,
    maxWidth: Int,
    moreWidth: (hidden: Int) -> Int,
): Int =
    (widths.size downTo 1).firstOrNull { shown ->
      val hidden = widths.size - shown
      val parts = widths.take(shown) + if (hidden > 0) listOf(moreWidth(hidden)) else emptyList()
      parts.sum() + gap * (parts.size - 1) <= maxWidth
    } ?: 0

@Composable
private fun spokenSelection(included: List<String>, excluded: List<String>): String {
  val formatter = ListFormatter.getInstance()
  val includedText = stringResource(R.string.genre_picker_included, formatter.format(included))
  val excludedText = stringResource(R.string.genre_picker_excluded, formatter.format(excluded))
  return when {
    included.isEmpty() && excluded.isEmpty() -> stringResource(R.string.genre_picker_any)
    excluded.isEmpty() -> includedText
    included.isEmpty() -> excludedText
    else -> stringResource(R.string.genre_picker_both, includedText, excludedText)
  }
}

@Composable
private fun GenreDialog(
    genres: List<Genre>,
    choices: Map<Genre, GenreChoice>,
    onChoiceChange: (genre: Genre, choice: GenreChoice) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
) {
  AppDialog(
      onClose = onClose,
      title = stringResource(R.string.genre_picker_heading),
      options = DialogOptions(contentSpacing = Spacing.lg),
  ) { firstChip ->
    ChipGroup(Modifier.weight(1f, fill = false)) {
      genres.forEachIndexed { index, genre ->
        GenreChip(
            genre,
            choices[genre] ?: GenreChoice.Off,
            onChoiceChange = { onChoiceChange(genre, it) },
            modifier = if (index == 0) Modifier.focusRequester(firstChip) else Modifier,
        )
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
      AppButton(
          stringResource(R.string.genre_picker_clear),
          onClick = onClear,
          kind = ButtonKind.Destructive,
      )
      AppButton(stringResource(R.string.genre_picker_done), onClick = onClose)
    }
  }
}
