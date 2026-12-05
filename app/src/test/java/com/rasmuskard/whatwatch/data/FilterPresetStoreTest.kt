package com.rasmuskard.whatwatch.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FilterPresetStoreTest {
  private val preferences = clearedPreferences("filter_presets_test")
  private val store = SharedPreferencesFilterPresetStore(preferences, DataModule.json())

  @Test
  fun `a saved filter set reads back through a new store`() {
    store.add(sampleFilters)

    val reopened = SharedPreferencesFilterPresetStore(preferences, DataModule.json())
    assertEquals(listOf(FilterPreset(id = 1, filters = sampleFilters)), reopened.presets())
  }

  @Test
  fun `numbers presets in save order and keeps the earlier ones`() {
    store.add(Filters.Default.copy(minVotes = 10_000))
    store.add(Filters.Default.copy(minVotes = 20_000))

    assertEquals(listOf(1, 2), store.presets().map { it.id })
    assertEquals(
        listOf(10_000, 20_000),
        store.presets().map { it.filters.minVotes },
    )
  }

  @Test
  fun `deletes one preset by id, keeps the rest in order, and a new store reads the same`() {
    store.add(Filters.Default.copy(minVotes = 10_000))
    store.add(Filters.Default.copy(minVotes = 20_000))
    store.add(Filters.Default.copy(minVotes = 30_000))

    val left = store.delete(2)

    val reopened = SharedPreferencesFilterPresetStore(preferences, DataModule.json())
    assertEquals(listOf(1 to 10_000, 3 to 30_000), left.map { it.id to it.filters.minVotes })
    assertEquals(left, reopened.presets())
  }

  @Test
  fun `deleting an id no preset has keeps every preset`() {
    store.add(sampleFilters)

    assertEquals(listOf(FilterPreset(id = 1, filters = sampleFilters)), store.delete(7))
  }

  @Test
  fun `reads genres an older build stored as off, and genres it does not know, as missing`() {
    val stored = storedDefaultFilters(genres = STORED_OFF_AND_UNKNOWN_GENRES)
    preferences.edit().putString(PRESETS_KEY, """[{"id":1,"filters":$stored}]""").commit()

    assertEquals(Filters.Default.copy(genres = readableGenres), store.presets().single().filters)
  }

  @Test
  fun `leaves out a stored preset that holds the default filters`() {
    val default = DataModule.json().encodeToString(Filters.Default)
    preferences.edit().putString(PRESETS_KEY, """[{"id":1,"filters":$default}]""").commit()
    store.add(sampleFilters)

    assertEquals(listOf(FilterPreset(id = 1, filters = sampleFilters)), store.presets())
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
