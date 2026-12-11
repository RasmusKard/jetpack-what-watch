package com.rasmuskard.whatwatch.data

class InMemoryWatchlistStore(private var stored: List<TitleId> = emptyList()) : WatchlistStore {
  override fun watchlist(): List<TitleId> = stored

  override fun save(watchlist: List<TitleId>) {
    stored = watchlist
  }
}
