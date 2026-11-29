package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal const val PRESETS_KEY = "presets"

class SharedPreferencesFilterPresetStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) : FilterPresetStore {
  override fun presets(): List<FilterPreset> =
      preferences
          .getString(PRESETS_KEY, null)
          ?.let { stored ->
            runCatching { json.decodeFromString<List<FilterPreset>>(stored) }.getOrNull()
          }
          .orEmpty()
          .map { it.copy(filters = it.filters.withoutOffGenres()) }

  override fun add(filters: Filters): List<FilterPreset> {
    val saved = presets()
    val next = FilterPreset(id = nextPresetId(saved), filters = filters)
    val updated = saved + next
    preferences.edit().putString(PRESETS_KEY, json.encodeToString(updated)).apply()
    return updated
  }
}
