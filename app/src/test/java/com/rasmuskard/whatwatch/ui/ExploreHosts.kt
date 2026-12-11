package com.rasmuskard.whatwatch.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.sampleLists
import com.rasmuskard.whatwatch.sampleTitles
import com.rasmuskard.whatwatch.ui.result.TitlePage
import com.rasmuskard.whatwatch.ui.settings.SavedLists
import com.rasmuskard.whatwatch.ui.settings.SettingsPage
import com.rasmuskard.whatwatch.ui.settings.SettingsState
import com.rasmuskard.whatwatch.ui.settings.rememberSettingsState
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame

/** The result page of [title] with [buttons] in place of its buttons. */
@Composable
internal fun TitlePageHost(title: Title = sampleTitles.first(), buttons: @Composable () -> Unit) {
  ScreenFrame { TitlePage(title, buttons, history = {}) }
}

/** The settings screen showing [lists], with [list] in place of the shown tab's content. */
@Composable
internal fun SettingsHost(
    lists: SavedLists = sampleLists,
    list: @Composable ColumnScope.(SettingsState) -> Unit,
) {
  val state = rememberSettingsState(lists)
  SettingsPage(state) { list(state) }
}
