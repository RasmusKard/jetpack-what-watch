package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import kotlinx.serialization.json.Json

internal const val LAST_FILTERS_KEY = "last_filters"

interface LastFiltersStore {
  /** The filters last saved, or null when none are saved or they can no longer be read. */
  fun filters(): Filters?

  fun save(filters: Filters)
}

class SharedPreferencesLastFiltersStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) : LastFiltersStore {
  override fun filters(): Filters? = preferences.readJson(json, LAST_FILTERS_KEY)

  override fun save(filters: Filters) = preferences.writeJson(json, LAST_FILTERS_KEY, filters)
}
