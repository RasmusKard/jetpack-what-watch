package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.rasmuskard.whatwatch.data.AppVersion
import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.NewerRelease
import com.rasmuskard.whatwatch.data.Release
import com.rasmuskard.whatwatch.data.ReleaseNotes
import com.rasmuskard.whatwatch.data.TitleKinds
import com.rasmuskard.whatwatch.ui.filters.FiltersScreen
import com.rasmuskard.whatwatch.ui.filters.FiltersUiState
import com.rasmuskard.whatwatch.ui.filters.PanelActions
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState
import okhttp3.HttpUrl.Companion.toHttpUrl

/** The update boards' release notes, of 0.4.0 over 0.3.0. */
internal val BoardNotes =
    ReleaseNotes(
        new =
            listOf(
                "Redesign the filters screen as film reels",
                "Add a die launcher icon and banner",
                "Show what's new before you update",
            ),
        fixed = listOf("Keep focus on Roll after deleting the last preset"),
    )

/** [BoardNotes], then the notes of 0.3.0 and 0.2.0: too long for the window. */
internal val LongNotes =
    BoardNotes +
        ReleaseNotes(
            new = listOf("Add Estonian with a language toggle"),
            fixed = listOf("Make the Estonian wording more natural"),
        ) +
        ReleaseNotes(
            new =
                listOf(
                    "Play trailers inside the app",
                    "Show when a newer version is out",
                    "Install updates from inside the app",
                ),
        )

/**
 * The filters screen with an update to 0.4.0 from [installed] whose notes are [notes]. Nothing is
 * downloaded: the first install fails at once, and every later one keeps downloading.
 */
@Composable
fun WhatsNewSpecimen(notes: ReleaseNotes, installed: AppVersion) {
  var state by remember {
    mutableStateOf(
        FiltersUiState(
            presets = listOf(FilterPreset(1, BoardPreset)),
            matchCount = BOARD_MATCH_COUNT,
            update =
                AvailableUpdate(
                    NewerRelease(
                        Release(version("0.4.0"), "https://example.com/app.apk".toHttpUrl()),
                        installed,
                        notes,
                    ),
                ),
        ),
    )
  }
  var installs by remember { mutableIntStateOf(0) }
  FiltersScreen(
      state,
      onFiltersChange = { state = state.copy(filters = it) },
      onRoll = {},
      actions =
          PanelActions(onSave = {}, onLoad = {}, onDelete = {}) {
            installs++
            val install = if (installs == 1) InstallState.Failed else InstallState.InProgress
            state = state.copy(update = state.update?.copy(install = install))
          },
  )
}

internal fun version(text: String) = checkNotNull(AppVersion.parse(text))

private val BoardPreset =
    Filters.Default.copy(kinds = TitleKinds.Movies, ratingTenths = Bounds(min = 80, max = null))
        .withGenre(Genre.Drama, GenreChoice.Included)

private const val BOARD_MATCH_COUNT = 21_713
