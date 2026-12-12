package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import kotlinx.serialization.json.Json

internal const val PRESETS_KEY = "presets"

class SharedPreferencesFilterPresetStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) : FilterPresetStore {
  override fun presets(): List<FilterPreset> =
      preferences.readJson<List<FilterPreset>>(json, PRESETS_KEY).orEmpty().filterNot {
        it.filters == Filters.Default
      }

  override fun add(filters: Filters): List<FilterPreset> {
    val saved = presets()
    val next = FilterPreset(id = nextPresetId(saved), filters = filters)
    val updated = saved + next
    preferences.writeJson(json, PRESETS_KEY, updated)
    return updated
  }

  override fun delete(id: Int): List<FilterPreset> {
    val updated = presets().filterNot { it.id == id }
    preferences.writeJson(json, PRESETS_KEY, updated)
    return updated
  }
}
