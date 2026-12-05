package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.FilterPreset
import com.rasmuskard.whatwatch.data.Filters
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.ControlFocusReach
import com.rasmuskard.whatwatch.ui.component.DialogOptions
import com.rasmuskard.whatwatch.ui.component.FilterValue
import com.rasmuskard.whatwatch.ui.component.MainActionButton
import com.rasmuskard.whatwatch.ui.component.PosterWall
import com.rasmuskard.whatwatch.ui.component.PresetName
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState

private val PresetMenuWidth = 336.dp

private val PanelFocusGroup =
    Modifier.focusProperties {
          onExit = { if (requestedFocusDirection == FocusDirection.Down) cancelFocusChange() }
        }
        .focusGroup()

private val RightHalf = Modifier.fillMaxHeight().fillMaxWidth(fraction = 0.5f)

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
  val rollFocus = remember { FocusRequester() }
  var focusRoll by remember { mutableStateOf(true) }
  LaunchedEffect(state) {
    if (focusRoll) {
      focusRoll = false
      rollFocus.requestFocus()
    }
  }
  ScreenFrame(
      modifier,
      backdrop = { PosterWall(Modifier.align(Alignment.CenterEnd).then(RightHalf)) },
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      FiltersSide(filters, onFiltersChange, rollFocus, Modifier.weight(1f))
      FiltersPanel(Modifier.weight(1f)) {
        Column(
            Modifier.focusRequester(rollFocus).then(PanelFocusGroup).padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
          MainActionButton(
              stringResource(R.string.filters_roll),
              R.drawable.ic_roll_die,
              onClick = onRoll,
              modifier = Modifier.fillMaxWidth(),
              enabled = state.matchCount != 0,
          )
          MatchCount(state.matchCount)
          Presets(
              state,
              actions,
              onDeleteLast = { focusRoll = true },
              Modifier.weight(1f, fill = false),
          ) { buttonModifier ->
            AppButton(
                stringResource(R.string.filters_reset),
                onClick = {
                  focusRoll = true
                  onFiltersChange(Filters.Default)
                },
                modifier = buttonModifier,
                enabled = filters != Filters.Default,
            )
          }
          state.update?.let {
            UpdateButton(
                it,
                onClick = {
                  focusRoll = true
                  actions.onInstallUpdate()
                },
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun FiltersPanel(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
  Surface(
      modifier,
      shape = MaterialTheme.shapes.large,
      colors =
          SurfaceDefaults.colors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface,
          ),
      content = content,
  )
}

@Composable
private fun MatchCount(count: Int?) {
  Text(
      when (count) {
        null -> ""
        0 -> stringResource(R.string.filters_no_match)
        else -> pluralStringResource(R.plurals.filters_match_count, count, count)
      },
      style = MaterialTheme.typography.bodyLarge,
  )
}

@Composable
private fun UpdateButton(update: AvailableUpdate, onClick: () -> Unit) {
  val installing = update.install == InstallState.InProgress
  val focus = remember { FocusRequester() }
  var pressed by remember { mutableStateOf(false) }
  LaunchedEffect(installing) {
    if (pressed && !installing) focus.requestFocus()
  }
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
    AppButton(
        if (installing) stringResource(R.string.filters_updating)
        else stringResource(R.string.filters_update, update.release.version.toString()),
        onClick = {
          pressed = true
          onClick()
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        enabled = !installing,
    )
    if (update.install == InstallState.Failed) {
      Text(
          stringResource(R.string.filters_update_failed),
          modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
          style = MaterialTheme.typography.bodyMedium,
      )
    }
  }
}

@Composable
private fun Presets(
    state: FiltersUiState,
    actions: PanelActions,
    onDeleteLast: () -> Unit,
    modifier: Modifier = Modifier,
    besideSave: @Composable (Modifier) -> Unit,
) {
  val presets = state.presets
  val presetFocus = remember(presets) { presets.associate { it.id to FocusRequester() } }
  var menuFor by remember { mutableStateOf<FilterPreset?>(null) }
  var focusSaved by remember { mutableStateOf(false) }
  LaunchedEffect(presets) {
    if (focusSaved) {
      focusSaved = false
      presets.lastOrNull()?.let { presetFocus.getValue(it.id).requestFocus() }
    }
  }
  Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
    Column(Modifier.weight(1f, fill = false), Arrangement.spacedBy(Spacing.xs)) {
      Text(
          stringResource(R.string.presets_heading),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      PresetList(presets, state.filters, presetFocus, actions.onLoad) { menuFor = it }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
      AppButton(
          stringResource(R.string.presets_save),
          onClick = {
            focusSaved = true
            actions.onSave()
          },
          modifier = Modifier.weight(1f),
          enabled = state.canSavePreset,
      )
      besideSave(Modifier.weight(1f))
    }
  }
  menuFor?.let { preset ->
    PresetMenu(
        preset,
        onDelete = {
          val index = presets.indexOf(preset)
          val neighbour = presets.getOrNull(index + 1) ?: presets.getOrNull(index - 1)
          menuFor = null
          actions.onDelete(preset)
          if (neighbour == null) {
            onDeleteLast()
          } else {
            presetFocus.getValue(neighbour.id).requestFocus()
          }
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
    )
    return
  }
  Column(
      Modifier.verticalScroll(rememberScrollState()).padding(vertical = ControlFocusReach),
      verticalArrangement = Arrangement.spacedBy(Spacing.xs),
  ) {
    presets.forEach { preset ->
      key(preset.id) {
        FilterValue(
            onClick = { onLoad(preset) },
            inEffect = preset.filters == filters,
            Modifier.fillMaxWidth().focusRequester(presetFocus.getValue(preset.id)),
            onLongClick = { onMenu(preset) },
        ) {
          PresetName(preset.filters)
        }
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
