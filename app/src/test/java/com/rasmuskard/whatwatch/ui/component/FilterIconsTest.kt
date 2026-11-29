package com.rasmuskard.whatwatch.ui.component

import com.rasmuskard.whatwatch.data.AllGenres
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterIconsTest {
  @Test
  fun `gives every genre its own icon, not the any-genre one`() {
    val icons = AllGenres.associateWith(::genreIcon)

    assertEquals(
        emptyList<String>(),
        icons.filterValues { it == FilterIcon.AnyGenre.drawable }.keys.toList(),
    )
    assertEquals(
        emptyList<List<String>>(),
        icons.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 },
    )
  }

  @Test
  fun `keeps the genre icons apart from the filter icons`() {
    val filterIcons = FilterIcon.entries.map { it.drawable }

    assertEquals(filterIcons.size, filterIcons.toSet().size)
    assertEquals(emptyList<String>(), AllGenres.filter { genreIcon(it) in filterIcons })
  }

  @Test
  fun `falls back to the any-genre icon for a genre it does not know`() {
    assertEquals(FilterIcon.AnyGenre.drawable, genreIcon("Not A Genre"))
  }
}
