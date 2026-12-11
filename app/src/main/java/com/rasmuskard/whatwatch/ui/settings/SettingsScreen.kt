package com.rasmuskard.whatwatch.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.ApiError
import com.rasmuskard.whatwatch.data.Title
import com.rasmuskard.whatwatch.navigation.Route
import com.rasmuskard.whatwatch.ui.advice
import com.rasmuskard.whatwatch.ui.component.ButtonLook
import com.rasmuskard.whatwatch.ui.component.ControlFocusReach
import com.rasmuskard.whatwatch.ui.component.DialogTitle
import com.rasmuskard.whatwatch.ui.component.FocusButton
import com.rasmuskard.whatwatch.ui.component.RestLook
import com.rasmuskard.whatwatch.ui.component.TitleText
import com.rasmuskard.whatwatch.ui.component.focusReach
import com.rasmuskard.whatwatch.ui.filters.FocusedInView
import com.rasmuskard.whatwatch.ui.problem
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

/** The titles on the watchlist and those marked Don't suggest again, once they have loaded. */
sealed interface SavedLists {
  /** The titles [tab] lists, newest first, or none while they are not loaded. */
  fun of(tab: SettingsTab): List<Title> = emptyList()

  data object Loading : SavedLists

  data class Failed(val error: ApiError) : SavedLists

  data class Loaded(
      val watchlist: List<Title> = emptyList(),
      val notSuggested: List<Title> = emptyList(),
  ) : SavedLists {
    override fun of(tab: SettingsTab): List<Title> =
        when (tab) {
          SettingsTab.Language -> emptyList()
          SettingsTab.Watchlist -> watchlist
          SettingsTab.NotSuggested -> notSuggested
        }
  }
}

enum class SettingsTab(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    @StringRes val emptyNote: Int? = null,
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

@Composable
fun SettingsRoute(
    onOpenTitle: (Route.SavedTitle) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
  val lists by viewModel.lists.collectAsStateWithLifecycle()
  SettingsScreen(lists, onOpenTitle, modifier)
}

@Composable
fun SettingsScreen(
    lists: SavedLists,
    onOpenTitle: (Route.SavedTitle) -> Unit,
    modifier: Modifier = Modifier,
) {
  val state = rememberSettingsState(lists)
  SettingsPage(state, modifier) {
    when (state.shownTab) {
      SettingsTab.Language -> LanguageChoices()
      else ->
          TitleRows(state) {
            state.opened = it.id.value
            onOpenTitle(Route.SavedTitle(it))
          }
    }
  }
}

/**
 * The settings screen with [list] in place of the shown tab's content: the rail, the list and the
 * details of [state]'s focused title. Focus starts on the opened title's row, otherwise on the
 * shown tab.
 */
@Composable
internal fun SettingsPage(
    state: SettingsState,
    modifier: Modifier = Modifier,
    list: @Composable ColumnScope.() -> Unit,
) {
  LaunchedEffect(Unit) { state.entryFocus().requestFocus() }
  SettingsLayout(
      startsOnRail = state.opened == null,
      rail = { railModifier, expanded -> Rail(state, expanded, railModifier) },
      list = list,
      details =
          state.focused?.let { title -> { detailsModifier -> TitleText(title, detailsModifier) } },
      modifier = modifier,
  )
}

/**
 * The settings frame: a title, then [rail], [list] and [details] side by side. The rail widens
 * while it has focus and is [expanded] only at full width, from the start when [startsOnRail].
 * [details] shows only while the rail lacks focus, beside a narrowed list.
 */
@Composable
internal fun SettingsLayout(
    startsOnRail: Boolean,
    rail: @Composable (Modifier, expanded: Boolean) -> Unit,
    list: @Composable ColumnScope.() -> Unit,
    details: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
) {
  var railFocused by remember { mutableStateOf(startsOnRail) }
  val railWidth by
      animateDpAsState(if (railFocused) RailWidth else IconRailWidth, label = "rail-width")
  ScreenFrame(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
      DialogTitle(stringResource(R.string.settings), R.drawable.ic_settings)
      Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        rail(
            Modifier.width(railWidth).onFocusChanged { railFocused = it.hasFocus },
            railWidth == RailWidth,
        )
        val shown = details.takeUnless { railFocused }
        ScrollingColumn(
            if (shown == null) Modifier.weight(1f) else Modifier.width(ListWidth),
            content = list,
        )
        shown?.invoke(Modifier.weight(1f))
      }
    }
  }
}

private val RailWidth = 240.dp
private val IconRailWidth = 64.dp
private val ListWidth = 240.dp
private val TabIconSize = 22.dp

@Composable
internal fun Rail(state: SettingsState, expanded: Boolean, modifier: Modifier = Modifier) {
  Column(
      modifier
          .padding(start = focusReach(RailWidth))
          .entersAt { state.tabFocus(state.shownTab) }
          .selectableGroup(),
      verticalArrangement = Arrangement.spacedBy(Spacing.xs),
  ) {
    SettingsTab.entries.forEach { tab ->
      TabItem(
          tab,
          count = state.lists.of(tab).size,
          selected = tab == state.shownTab,
          expanded = expanded,
          Modifier.focusRequester(state.tabFocus(tab)).onFocusChanged {
            if (it.isFocused && tab != state.shownTab) state.showTab(tab)
          },
      )
    }
  }
}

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

@Composable
internal fun TitleRows(state: SettingsState, onOpen: (Title) -> Unit) {
  val tab = state.shownTab
  val titles = state.lists.of(tab)
  if (titles.isEmpty()) {
    val notes =
        when (val lists = state.lists) {
          SavedLists.Loading -> listOf(R.string.loading_titles)
          is SavedLists.Failed -> listOfNotNull(lists.error.problem, lists.error.advice)
          is SavedLists.Loaded -> listOfNotNull(tab.emptyNote)
        }
    notes.forEach { Note(stringResource(it)) }
    return
  }
  Column(
      Modifier.entersAt { state.rowFocus(titles.first()) },
      verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
  ) {
    titles.forEach { title ->
      FocusButton(
          { onOpen(title) },
          RowLook,
          Modifier.focusRequester(state.rowFocus(title)).fillMaxWidth().onFocusChanged {
            if (it.isFocused) state.focused = title
          },
      ) {
        Text(title.name, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun Note(text: String) {
  Text(
      text,
      Modifier.padding(horizontal = Spacing.md),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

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

private fun Modifier.entersAt(target: () -> FocusRequester) = focusProperties {
  onEnter = { if (requestedFocusDirection != FocusDirection.Enter) target().requestFocus() }
}
    .focusGroup()
