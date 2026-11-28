package com.rasmuskard.whatwatch.ui.filters

import com.rasmuskard.whatwatch.data.Bounds
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.data.TitleKinds
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersViewModelTest {
  @Test
  fun `starts at both kinds, rating 5_0 and up, 1965 and later, 5 000 votes and up`() {
    assertEquals(
        Filters(
            kinds = TitleKinds.Both,
            ratingTenths = Bounds(min = 50, max = null),
            years = Bounds(min = 1965, max = null),
            minVotes = 5_000,
            genres = emptyMap(),
        ),
        FiltersViewModel().filters.value,
    )
  }
}
