package com.rasmuskard.whatwatch.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

class LiveApiTest {
  // Anonymous: these checks never log in.
  private val repository =
      ApiTitleRepository(DataModule.okHttpClient(), DataModule.json(), DataModule.apiBaseUrl())

  @Before
  fun requireLiveApiFlag() {
    assumeTrue("Runs only with -PliveApi", System.getProperty("liveApi").toBoolean())
  }

  @Test
  fun `production returns random titles`() = runTest {
    val result = repository.randomTitles(Filters.Default, excluding = emptySet())

    assertTrue("Got $result", result is ApiResult.Success && result.value.isNotEmpty())
  }

  @Test
  fun `production leaves out the excluded titles`() = runTest {
    val first = repository.randomTitles(Filters.Default, excluding = emptySet())
    val excluded = (first as ApiResult.Success).value.mapTo(HashSet()) { it.id }

    val second = (repository.randomTitles(Filters.Default, excluded) as ApiResult.Success).value

    assertTrue(second.isNotEmpty())
    assertEquals(emptyList<TitleId>(), second.map { it.id }.filter { it in excluded })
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
            excluding = emptySet(),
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
  fun `production counts exactly, so movies and shows add up to both`() = runTest {
    val (both, movies, shows) =
        listOf(TitleKinds.Both, TitleKinds.Movies, TitleKinds.Shows).map { kinds ->
          val count = repository.matchCount(Filters.Default.copy(kinds = kinds))
          checkNotNull(count.getOrNull()) { "Got $count for $kinds" }
        }
    val nothing =
        repository.matchCount(Filters.Default.copy(years = Bounds(min = 3000, max = null)))

    assertTrue("Got $both", both > 200)
    assertEquals(both, movies + shows)
    assertEquals(ApiResult.Success(0), nothing)
  }
}
