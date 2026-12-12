package com.rasmuskard.whatwatch.data

import android.content.SharedPreferences
import kotlinx.serialization.json.Json

internal const val PRESETS_KEY = "presets"

class FilterPresetStore(
    private val preferences: SharedPreferences,
    private val json: Json,
) {
  /** Every saved preset except any that holds [Filters.Default], which Reset filters covers. */
  fun presets(): List<FilterPreset> =
      preferences.readJson<List<FilterPreset>>(json, PRESETS_KEY).orEmpty().filterNot {
        it.filters == Filters.Default
      }

  /** Saves [filters] as the next numbered preset and returns every preset. */
  fun add(filters: Filters): List<FilterPreset> {
    val saved = presets()
    val next = FilterPreset(id = (saved.maxOfOrNull { it.id } ?: 0) + 1, filters = filters)
    val updated = saved + next
    preferences.writeJson(json, PRESETS_KEY, updated)
    return updated
  }

  /** Removes the preset with [id], if there is one, and returns every preset left. */
  fun delete(id: Int): List<FilterPreset> {
    val updated = presets().filterNot { it.id == id }
    preferences.writeJson(json, PRESETS_KEY, updated)
    return updated
  }
}
