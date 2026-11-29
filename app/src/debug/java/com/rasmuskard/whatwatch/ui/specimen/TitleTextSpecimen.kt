package com.rasmuskard.whatwatch.ui.specimen

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

@Composable
fun TitleTextSpecimen(modifier: Modifier = Modifier) {
  var shown by remember { mutableStateOf(TitleSample.entries.first()) }
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
      Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        TitleSample.entries.forEach { sample ->
          AppButton(
              stringResource(sample.label),
              onClick = { shown = sample },
              modifier =
                  if (sample == TitleSample.entries.first()) Modifier.focusRequester(focusRequester)
                  else Modifier,
          )
        }
      }
      TitleText(shown.title)
    }
  }
}

private enum class TitleSample(@StringRes val label: Int, val title: Title) {
  Short(
      R.string.specimen_short_name,
      Title(
          id = TitleId("tt0041116"),
          name = "Amazon Quest",
          type = TitleType.Movie,
          year = 1949,
          runtimeMinutes = 75,
          rating = 6.0,
          votes = 52,
          genres = listOf(Genre.Action, Genre.Adventure, Genre.Drama),
          plot =
              "Thomas Dekker is a diamond cutter attempting to reclaim his right to a portion of " +
                  "a rubber empire in the early part of the twentieth century. Tom travels to " +
                  "Brazil to uncover the fate of his father and along the way meets Teresa, a " +
                  "local girl who offers to be his guide in the jungle. Eventually, they " +
                  "encounter three armed men who take them to Lobato, a bandit who knew his " +
                  "father. Once convinced that Tom is his friend's son, Lobato tells him a lengthy " +
                  "story which culminates with his meeting Tom's father, who rescued him " +
                  "from drowning. With the help of \"flashbacks\" from an obscure South " +
                  "American feature, Tom learns what really became of his father.",
          posterUrl = null,
          plexUrl = null,
      ),
  ),
  Usual(
      R.string.specimen_usual_name,
      Title(
          id = TitleId("tt0111161"),
          name = "The Shawshank Redemption",
          type = TitleType.Movie,
          year = 1994,
          runtimeMinutes = 142,
          rating = 9.3,
          votes = 3_100_000,
          genres = listOf(Genre.Drama),
          plot =
              "A banker sentenced to life for a murder he says he did not commit befriends a " +
                  "fellow prisoner over two decades.",
          posterUrl = null,
          plexUrl = null,
      ),
  ),
  Long(
      R.string.specimen_long_name,
      Title(
          id = TitleId("tt0057012"),
          name = "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb",
          type = TitleType.Movie,
          year = 1964,
          runtimeMinutes = 95,
          rating = 8.4,
          votes = 550_000,
          genres = listOf(Genre.Comedy, Genre.War),
          plot =
              "A general who has lost his mind orders a nuclear strike on the Soviet Union, and " +
                  "the President, his advisers and a British officer try to call the bombers " +
                  "back before the world ends.",
          posterUrl = null,
          plexUrl = null,
      ),
  ),
  MissingFields(
      R.string.specimen_missing_fields,
      Title(
          id = TitleId("tt1743283"),
          name = "Severnyy sfinks",
          type = TitleType.TvSeries,
          year = 2003,
          runtimeMinutes = null,
          rating = 7.7,
          votes = 11,
          genres = emptyList(),
          plot = null,
          posterUrl = null,
          plexUrl = null,
      ),
  ),
}
