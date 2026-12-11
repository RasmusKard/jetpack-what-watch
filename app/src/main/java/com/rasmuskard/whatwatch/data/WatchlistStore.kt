package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import kotlinx.serialization.json.Json

internal const val WATCHLIST_KEY = "watchlist"

interface WatchlistStore {
  /** The titles saved on the watchlist, empty when none are saved or they can no longer be read. */
  fun watchlist(): List<TitleId>

  fun save(watchlist: List<TitleId>)
}

class SharedPreferencesWatchlistStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) : WatchlistStore {
  override fun watchlist(): List<TitleId> =
      preferences.readJson<List<TitleId>>(json, WATCHLIST_KEY).orEmpty()

  override fun save(watchlist: List<TitleId>) =
      preferences.writeJson(json, WATCHLIST_KEY, watchlist)
}
