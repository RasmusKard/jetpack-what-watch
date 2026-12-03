package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.component.FilterValue
import com.rasmuskard.whatwatch.ui.component.PresetName
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

/** The reference table's rows in issue #78, in its order. */
internal val ReferencePresets: List<Filters> =
    with(Filters.Default) {
      listOf(
          copy(kinds = TitleKinds.Movies, ratingTenths = Bounds(min = 70, max = null))
              .withGenre(Genre.Horror, GenreChoice.Included),
          copy(kinds = TitleKinds.Shows, years = Bounds(min = 1990, max = 1999))
              .withGenre(Genre.Comedy, GenreChoice.Included),
          copy(
                  kinds = TitleKinds.Shows,
                  ratingTenths = Bounds(min = 70, max = null),
                  years = Bounds(min = 1990, max = null),
                  minVotes = 20_000,
              )
              .withGenre(Genre.Horror, GenreChoice.Included),
          copy(
              ratingTenths = Bounds(min = 65, max = null),
              genres =
                  listOf(Genre.Action, Genre.Adventure, Genre.SciFi, Genre.Fantasy).associateWith {
                    GenreChoice.Included
                  },
          ),
          copy(years = Bounds(min = null, max = 1979))
              .withGenre(Genre.Western, GenreChoice.Included),
          copy(kinds = TitleKinds.Movies, ratingTenths = Bounds(min = null, max = 60)),
          copy(minVotes = 50_000),
          withGenre(Genre.Romance, GenreChoice.Excluded),
          copy(years = Bounds(min = null, max = null)),
      )
    }

/** Each reference preset's name in a button as wide as the filters screen's panel. */
@Composable
fun PresetNameSpecimen(modifier: Modifier = Modifier) {
  val firstFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) { firstFocus.requestFocus() }
  ScreenFrame(modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      Spacer(Modifier.weight(1f))
      Surface(
          Modifier.weight(1f),
          shape = MaterialTheme.shapes.large,
          colors =
              SurfaceDefaults.colors(
                  containerColor = MaterialTheme.colorScheme.surface,
                  contentColor = MaterialTheme.colorScheme.onSurface,
              ),
      ) {
        Column(
            Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          ReferencePresets.forEachIndexed { index, filters ->
            FilterValue(
                onClick = {},
                Modifier.fillMaxWidth()
                    .then(if (index == 0) Modifier.focusRequester(firstFocus) else Modifier),
            ) {
              PresetName(filters)
            }
          }
        }
      }
    }
  }
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun PresetNameSpecimenPreview() {
  AppTheme { PresetNameSpecimen() }
}
