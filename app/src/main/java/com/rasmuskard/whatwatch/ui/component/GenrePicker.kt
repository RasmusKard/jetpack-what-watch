package com.rasmuskard.whatwatch.ui.component

import android.icu.text.ListFormatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.theme.Spacing

private const val NAMED_GENRES_MAX = 5
private const val GENRE_ICONS_MAX = 8
private const val GENRE_ICONS_PER_LINE = 4
private const val GENRE_COLUMNS = 5
private val ClearIconSize = 22.dp

/**
 * The genre filter: a [Reel] that lists the included genres, each with its icon, then the excluded
 * ones with their icons slashed. Past [NAMED_GENRES_MAX] genres it counts each group instead and
 * shows only their icons. A centre press opens a dialog headed by [matchCount], with a [GenreChip]
 * for each genre in [Genre.entries] order, five to a line at most; "Done" or back closes it, and
 * "Clear" calls [onClear] to turn every genre off. A genre missing from [choices] is off. A screen
 * reader hears the whole selection in words.
 */
@Composable
fun GenrePicker(
    choices: Map<Genre, GenreChoice>,
    matchCount: () -> String,
    onChoiceChange: (genre: Genre, choice: GenreChoice) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val dialog = rememberDialogLauncher()
  GenreReel(
      included = Genre.entries.filter { choices[it] == GenreChoice.Included },
      excluded = Genre.entries.filter { choices[it] == GenreChoice.Excluded },
      onClick = dialog::open,
      modifier = modifier.focusRequester(dialog.returnFocus),
  )
  if (dialog.isOpen) {
    GenreDialog(choices, matchCount, onChoiceChange, onClear, onClose = dialog::close)
  }
}

@Composable
private fun GenreReel(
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
  Reel(
      ReelLook(stringResource(R.string.filters_genres), FilterIcon.Genres, filled = !anyGenre),
      onClick,
      modifier.semantics { contentDescription = description },
  ) {
    when {
      anyGenre -> ReelAny(stringResource(R.string.genre_picker_any))
      included.size + excluded.size <= NAMED_GENRES_MAX -> {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
          included.forEach { GenreName(it, GenreChoice.Included) }
          excluded.forEach { GenreName(it, GenreChoice.Excluded) }
        }
      }
      else -> {
        GenreCount(R.string.genre_reel_included, included, GenreChoice.Included)
        GenreCount(R.string.genre_reel_excluded, excluded, GenreChoice.Excluded)
      }
    }
  }
}

@Composable
private fun GenreName(genre: Genre, choice: GenreChoice) {
  val colors = MaterialTheme.colorScheme
  Row(
      horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    GenreIcon(genre, choice, backdrop = colors.surface)
    Text(
        stringResource(genre.label),
        style = MaterialTheme.typography.labelLarge,
        color = if (choice == GenreChoice.Included) colors.onSurface else colors.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun GenreCount(@StringRes heading: Int, genres: List<Genre>, choice: GenreChoice) {
  if (genres.isEmpty()) return
  val colors = MaterialTheme.colorScheme
  val shown = if (genres.size <= GENRE_ICONS_MAX) genres else genres.take(GENRE_ICONS_MAX - 1)
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
        stringResource(heading, genres.size),
        Modifier.padding(top = Spacing.xs, bottom = Spacing.xxs),
        style = MaterialTheme.typography.labelMedium,
        color = if (choice == GenreChoice.Included) colors.onSurface else colors.onSurfaceVariant,
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      shown.chunked(GENRE_ICONS_PER_LINE).forEachIndexed { line, lineGenres ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          lineGenres.forEach { GenreIcon(it, choice, backdrop = colors.surface) }
          val isLast = line == (shown.size - 1) / GENRE_ICONS_PER_LINE
          if (isLast && shown.size < genres.size) {
            Text(
                stringResource(R.string.genre_picker_more, genres.size - shown.size),
                style = MaterialTheme.typography.labelSmall,
                color = genreInk(choice),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun spokenSelection(included: List<String>, excluded: List<String>): String {
  val locale = LocalConfiguration.current.locales[0]
  val formatter = remember(locale) { ListFormatter.getInstance(locale) }
  return when {
    included.isEmpty() && excluded.isEmpty() -> stringResource(R.string.genre_picker_any)
    excluded.isEmpty() -> stringResource(R.string.genre_picker_included, formatter.format(included))
    included.isEmpty() -> stringResource(R.string.genre_picker_excluded, formatter.format(excluded))
    else ->
        stringResource(
            R.string.genre_picker_both,
            stringResource(R.string.genre_picker_included, formatter.format(included)),
            stringResource(R.string.genre_picker_excluded, formatter.format(excluded)),
        )
  }
}

@Composable
private fun GenreDialog(
    choices: Map<Genre, GenreChoice>,
    matchCount: () -> String,
    onChoiceChange: (genre: Genre, choice: GenreChoice) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
) {
  AppDialog(
      onClose = onClose,
      header = { GenreDialogHeader(matchCount, onClear, onClose) },
      modifier = Modifier.padding(horizontal = Spacing.sm),
      options = DialogOptions(contentSpacing = Spacing.lg),
  ) { firstChip ->
    ChipGroup(Modifier.weight(1f, fill = false), maxColumns = GENRE_COLUMNS) {
      Genre.entries.forEachIndexed { index, genre ->
        GenreChip(
            genre,
            choices[genre] ?: GenreChoice.Off,
            onChoiceChange = { onChoiceChange(genre, it) },
            modifier = if (index == 0) Modifier.focusRequester(firstChip) else Modifier,
        )
      }
    }
  }
}

@Composable
private fun GenreDialogHeader(matchCount: () -> String, onClear: () -> Unit, onDone: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
      Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        DialogTitle(
            stringResource(R.string.genre_picker_heading),
            FilterIcon.Genres,
            Modifier.alignByBaseline(),
        )
        Text(
            matchCount(),
            Modifier.alignByBaseline(),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
      }
      Text(
          stringResource(R.string.genre_picker_hint),
          style = MaterialTheme.typography.bodySmall,
          color = colors.onSurfaceVariant,
      )
    }
    FocusButton(onClear, ButtonKind.Outline.look()) {
      Icon(
          painterResource(R.drawable.ic_clear),
          contentDescription = null,
          Modifier.padding(end = Spacing.xs).size(ClearIconSize),
      )
      Text(stringResource(R.string.genre_picker_clear))
    }
    AppButton(stringResource(R.string.genre_picker_done), onClick = onDone, kind = ButtonKind.Main)
  }
}
