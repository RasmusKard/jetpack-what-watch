package com.rasmuskard.whatwatch.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatchlistStoreTest {
  private val preferences = clearedPreferences("watchlist_test")
  private val store = SharedPreferencesWatchlistStore(preferences, DataModule.json())

  @Test
  fun `a saved watchlist reads back in order through a new store`() {
    store.save(listOf(TitleId("tt2"), TitleId("tt1")))

    val reopened = SharedPreferencesWatchlistStore(preferences, DataModule.json())
    assertEquals(listOf(TitleId("tt2"), TitleId("tt1")), reopened.watchlist())
  }

  @Test
  fun `is empty when nothing is stored`() {
    assertEquals(emptyList<TitleId>(), store.watchlist())
  }

  @Test
  fun `is empty when the stored text cannot be read`() {
    preferences.edit().putString(WATCHLIST_KEY, "[\"not-an-id\"]").commit()

    assertEquals(emptyList<TitleId>(), store.watchlist())
  }
}
