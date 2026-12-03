package com.rasmuskard.whatwatch.ui.filters

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import com.rasmuskard.whatwatch.data.MatchCount
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.MainActionButton
import com.rasmuskard.whatwatch.ui.component.PosterWall
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher
import com.rasmuskard.whatwatch.ui.theme.AppTheme
import com.rasmuskard.whatwatch.ui.theme.ScreenFrame
import com.rasmuskard.whatwatch.ui.theme.Spacing
import java.math.MathContext

private val PresetListMaxHeight = 240.dp

private val RightHalf = Modifier.fillMaxHeight().fillMaxWidth(fraction = 0.5f)

data class PresetActions(val onSave: () -> Unit, val onLoad: (FilterPreset) -> Unit)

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
      presetActions =
          remember(viewModel) {
            PresetActions(onSave = viewModel::savePreset, onLoad = viewModel::loadPreset)
          },
      modifier = modifier,
  )
}

@Composable
fun FiltersScreen(
    state: FiltersUiState,
    onFiltersChange: (Filters) -> Unit,
    onRoll: () -> Unit,
    presetActions: PresetActions,
    modifier: Modifier = Modifier,
) {
  val filters = state.filters
  val rollFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) { rollFocus.requestFocus() }
  ScreenFrame(
      modifier,
      backdrop = { PosterWall(Modifier.align(Alignment.CenterEnd).then(RightHalf)) },
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
      FilterColumn(filters, onFiltersChange, rollFocus, Modifier.weight(1f))
      FiltersPanel(Modifier.weight(1f)) {
        Column(
            Modifier.focusRequester(rollFocus).focusGroup().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
          MainActionButton(
              stringResource(R.string.filters_roll),
              R.drawable.ic_roll_die,
              onClick = onRoll,
              modifier = Modifier.fillMaxWidth(),
              enabled = state.matchCount != MatchCount.Exact(0),
          )
          MatchCountLine(state.matchCount)
          PresetsPicker(state.presets, presetActions)
          AppButton(
              stringResource(R.string.filters_reset),
              onClick = {
                onFiltersChange(Filters.Default)
                rollFocus.requestFocus()
              },
              enabled = filters != Filters.Default,
          )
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
private fun MatchCountLine(count: MatchCount?) {
  Text(
      when (count) {
        null -> ""
        MatchCount.Exact(0) -> stringResource(R.string.filters_no_match)
        is MatchCount.Exact ->
            pluralStringResource(R.plurals.filters_match_count, count.titles, count.titles)
        is MatchCount.Estimate ->
            stringResource(R.string.filters_match_estimate, roughly(count.titles))
      },
      style = MaterialTheme.typography.bodyLarge,
  )
}

/** [titles] to two significant figures, so 20,974 reads as 21,000. */
private fun roughly(titles: Int): Int = titles.toBigDecimal().round(MathContext(2)).toInt()

@Composable
private fun PresetsPicker(
    presets: List<FilterPreset>,
    actions: PresetActions,
) {
  val dialog = rememberDialogLauncher()
  AppButton(
      stringResource(R.string.filters_presets),
      onClick = dialog::open,
      modifier = Modifier.focusRequester(dialog.returnFocus),
  )
  if (dialog.isOpen) {
    PresetsDialog(
        presets,
        onSave = actions.onSave,
        onLoad = { preset ->
          actions.onLoad(preset)
          dialog.close()
        },
        onClose = dialog::close,
    )
  }
}

@Composable
private fun PresetsDialog(
    presets: List<FilterPreset>,
    onSave: () -> Unit,
    onLoad: (FilterPreset) -> Unit,
    onClose: () -> Unit,
) {
  AppDialog(
      onClose = onClose,
      title = stringResource(R.string.presets_heading),
  ) { saveFocus ->
    AppButton(
        stringResource(R.string.presets_save),
        onClick = onSave,
        modifier = Modifier.focusRequester(saveFocus),
    )
    PresetChoices(presets, onLoad)
  }
}

@Composable
private fun PresetChoices(presets: List<FilterPreset>, onLoad: (FilterPreset) -> Unit) {
  if (presets.isEmpty()) {
    Text(
        stringResource(R.string.presets_empty),
        style = MaterialTheme.typography.bodyMedium,
    )
    return
  }
  Column(
      Modifier.heightIn(max = PresetListMaxHeight).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    presets.forEach { preset ->
      AppButton(
          stringResource(R.string.presets_name, preset.id),
          onClick = { onLoad(preset) },
      )
    }
  }
}

@Preview(device = Devices.TV_1080p)
@Composable
internal fun FiltersScreenPreview() {
  AppTheme {
    FiltersScreen(
        FiltersUiState(),
        onFiltersChange = {},
        onRoll = {},
        presetActions = PresetActions(onSave = {}, onLoad = {}),
    )
  }
}
