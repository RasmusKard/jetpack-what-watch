package com.rasmuskard.whatwatch.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedTitlesStoreTest {
  private val store = SavedTitlesStore()

  @Test
  fun `puts the newest title on the watchlist first and takes one off on a second toggle`() {
    store.toggleWatchlist(fakeTitle(1))
    store.toggleWatchlist(fakeTitle(2))
    store.toggleWatchlist(fakeTitle(3))
    assertEquals(listOf(fakeTitle(3), fakeTitle(2), fakeTitle(1)), store.titles.value.watchlist)

    store.toggleWatchlist(fakeTitle(2))

    assertEquals(SavedTitles(watchlist = listOf(fakeTitle(3), fakeTitle(1))), store.titles.value)
  }

  @Test
  fun `keeps Don't suggest again marks apart from the watchlist, newest first`() {
    store.toggleWatchlist(fakeTitle(1))
    store.toggleNotSuggested(fakeTitle(1))
    store.toggleNotSuggested(fakeTitle(2))

    store.toggleNotSuggested(fakeTitle(1))

    assertEquals(
        SavedTitles(watchlist = listOf(fakeTitle(1)), notSuggested = listOf(fakeTitle(2))),
        store.titles.value,
    )
  }
}
