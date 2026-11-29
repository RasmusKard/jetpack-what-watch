package com.rasmuskard.whatwatch.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
  fun `reads genres an older build stored as off as missing`() {
    val stored = DataModule.json().encodeToString(Filters.Default.copy(genres = withOffGenre))
    preferences.edit().putString(LAST_FILTERS_KEY, stored).commit()

    assertEquals(Filters.Default.copy(genres = withoutOffGenre), store.filters())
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
