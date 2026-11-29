package com.rasmuskard.whatwatch.ui.component

import android.icu.text.ListFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val NAMES_PER_SIDE = 3

/**
 * The genre filter: one focus stop that shows the included genres in one tag and the excluded
 * genres in another, three names each at most, with the excluded tag on a second line when both
 * don't fit the width and a tag's text wrapping inside the tag when it alone doesn't. A centre
 * press opens a dialog with a [GenreChip] for each of [genres], in that order; "Done" or back
 * closes it, and "Clear" calls [onClear] to turn every genre off. A genre missing from [choices] is
 * off. A screen reader hears the whole selection in words.
 */
@Composable
fun GenrePicker(
    genres: List<Genre>,
    choices: Map<Genre, GenreChoice>,
    onChoiceChange: (genre: Genre, choice: GenreChoice) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
  var open by remember { mutableStateOf(false) }
  val summaryFocus = remember { FocusRequester() }
  GenreSummary(
      included = genres.filter { choices[it] == GenreChoice.Included }.map { it.apiName },
      excluded = genres.filter { choices[it] == GenreChoice.Excluded }.map { it.apiName },
      onClick = { open = true },
      modifier = modifier.focusRequester(summaryFocus),
  )
  if (open) {
    GenreDialog(
        genres,
        choices,
        onChoiceChange,
        onClear,
        onClose = {
          open = false
          summaryFocus.requestFocus()
        },
    )
  }
}

@Composable
private fun GenreSummary(
    included: List<String>,
    excluded: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val description =
      stringResource(R.string.genre_picker_description, spokenSelection(included, excluded))
  FilterValue(onClick, modifier.semantics { contentDescription = description }) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
      if (included.isEmpty() && excluded.isEmpty()) {
        Text(
            stringResource(R.string.genre_picker_any),
            style = MaterialTheme.typography.labelMedium,
        )
      }
      SummaryTag(ChipLook.Checked, included)
      SummaryTag(ChipLook.Crossed, excluded)
    }
  }
}

@Composable
private fun SummaryTag(look: ChipLook, names: List<String>) {
  if (names.isEmpty()) return
  val shown =
      names.take(NAMES_PER_SIDE).joinToString(stringResource(R.string.genre_picker_separator))
  val text =
      if (names.size > NAMES_PER_SIDE) {
        stringResource(R.string.genre_picker_more, shown, names.size - NAMES_PER_SIDE)
      } else {
        shown
      }
  val lookColors = look.colors()
  val shape = MaterialTheme.shapes.extraSmall
  CompositionLocalProvider(LocalContentColor provides lookColors.content) {
    Row(
        Modifier.background(lookColors.container, shape)
            .border(1.dp, lookColors.border, shape)
            .padding(horizontal = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      ChipMark(look)
      Text(
          text,
          style = MaterialTheme.typography.labelMedium,
          textDecoration = look.textDecoration,
      )
    }
  }
}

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
      options =
          DialogOptions(
              contentSpacing = Spacing.lg,
              columnModifier = Modifier.verticalScroll(rememberScrollState()),
          ),
  ) { firstChip ->
    ChipGroup {
      genres.forEachIndexed { index, genre ->
        GenreChip(
            genre.apiName,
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
          destructive = true,
      )
      AppButton(stringResource(R.string.genre_picker_done), onClick = onClose)
    }
  }
}
