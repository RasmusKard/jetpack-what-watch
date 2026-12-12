package com.rasmuskard.whatwatch.ui.specimen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rasmuskard.whatwatch.data.Genre
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.data.TitleType
import com.rasmuskard.whatwatch.ui.result.LinkStatus
import com.rasmuskard.whatwatch.ui.result.ResultActions
import com.rasmuskard.whatwatch.ui.result.ResultPage
import com.rasmuskard.whatwatch.ui.result.ResultScreen
import com.rasmuskard.whatwatch.ui.result.ResultUiState
import com.rasmuskard.whatwatch.ui.result.TitleActions

private const val SAMPLE_URL = "https://example.com"

/** Each sample title on the result screen with every button. Up and down step between them. */
@Composable
fun TitleTextSpecimen(modifier: Modifier = Modifier) {
  val pages = remember {
    TitleSample.entries.map { ResultPage.Showing(it.title) }
  }
  var index by remember { mutableIntStateOf(0) }
  ResultScreen(
      ResultUiState(pages, last = null, index = index, upcomingPosterUrl = null),
      links = LinkStatus(),
      actions =
          ResultActions(
              onRollAgain = {},
              onPrevious = { index = (index - 1).coerceAtLeast(0) },
              onNext = { index = (index + 1).coerceAtMost(pages.lastIndex) },
              onChangeFilters = {},
              title =
                  TitleActions(
                      onOpenLink = { _, _, _ -> },
                      onToggleWatchlist = {},
                      onToggleNotSuggested = {},
                  ),
          ),
      modifier = modifier,
  )
}

private enum class TitleSample(val title: Title) {
  Short(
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
          plexUrl = SAMPLE_URL,
          trailerUrl = SAMPLE_URL,
      ),
  ),
  Usual(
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
          plexUrl = SAMPLE_URL,
          trailerUrl = SAMPLE_URL,
      ),
  ),
  Long(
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
          plexUrl = SAMPLE_URL,
          trailerUrl = SAMPLE_URL,
      ),
  ),
  MissingFields(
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
          plexUrl = SAMPLE_URL,
          trailerUrl = SAMPLE_URL,
      ),
  ),
}
