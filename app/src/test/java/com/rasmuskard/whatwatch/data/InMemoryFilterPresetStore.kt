package com.rasmuskard.whatwatch.data

class InMemoryFilterPresetStore(
    initial: List<FilterPreset> = emptyList(),
) : FilterPresetStore {
  private var stored = initial

  override fun presets(): List<FilterPreset> = stored

  override fun add(filters: Filters): List<FilterPreset> {
    stored = stored + FilterPreset(id = nextPresetId(stored), filters = filters)
    return stored
  }

  override fun delete(id: Int): List<FilterPreset> {
    stored = stored.filterNot { it.id == id }
    return stored
  }
}
