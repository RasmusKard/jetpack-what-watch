package com.rasmuskard.whatwatch.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.data.TitleId
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.component.ButtonLook
import com.rasmuskard.whatwatch.ui.component.ChoiceRows
import com.rasmuskard.whatwatch.ui.component.Choices
import com.rasmuskard.whatwatch.ui.component.ControlFocusReach
import com.rasmuskard.whatwatch.ui.component.DialogTitle
import com.rasmuskard.whatwatch.ui.component.FocusButton
import com.rasmuskard.whatwatch.ui.component.RestLook
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.filters.AppLanguage
import com.rasmuskard.whatwatch.ui.filters.FocusedInView
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

/** The titles on the watchlist and those marked Don't suggest again, each newest first. */
data class SavedLists(
    val watchlist: List<Title> = emptyList(),
    val notSuggested: List<Title> = emptyList(),
) {
  fun of(tab: SettingsTab): List<Title> =
      when (tab) {
        SettingsTab.Language -> emptyList()
        SettingsTab.Watchlist -> watchlist
        SettingsTab.NotSuggested -> notSuggested
      }

  internal fun savedTitle(title: Title) =
      Route.SavedTitle(
          title,
          watchlisted = watchlist.any { it.id == title.id },
          notSuggested = notSuggested.any { it.id == title.id },
      )
}

/** A settings tab; [empty] is the note a list tab shows while its list is empty. */
enum class SettingsTab(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    @StringRes val empty: Int? = null,
) {
  Language(R.drawable.ic_language, R.string.settings_language),
  Watchlist(
      R.drawable.ic_bookmark_added,
      R.string.settings_watchlist,
      R.string.settings_watchlist_empty,
  ),
  NotSuggested(
      R.drawable.ic_eye_off,
      R.string.settings_not_suggested,
      R.string.settings_not_suggested_empty,
  ),
}

/**
 * A rail of tabs beside the page of the tab on show; focusing a tab shows it. While focus is in the
 * page the rail shrinks to its icons and a list shows the focused title's details beside it. Moving
 * into a list lands on its first row. Focus starts on the tab on show, or on the row of the title
 * last opened when the page comes back.
 */
@Composable
fun SettingsScreen(
    lists: SavedLists,
    onOpenTitle: (Route.SavedTitle) -> Unit,
    modifier: Modifier = Modifier,
) {
  val shownTab = rememberSaveable { mutableStateOf(SettingsTab.Language) }
  val tabs = remember { Tabs(shownTab) }
  var opened by rememberSaveable { mutableStateOf<String?>(null) }
  var focused by remember { mutableStateOf<Title?>(null) }
  var railFocused by remember { mutableStateOf(opened == null) }
  val railWidth by
      animateDpAsState(if (railFocused) RailWidth else IconRailWidth, label = "rail-width")
  val rowFocus =
      remember(lists) {
        (lists.watchlist + lists.notSuggested).associate { it.id to FocusRequester() }
      }
  LaunchedEffect(Unit) {
    val row = lists.of(tabs.shown).firstOrNull { it.id.value == opened }
    (if (row != null) rowFocus.getValue(row.id) else tabs.focusOfShown()).requestFocus()
  }
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
      DialogTitle(stringResource(R.string.settings), R.drawable.ic_settings)
      Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Rail(
            lists,
            tabs,
            expanded = railFocused,
            onShowTab = {
              focused = null
              tabs.shown = it
            },
            Modifier.width(railWidth).onFocusChanged { railFocused = it.hasFocus },
        )
        val details = focused.takeUnless { railFocused }
        ScrollingColumn(if (details == null) Modifier.weight(1f) else Modifier.width(ListWidth)) {
          when (val tab = tabs.shown) {
            SettingsTab.Language -> LanguageChoices()
            else ->
                TitleRows(
                    tab,
                    lists.of(tab),
                    rowFocus,
                    onFocus = { focused = it },
                    onOpen = {
                      opened = it.id.value
                      onOpenTitle(lists.savedTitle(it))
                    },
                )
          }
        }
        details?.let { TitleText(it, Modifier.weight(1f)) }
      }
    }
  }
}

/** The tab on show, kept in [shown], and a focus requester for each tab. */
@Stable
private class Tabs(shown: MutableState<SettingsTab>) {
  var shown by shown
  val focus = SettingsTab.entries.associateWith { FocusRequester() }

  fun focusOfShown() = focus.getValue(shown)
}

private val RailWidth = 240.dp
private val IconRailWidth = 64.dp
private val ListWidth = 240.dp
private val LanguageWidth = 400.dp
private val TabIconSize = 22.dp

