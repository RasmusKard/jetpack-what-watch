package com.rasmuskard.whatwatch.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice

/**
 * Shows [genre]'s icon and name. A centre press calls [onChoiceChange] with [GenreChoice.next] of
 * [choice]. A screen reader hears the choice by name.
 */
@Composable
fun GenreChip(
    genre: Genre,
    choice: GenreChoice,
    onChoiceChange: (GenreChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
  val (look, spokenChoice) =
      when (choice) {
        GenreChoice.Off -> ChipLook.Off to stringResource(R.string.genre_choice_off)
        GenreChoice.Included -> ChipLook.Checked to stringResource(R.string.genre_choice_included)
        GenreChoice.Excluded -> ChipLook.Crossed to stringResource(R.string.genre_choice_excluded)
      }
  MarkedChip(
      stringResource(genre.label),
      look,
      onClick = { onChoiceChange(choice.next()) },
      modifier = modifier.semantics { stateDescription = spokenChoice },
      icon = genre.icon,
  )
}
