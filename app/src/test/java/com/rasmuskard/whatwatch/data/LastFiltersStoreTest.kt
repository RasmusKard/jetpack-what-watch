package com.rasmuskard.whatwatch.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LastFiltersStoreTest {
  private val preferences = clearedPreferences("last_filters_test")
  private val store = SharedPreferencesLastFiltersStore(preferences, DataModule.json())

  @Test
  fun `saved filters read back through a new store`() {
    store.save(sampleFilters)

    val reopened = SharedPreferencesLastFiltersStore(preferences, DataModule.json())
    assertEquals(sampleFilters, reopened.filters())
  }

  @Test
  fun `a later save replaces the earlier one`() {
    store.save(Filters.Default.copy(minVotes = 10_000))
    store.save(Filters.Default.copy(minVotes = 50_000))

    assertEquals(50_000, store.filters()?.minVotes)
  }

  @Test
  fun `reads genres an older build stored as off, and genres it does not know, as missing`() {
    val stored = storedDefaultFilters(genres = STORED_OFF_AND_UNKNOWN_GENRES)
    preferences.edit().putString(LAST_FILTERS_KEY, stored).commit()

    assertEquals(Filters.Default.copy(genres = readableGenres), store.filters())
  }

  @Test
  fun `stores genres by their API names`() {
    store.save(Filters.Default.copy(genres = mapOf(Genre.SciFi to GenreChoice.Included)))

    val stored = checkNotNull(preferences.getString(LAST_FILTERS_KEY, null))
    assertTrue(stored, "\"genres\":{\"Sci-Fi\":\"Included\"}" in stored)
  }

  @Test
  fun `has no filters when a stored minimum is above its maximum`() {
    val stored =
        storedDefaultFilters(genres = "{}")
            .replace(""""min":1965,"max":null""", """"min":2000,"max":1990""")
    preferences.edit().putString(LAST_FILTERS_KEY, stored).commit()

    assertNull(store.filters())
  }

  @Test
  fun `has no filters when nothing is stored`() {
    assertNull(store.filters())
  }

  @Test
  fun `has no filters when the stored text cannot be read`() {
    preferences.edit().putString(LAST_FILTERS_KEY, "{\"kinds\":").commit()

    assertNull(store.filters())
  }
}
