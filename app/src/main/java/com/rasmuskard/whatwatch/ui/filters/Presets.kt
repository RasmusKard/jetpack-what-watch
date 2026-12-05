package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.DialogOptions
import com.rasmuskard.whatwatch.ui.component.PresetButton
import com.rasmuskard.whatwatch.ui.component.PresetName
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PresetMenuWidth = 336.dp
private val PresetNameMaxWidth = 336.dp

@Composable
internal fun Presets(
    state: FiltersUiState,
    actions: PanelActions,
    onDeleteLast: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
  val presets = state.presets
  val presetFocus = remember(presets) { presets.associate { it.id to FocusRequester() } }
  val saveFocus = remember { FocusRequester() }
  val resetFocus = remember { FocusRequester() }
  var menuFor by remember { mutableStateOf<FilterPreset?>(null) }
  var focusSaved by remember { mutableStateOf(false) }
  var focusedPresetId by remember { mutableStateOf<Int?>(null) }
  LaunchedEffect(presets) {
    if (focusSaved) {
      focusSaved = false
      presets.lastOrNull()?.let { presetFocus.getValue(it.id).requestFocus() }
    }
  }
  val firstFocus =
      when {
        state.canSavePreset -> saveFocus
        state.canReset -> resetFocus
        else -> presets.firstOrNull()?.let { presetFocus.getValue(it.id) } ?: FocusRequester.Default
      }
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    Text(
        presetsHeading(presets, focusedPresetId),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ScrollingRow(firstFocus) {
      SaveAndReset(state, saveFocus, resetFocus, onReset) {
        focusSaved = true
        actions.onSave()
      }
      PresetList(presets, state.filters, actions.onLoad, onMenu = { menuFor = it }) { preset ->
        Modifier.focusRequester(presetFocus.getValue(preset.id)).onFocusChanged {
          if (it.isFocused) focusedPresetId = preset.id
          else if (focusedPresetId == preset.id) focusedPresetId = null
        }
      }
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
private fun SaveAndReset(
    state: FiltersUiState,
    saveFocus: FocusRequester,
    resetFocus: FocusRequester,
    onReset: () -> Unit,
    onSave: () -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
    AppButton(
        stringResource(R.string.presets_save),
        onClick = onSave,
        modifier = Modifier.focusRequester(saveFocus),
        enabled = state.canSavePreset,
    )
    AppButton(
        stringResource(R.string.filters_reset),
        onClick = onReset,
        modifier = Modifier.focusRequester(resetFocus),
        enabled = state.canReset,
    )
  }
}

@Composable
private fun presetsHeading(presets: List<FilterPreset>, focusedId: Int?): String {
  val focused = presets.indexOfFirst { it.id == focusedId }
  return when {
    presets.isEmpty() -> stringResource(R.string.presets_heading)
    focused >= 0 -> stringResource(R.string.presets_heading_position, focused + 1, presets.size)
    else -> stringResource(R.string.presets_heading_count, presets.size)
  }
}

@Composable
private fun PresetList(
    presets: List<FilterPreset>,
    filters: Filters,
    onLoad: (FilterPreset) -> Unit,
    onMenu: (FilterPreset) -> Unit,
    focusOf: (FilterPreset) -> Modifier,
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
      PresetButton(
          onClick = { onLoad(preset) },
          inEffect = preset.filters == filters,
          focusOf(preset),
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
