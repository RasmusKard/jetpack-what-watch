package com.rasmuskard.whatwatch.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val ChipPadding = PaddingValues(horizontal = Spacing.sm, vertical = Spacing.xs)

/**
 * Shows [genre]'s icon and name. An included genre's icon is Apricot and an excluded one's is
 * slashed; both sit in an outlined window, while an off genre is its icon and name alone. A centre
 * press calls [onChoiceChange] with [GenreChoice.next] of [choice]. A screen reader hears the
 * choice by name.
 */
@Composable
fun GenreChip(
    genre: Genre,
    choice: GenreChoice,
    onChoiceChange: (GenreChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val rest =
      when (choice) {
        GenreChoice.Off -> RestLook(Color.Transparent, colors.onSurfaceVariant, Color.Transparent)
        GenreChoice.Included -> RestLook(colors.background, colors.onBackground, colors.border)
        GenreChoice.Excluded -> RestLook(colors.background, colors.onSurfaceVariant, colors.border)
      }
  val spokenChoice =
      stringResource(
          when (choice) {
            GenreChoice.Off -> R.string.genre_choice_off
            GenreChoice.Included -> R.string.genre_choice_included
            GenreChoice.Excluded -> R.string.genre_choice_excluded
          },
      )
  FocusButton(
      onClick = { onChoiceChange(choice.next()) },
      ButtonLook(rest, MaterialTheme.shapes.small, ChipPadding),
      modifier.semantics {
        selected = choice != GenreChoice.Off
        stateDescription = spokenChoice
      },
  ) {
    GenreIcon(genre, choice, cut = colors.background)
    Spacer(Modifier.width(Spacing.xs))
    Text(
        stringResource(genre.label),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
  }
}

/** [genre]'s icon: Apricot when included, slashed in [cut] when excluded, Heather otherwise. */
@Composable
internal fun GenreIcon(genre: Genre, choice: GenreChoice, cut: Color) {
  CompositionLocalProvider(LocalContentColor provides genreInk(choice)) {
    SlashableIcon(genre.icon, slashed = choice == GenreChoice.Excluded, cut = cut)
  }
}

@Composable
@ReadOnlyComposable
internal fun genreInk(choice: GenreChoice) =
    if (choice == GenreChoice.Included) MaterialTheme.colorScheme.tertiary
    else MaterialTheme.colorScheme.onSurfaceVariant
