package com.rasmuskard.whatwatch.ui.filters

import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.GenreChoice
import com.rasmuskard.whatwatch.data.TitleKinds
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersViewModelTest {
  private val defaults =
      Filters(
          kinds = TitleKinds.Both,
          ratingTenths = Bounds(min = 50, max = null),
          years = Bounds(min = 1965, max = null),
          minVotes = 5_000,
          genres = emptyMap(),
      )

  @Test
  fun `starts at both kinds, rating 5_0 and up, 1965 and later, 5 000 votes and up`() {
    assertEquals(defaults, FiltersViewModel().filters.value)
  }

  @Test
  fun `reset returns every filter to its default`() {
    val viewModel = FiltersViewModel()
    viewModel.update(
        Filters(
            kinds = TitleKinds.Shows,
            ratingTenths = Bounds(min = null, max = 80),
            years = Bounds(min = 2000, max = 2010),
            minVotes = 0,
            genres = mapOf("Drama" to GenreChoice.Excluded),
        ),
    )

    viewModel.reset()

    assertEquals(defaults, viewModel.filters.value)
  }
}
