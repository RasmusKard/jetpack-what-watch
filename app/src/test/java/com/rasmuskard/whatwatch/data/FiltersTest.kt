package com.rasmuskard.whatwatch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FiltersTest {
  @Test
  fun `withGenre sets an included or excluded genre and leaves an off one out`() {
    val included = Filters.Default.withGenre(Genre.Drama, GenreChoice.Included)
    val excluded = included.withGenre(Genre.Drama, GenreChoice.Excluded)
    val off = excluded.withGenre(Genre.Drama, GenreChoice.Off)

    assertEquals(mapOf(Genre.Drama to GenreChoice.Included), included.genres)
    assertEquals(mapOf(Genre.Drama to GenreChoice.Excluded), excluded.genres)
    assertEquals(Filters.Default, off)
  }

  @Test
  fun `refuses a genre stored as off`() {
    assertThrows(IllegalArgumentException::class.java) {
      Filters.Default.copy(genres = mapOf(Genre.Drama to GenreChoice.Off))
    }
  }

  @Test
  fun `allows equal, one-sided and missing bounds`() {
    assertEquals(1990, Bounds(min = 1990, max = 1990).max)
    assertNull(Bounds(min = 1990, max = null).max)
    assertNull(Bounds(min = null, max = null).min)
  }

  @Test
  fun `refuses a minimum above the maximum`() {
    assertThrows(IllegalArgumentException::class.java) { Bounds(min = 2000, max = 1990) }
  }

  @Test
  fun `knows every genre by its API name`() {
    assertEquals(Genre.entries, Genre.entries.map { Genre.fromApiName(it.apiName) })
    assertNull(Genre.fromApiName("Not-A-Genre"))
  }
}