/** The tabs as a column; moving into it from the page lands on the tab on show. */
@Composable
private fun Rail(
    lists: SavedLists,
    tabs: Tabs,
    expanded: Boolean,
    onShowTab: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
  Column(
      modifier
          .focusProperties {
            onEnter = {
              if (requestedFocusDirection != FocusDirection.Enter) {
                tabs.focusOfShown().requestFocus()
              }
            }
          }
          .focusGroup()
          .selectableGroup(),
      verticalArrangement = Arrangement.spacedBy(Spacing.xs),
  ) {
    SettingsTab.entries.forEach { tab ->
      TabItem(
          tab,
          count = lists.of(tab).size,
          selected = tab == tabs.shown,
          expanded = expanded,
          Modifier.focusRequester(tabs.focus.getValue(tab)).onFocusChanged {
            if (it.isFocused && tab != tabs.shown) onShowTab(tab)
          },
      )
    }
  }
}

/** A tab, shown by focusing it; [expanded] shows its name and title count beside its icon. */
@Composable
private fun TabItem(
    tab: SettingsTab,
    count: Int,
    selected: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
  val name = stringResource(tab.label)
  FocusButton(
      onClick = {},
      look = if (selected) SelectedLook else RowLook,
      modifier =
          modifier.fillMaxWidth().semantics {
            role = Role.Tab
            this.selected = selected
            if (!expanded) contentDescription = name
          },
  ) {
    Icon(painterResource(tab.icon), null, Modifier.size(TabIconSize))
    if (!expanded) return@FocusButton
    Spacer(Modifier.width(Spacing.sm))
    Column(Modifier.weight(1f)) {
      Text(name)
      if (count > 0) {
        Text(
            pluralStringResource(R.plurals.settings_title_count, count, count),
            style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  }
}

/** Choosing another language recreates the activity. */
@Composable
private fun LanguageChoices() {
  val shown = stringResource(R.string.language_tag)
  ChoiceRows(
      Choices(
          AppLanguage.entries,
          AppLanguage.entries.firstOrNull { it.tag == shown } ?: AppLanguage.English,
      ) {
        stringResource(it.ownName)
      },
      onChoose = { language ->
        if (language.tag != shown) {
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
      },
      modifier = Modifier.widthIn(max = LanguageWidth),
  )
}

@Composable
private fun TitleRows(
    tab: SettingsTab,
    titles: List<Title>,
    rowFocus: Map<TitleId, FocusRequester>,
    onFocus: (Title) -> Unit,
    onOpen: (Title) -> Unit,
) {
  if (titles.isEmpty()) {
    tab.empty?.let { EmptyNote(stringResource(it)) }
    return
  }
  Column(
      Modifier.focusProperties {
            onEnter = {
              if (requestedFocusDirection != FocusDirection.Enter) {
                rowFocus.getValue(titles.first().id).requestFocus()
              }
            }
          }
          .focusGroup(),
      verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
  ) {
    titles.forEach { title ->
      FocusButton(
          { onOpen(title) },
          RowLook,
          Modifier.focusRequester(rowFocus.getValue(title.id)).fillMaxWidth().onFocusChanged {
            if (it.isFocused) onFocus(title)
          },
      ) {
        Text(title.name, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun EmptyNote(text: String) {
  Text(
      text,
      Modifier.padding(horizontal = Spacing.md),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

/**
 * A column that scrolls to keep the focused row [ControlFocusReach] and a row's peek from each
 * edge, with room inside its clip for the first and last rows' focus rings.
 */
@Composable
private fun ScrollingColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
  val room = with(LocalDensity.current) { (ControlFocusReach + Spacing.lg).toPx() }
  val spec = remember(room) { FocusedInView(room) }
  CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
    Box(modifier) {
      Column(
          Modifier.verticalScroll(rememberScrollState()).padding(vertical = ControlFocusReach),
          content = content,
      )
    }
  }
}

private val RowPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs)

private val RowLook: ButtonLook
  @Composable
  get() =
      ButtonLook(
          RestLook(Color.Transparent, MaterialTheme.colorScheme.onSurface, Color.Transparent),
          ButtonShape,
          RowPadding,
      )

/** The chosen-language look of [ChoiceRows]: the background colour inside an outline. */
private val SelectedLook: ButtonLook
  @Composable
  get() {
    val colors = MaterialTheme.colorScheme
    return ButtonLook(
        RestLook(colors.background, colors.onBackground, colors.border),
        ButtonShape,
        RowPadding,
    )
  }
