package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

@Serializable data class FilterPreset(val id: Int, val filters: Filters)

internal fun nextPresetId(presets: List<FilterPreset>): Int =
    (presets.maxOfOrNull { it.id } ?: 0) + 1

interface FilterPresetStore {
  /** Every saved preset except any that holds [Filters.Default], which Reset filters covers. */
  fun presets(): List<FilterPreset>

  /** Saves [filters] as the next numbered preset and returns every preset. */
  fun add(filters: Filters): List<FilterPreset>

  /** Removes the preset with [id], if there is one, and returns every preset left. */
  fun delete(id: Int): List<FilterPreset>
}
