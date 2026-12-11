package com.rasmuskard.whatwatch.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.rasmuskard.whatwatch.data.Title

/**
 * The tab shown, the title opened and the title focused on the settings screen, and the focus
 * requesters of its tabs and of the rows of [lists].
 */
@Stable
internal class SettingsState(
    val lists: SavedLists,
    shownTab: MutableState<SettingsTab>,
    opened: MutableState<String?>,
    focused: MutableState<Title?>,
    private val tabFocus: Map<SettingsTab, FocusRequester>,
) {
  var shownTab by shownTab
    private set

  var opened by opened
  var focused by focused
  private val rowFocus =
      (lists.watchlist + lists.notSuggested).associate { it.id to FocusRequester() }

  /** Shows [tab], which has no title focused yet. */
  fun showTab(tab: SettingsTab) {
    focused = null
    shownTab = tab
  }

  fun tabFocus(tab: SettingsTab) = tabFocus.getValue(tab)

  fun rowFocus(title: Title) = rowFocus.getValue(title.id)

  /** The opened title's row when the shown tab lists it, otherwise the shown tab. */
  fun entryFocus(): FocusRequester =
      lists.of(shownTab).firstOrNull { it.id.value == opened }?.let(::rowFocus)
          ?: tabFocus(shownTab)
}

/** A [SettingsState] that keeps the shown tab and the opened title across recreation. */
@Composable
internal fun rememberSettingsState(lists: SavedLists): SettingsState {
  val shownTab = rememberSaveable { mutableStateOf(SettingsTab.Language) }
  val opened = rememberSaveable { mutableStateOf<String?>(null) }
  val focused = remember { mutableStateOf<Title?>(null) }
  val tabFocus = remember { SettingsTab.entries.associateWith { FocusRequester() } }
  return remember(lists) { SettingsState(lists, shownTab, opened, focused, tabFocus) }
}
