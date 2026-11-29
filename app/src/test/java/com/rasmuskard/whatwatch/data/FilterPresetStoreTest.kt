package com.rasmuskard.whatwatch.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FilterPresetStoreTest {
  private val preferences =
      ApplicationProvider.getApplicationContext<Context>()
          .getSharedPreferences("filter_presets_test", Context.MODE_PRIVATE)
  private val store = SharedPreferencesFilterPresetStore(preferences, DataModule.json())

  @Before
  fun clearStorage() {
    preferences.edit().clear().commit()
  }

  @Test
  fun `a saved filter set reads back through a new store`() {
    val filters =
        Filters(
            kinds = TitleKinds.Shows,
            ratingTenths = Bounds(min = 62, max = 91),
            years = Bounds(min = 1970, max = 2005),
            minVotes = 50_000,
            genres = mapOf("Drama" to GenreChoice.Included, "Horror" to GenreChoice.Excluded),
        )

    store.add(filters)

    val reopened = SharedPreferencesFilterPresetStore(preferences, DataModule.json())
    assertEquals(listOf(FilterPreset(id = 1, filters = filters)), reopened.presets())
  }

  @Test
  fun `numbers presets in save order and keeps the earlier ones`() {
    store.add(Filters.Default)
    store.add(Filters.Default.copy(minVotes = 10_000))

    assertEquals(listOf(1, 2), store.presets().map { it.id })
    assertEquals(
        listOf(5_000, 10_000),
        store.presets().map { it.filters.minVotes },
    )
  }

  @Test
  fun `starts empty when nothing is stored`() {
    assertEquals(emptyList<FilterPreset>(), store.presets())
  }

  @Test
  fun `starts empty when the stored list cannot be read`() {
    preferences.edit().putString(PRESETS_KEY, "[{\"id\":1").commit()

    assertEquals(emptyList<FilterPreset>(), store.presets())
  }
}
