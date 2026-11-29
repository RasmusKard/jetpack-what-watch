package com.rasmuskard.whatwatch.ui.component

import com.rasmuskard.whatwatch.data.Genre
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterIconsTest {
  @Test
  fun `gives every genre its own icon, not the any-genre one`() {
    val icons = Genre.entries.associateWith(::genreIcon)

    assertEquals(
        emptyList<Genre>(),
        icons.filterValues { it == FilterIcon.AnyGenre.drawable }.keys.toList(),
    )
    assertEquals(
        emptyList<List<Genre>>(),
        icons.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 },
    )
  }

  @Test
  fun `keeps the genre icons apart from the filter icons`() {
    val filterIcons = FilterIcon.entries.map { it.drawable }

    assertEquals(filterIcons.size, filterIcons.toSet().size)
    assertEquals(emptyList<Genre>(), Genre.entries.filter { genreIcon(it) in filterIcons })
  }
}
