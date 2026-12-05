package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.DialogOptions
import com.rasmuskard.whatwatch.ui.component.FilterValue
import com.rasmuskard.whatwatch.ui.component.MainActionButton
import com.rasmuskard.whatwatch.ui.component.PresetName
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PresetMenuWidth = 336.dp
private val PresetNameMaxWidth = 336.dp
private val RollWidth = 122.dp
internal val ContentInset = Spacing.sm

data class PanelActions(
    val onSave: () -> Unit,
    val onLoad: (FilterPreset) -> Unit,
    val onDelete: (FilterPreset) -> Unit,
    val onInstallUpdate: () -> Unit,
)

@Composable
fun FiltersRoute(
    onRoll: (Filters) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FiltersViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  FiltersScreen(
      state = state,
      onFiltersChange = viewModel::update,
      onRoll = { onRoll(state.filters) },
      actions =
          remember(viewModel) {
            PanelActions(
                onSave = viewModel::savePreset,
                onLoad = viewModel::loadPreset,
                onDelete = viewModel::deletePreset,
                onInstallUpdate = viewModel::installUpdate,
            )
          },
      modifier = modifier,
  )
}

@Composable
fun FiltersScreen(
    state: FiltersUiState,
    onFiltersChange: (Filters) -> Unit,
    onRoll: () -> Unit,
    actions: PanelActions,
    modifier: Modifier = Modifier,
) {
  val filters = state.filters
  val canRoll = state.matchCount != 0
  val matchCount = matchCountText(state.matchCount)
  val rollFocus = remember { FocusRequester() }
  val filtersFocus = remember { FocusRequester() }
  val presetsFocus = remember { FocusRequester() }
  val updateFocus = remember { FocusRequester() }
  var focusRoll by remember { mutableStateOf(true) }
  var rollHeldFocus by remember { mutableStateOf(false) }
  LaunchedEffect(state) {
    if (focusRoll) {
      focusRoll = false
      if (canRoll) rollFocus.requestFocus() else presetsFocus.requestFocus()
    }
  }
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
      FiltersHeader(state.update, updateFocus) {
        focusRoll = true
        actions.onInstallUpdate()
      }
      FilterReels(filters, matchCount, onFiltersChange, filtersFocus) {
        Roll(
            onRoll,
            canRoll,
            Modifier.focusRequester(rollFocus)
                .focusProperties { if (state.update != null) up = updateFocus }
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
            onFiltersChange(Filters.Default)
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

@Composable
private fun Presets(
    state: FiltersUiState,
    actions: PanelActions,
    onDeleteLast: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val presets = state.presets
  val presetFocus = remember(presets) { presets.associate { it.id to FocusRequester() } }
  val saveFocus = remember { FocusRequester() }
  var menuFor by remember { mutableStateOf<FilterPreset?>(null) }
  var focusSaved by remember { mutableStateOf(false) }
  LaunchedEffect(presets) {
    if (focusSaved) {
      focusSaved = false
      presets.lastOrNull()?.let { presetFocus.getValue(it.id).requestFocus() }
    }
  }
  Column(
      modifier
          .focusRestorer(presets.firstOrNull()?.let { presetFocus.getValue(it.id) } ?: saveFocus)
          .focusGroup(),
      verticalArrangement = Arrangement.spacedBy(Spacing.xs),
  ) {
    Text(
        stringResource(R.string.presets_heading),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ScrollingRow {
      PresetList(presets, state.filters, presetFocus, actions.onLoad) { menuFor = it }
      AppButton(
          stringResource(R.string.presets_save),
          onClick = {
            focusSaved = true
            actions.onSave()
          },
          modifier = Modifier.focusRequester(saveFocus),
          enabled = state.canSavePreset,
      )
      AppButton(
          stringResource(R.string.filters_reset),
          onClick = onReset,
          enabled = state.filters != Filters.Default,
      )
    }
  }
  menuFor?.let { preset ->
    PresetMenu(
        preset,
        onDelete = {
          val index = presets.indexOf(preset)
          menuFor = null
          actions.onDelete(preset)
          (presets.getOrNull(index + 1) ?: presets.getOrNull(index - 1))?.let {
            presetFocus.getValue(it.id).requestFocus()
          } ?: onDeleteLast()
        },
        onClose = {
          menuFor = null
          presetFocus[preset.id]?.requestFocus()
        },
    )
  }
}

@Composable
private fun PresetList(
    presets: List<FilterPreset>,
    filters: Filters,
    presetFocus: Map<Int, FocusRequester>,
    onLoad: (FilterPreset) -> Unit,
    onMenu: (FilterPreset) -> Unit,
) {
  if (presets.isEmpty()) {
    Text(
        stringResource(R.string.presets_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    return
  }
  presets.forEach { preset ->
    key(preset.id) {
      FilterValue(
          onClick = { onLoad(preset) },
          inEffect = preset.filters == filters,
          Modifier.focusRequester(presetFocus.getValue(preset.id)),
          onLongClick = { onMenu(preset) },
      ) {
        PresetName(preset.filters, Modifier.widthIn(max = PresetNameMaxWidth))
      }
    }
  }
}

@Composable
private fun PresetMenu(preset: FilterPreset, onDelete: () -> Unit, onClose: () -> Unit) {
  val newPressSeen = remember { mutableStateOf(false) }
  AppDialog(
      onClose = onClose,
      title = stringResource(R.string.preset_menu_heading),
      modifier = Modifier.ignoreKeysUntilNewPress(newPressSeen),
      options = DialogOptions(columnModifier = Modifier.width(PresetMenuWidth)),
  ) { deleteFocus ->
    PresetName(preset.filters)
    AppButton(
        stringResource(R.string.preset_delete),
        onClick = onDelete,
        modifier = Modifier.focusRequester(deleteFocus),
        kind = ButtonKind.Destructive,
    )
  }
}

private fun Modifier.ignoreKeysUntilNewPress(newPressSeen: MutableState<Boolean>) =
    onPreviewKeyEvent {
      if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
        newPressSeen.value = true
      }
      !newPressSeen.value
    }

@Preview(device = Devices.TV_1080p)
@Composable
internal fun FiltersScreenPreview() {
  AppTheme {
    FiltersScreen(
        FiltersUiState(),
        onFiltersChange = {},
        onRoll = {},
        actions = PanelActions(onSave = {}, onLoad = {}, onDelete = {}, onInstallUpdate = {}),
    )
  }
}
