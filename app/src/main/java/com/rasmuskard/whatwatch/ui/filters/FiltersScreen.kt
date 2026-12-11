package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.ui.component.MainActionButton
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.update.InstallState

private val RollWidth = 122.dp
internal val ContentInset = Spacing.sm

data class PanelActions(
    val onSave: () -> Unit,
    val onLoad: (FilterPreset) -> Unit,
    val onDelete: (FilterPreset) -> Unit,
    val onInstallUpdate: () -> Unit,
    val onOpenSettings: () -> Unit,
)

@Composable
fun FiltersRoute(
    onRoll: (Filters) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FiltersViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  FiltersScreen(
      state = state,
      onFiltersChange = viewModel::update,
      onRoll = { onRoll(viewModel.uiState.value.filters) },
      actions =
          remember(viewModel, onOpenSettings) {
            PanelActions(
                onSave = viewModel::savePreset,
                onLoad = viewModel::loadPreset,
                onDelete = viewModel::deletePreset,
                onInstallUpdate = viewModel::installUpdate,
                onOpenSettings = onOpenSettings,
            )
          },
      modifier = modifier,
  )
}

@Composable
fun FiltersScreen(
    state: FiltersUiState,
    onFiltersChange: ((Filters) -> Filters) -> Unit,
    onRoll: () -> Unit,
    actions: PanelActions,
    modifier: Modifier = Modifier,
) {
  val filters = state.filters
  val canRoll = state.matchCount != 0
  val matchCount = matchCountText(state.matchCount)
  val matchCountState = remember { mutableStateOf(matchCount) }
  SideEffect { matchCountState.value = matchCount }
  val currentMatchCount by matchCountState
  val rollFocus = remember { FocusRequester() }
  val filtersFocus = remember { FocusRequester() }
  val presetsFocus = remember { FocusRequester() }
  val updateFocus = remember { FocusRequester() }
  val update = state.update
  val updating = update?.install == InstallState.InProgress
  var focusRoll by remember { mutableStateOf(true) }
  var rollHeldFocus by remember { mutableStateOf(false) }
  fun focusStart() = if (canRoll) rollFocus.requestFocus() else presetsFocus.requestFocus()
  LaunchedEffect(state) {
    if (focusRoll) {
      focusRoll = false
      focusStart()
    }
  }
  LaunchedEffect(updating) { if (updating) focusStart() }
  LaunchedEffect(canRoll) {
    if (!canRoll && rollHeldFocus) {
      rollHeldFocus = false
      filtersFocus.requestFocus()
    }
  }
  ScreenFrame(modifier) {
    Column(
        Modifier.padding(start = ContentInset, top = Spacing.md, end = ContentInset),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
      FiltersHeader(update, updateFocus, actions.onInstallUpdate, actions.onOpenSettings)
      FilterReels(filters, { currentMatchCount }, onFiltersChange, filtersFocus) {
        Roll(
            onRoll,
            canRoll,
            Modifier.focusRequester(rollFocus)
                .focusProperties { if (update != null && !updating) up = updateFocus }
                .onFocusChanged {
                  if (it.hasFocus) rollHeldFocus = true else if (canRoll) rollHeldFocus = false
                },
        )
      }
      Text(matchCount, style = MaterialTheme.typography.titleMedium)
      Presets(
          state,
          actions,
          onDeleteLast = { focusRoll = true },
          onReset = {
            focusRoll = true
            onFiltersChange { Filters.Default }
          },
          Modifier.focusRequester(presetsFocus),
      )
    }
  }
}

@Composable
private fun Roll(onRoll: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
  MainActionButton(
      stringResource(R.string.filters_roll),
      R.drawable.ic_roll_die,
      onClick = onRoll,
      modifier = modifier.width(RollWidth).fillMaxHeight(),
      enabled = enabled,
  )
}

@Composable
private fun matchCountText(count: Int?): String =
    when (count) {
      null -> ""
      0 -> stringResource(R.string.filters_no_match)
      else -> pluralStringResource(R.plurals.filters_match_count, count, count)
    }

@Preview(device = Devices.TV_1080p)
@Composable
internal fun FiltersScreenPreview() {
  AppTheme {
    FiltersScreen(
        FiltersUiState(),
        onFiltersChange = {},
        onRoll = {},
        actions =
            PanelActions(
                onSave = {},
                onLoad = {},
                onDelete = {},
                onInstallUpdate = {},
                onOpenSettings = {},
            ),
    )
  }
}
