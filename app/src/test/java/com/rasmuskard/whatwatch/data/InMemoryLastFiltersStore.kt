package com.rasmuskard.whatwatch.data

class InMemoryLastFiltersStore(private var stored: Filters? = null) : LastFiltersStore {
  override fun filters(): Filters? = stored

  override fun save(filters: Filters) {
    stored = filters
  }
}
