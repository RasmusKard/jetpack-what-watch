package com.rasmuskard.whatwatch.navigation

import androidx.navigation3.runtime.NavKey
import com.rasmuskard.whatwatch.data.ItemId
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
  @Serializable data object Home : Route

  @Serializable data class Details(val id: ItemId) : Route
}
