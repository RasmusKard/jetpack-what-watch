package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

class LiveApiTest {
  // Anonymous and read-only: these checks never log in and never record watched titles.
  private val repository =
      ApiTitleRepository(DataModule.okHttpClient(), DataModule.json(), DataModule.apiBaseUrl())

  @Before
  fun requireLiveApiFlag() {
    assumeTrue("Runs only with -PliveApi", System.getProperty("liveApi").toBoolean())
  }

  @Test
  fun `production returns random titles`() = runTest {
    val result = repository.randomTitles(Filters.Default)

    assertTrue("Got $result", result is ApiResult.Success && result.value.isNotEmpty())
  }

  @Test
  fun `production returns only titles that match every filter`() = runTest {
    val result =
        repository.randomTitles(
            Filters(
                kinds = TitleKinds.Shows,
                ratingTenths = Bounds(min = 70, max = 95),
                years = Bounds(min = 1990, max = 2020),
                minVotes = 10_000,
                genres =
                    mapOf(
                        Genre.Drama to GenreChoice.Included,
                        Genre.SciFi to GenreChoice.Included,
                        Genre.Comedy to GenreChoice.Excluded,
                    ),
            ),
        )

    assertTrue("Got $result", result is ApiResult.Success && result.value.isNotEmpty())
    val mismatches =
        (result as ApiResult.Success).value.filterNot {
          it.type in setOf(TitleType.TvSeries, TitleType.TvMiniSeries) &&
              it.rating in 7.0..9.5 &&
              it.year in 1990..2020 &&
              it.votes >= 10_000 &&
              it.genres.any { genre -> genre in setOf(Genre.Drama, Genre.SciFi) } &&
              Genre.Comedy !in it.genres
        }
    assertEquals(emptyList<Title>(), mismatches)
  }

  @Test
  fun `production counts titles, and a filter nothing matches counts zero`() = runTest {
    val everything = repository.matchCount(Filters.Default.copy(minVotes = 0))
    val nothing =
        repository.matchCount(Filters.Default.copy(years = Bounds(min = 3000, max = null)))

    assertTrue(
        "Got $everything",
        everything is ApiResult.Success && everything.value is MatchCount.Estimate,
    )
    assertEquals(ApiResult.Success(MatchCount.Exact(0)), nothing)
  }
}
