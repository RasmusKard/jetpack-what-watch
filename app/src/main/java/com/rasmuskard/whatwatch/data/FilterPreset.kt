package com.rasmuskard.whatwatch.data

import kotlinx.serialization.Serializable

@Serializable data class FilterPreset(val id: Int, val filters: Filters)
