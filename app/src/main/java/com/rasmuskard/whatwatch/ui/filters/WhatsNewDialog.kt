package com.rasmuskard.whatwatch.ui.filters

import androidx.annotation.StringRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.data.NewerRelease
import com.rasmuskard.whatwatch.data.ReleaseNotes
import com.rasmuskard.whatwatch.ui.component.AppButton
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.ButtonKind
import com.rasmuskard.whatwatch.ui.component.DialogOptions
import com.rasmuskard.whatwatch.ui.component.focusRing
import com.rasmuskard.whatwatch.ui.theme.Spacing
import com.rasmuskard.whatwatch.update.AvailableUpdate
import com.rasmuskard.whatwatch.update.InstallState
import kotlinx.coroutines.launch

private val DialogTop = 40.dp
private val TextWidth = 536.dp
private val AlertIconSize = 22.dp
private val NotesScrollStep = 104.dp
private val ButtonHeight = 48.dp

/**
 * The notes of every release newer than this build, and the buttons that install the latest. Notes
 * too long for the window scroll inside it: they take focus, and Up and Down scroll them, while the
 * buttons stay put. Down past their end goes to the button the window focuses first.
 */
@Composable
internal fun WhatsNewDialog(update: AvailableUpdate, onInstall: () -> Unit, onClose: () -> Unit) {
  AppDialog(
      onClose,
      header = { Heading(update.release) },
      modifier =
          Modifier.padding(top = DialogTop - Spacing.safeAreaVertical)
              .wrapContentHeight(Alignment.Top),
      options =
          DialogOptions(
              contentSpacing = 0.dp,
              padding = PaddingValues(Spacing.xl),
              columnModifier = Modifier.width(TextWidth),
          ),
  ) { initialFocus ->
    Notes(update.release.notes, initialFocus, Modifier.weight(1f, fill = false))
    Status(update.install)
    Actions(update.install, onInstall, onClose, initialFocus)
  }
}

@Composable
private fun Heading(release: NewerRelease) {
  Column {
    Text(
        stringResource(R.string.whats_new_title, release.latest.version.toString()),
        style = MaterialTheme.typography.headlineMedium,
    )
    Text(
        stringResource(R.string.whats_new_installed, release.installed.toString()),
        Modifier.padding(top = Spacing.xxs),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun Notes(notes: ReleaseNotes, below: FocusRequester, modifier: Modifier = Modifier) {
  val scroll = rememberScrollState()
  val scope = rememberCoroutineScope()
  val interactionSource = remember { MutableInteractionSource() }
  val step = with(LocalDensity.current) { NotesScrollStep.toPx() }
  val scrollable =
      if (scroll.maxValue > 0) {
        focusRing(interactionSource, MaterialTheme.shapes.small)
            .onKeyEvent { event ->
              val by =
                  when (event.key) {
                    Key.DirectionDown -> step.takeIf { scroll.canScrollForward }
                    Key.DirectionUp -> (-step).takeIf { scroll.canScrollBackward }
                    else -> null
                  } ?: return@onKeyEvent false
              if (event.type == KeyEventType.KeyDown) scope.launch { scroll.animateScrollBy(by) }
              true
            }
            .focusProperties { down = below }
            .focusable(interactionSource = interactionSource)
      } else {
        Modifier
      }
  Column(
      modifier.padding(top = Spacing.md).fillMaxWidth().then(scrollable).verticalScroll(scroll),
      verticalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    Section(R.string.whats_new_new, notes.new)
    Section(R.string.whats_new_fixed, notes.fixed)
  }
}

@Composable
private fun Section(@StringRes heading: Int, items: List<String>) {
  if (items.isEmpty()) return
  Column {
    Text(
        stringResource(heading),
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    items.forEach { item ->
      Row(
          Modifier.padding(top = Spacing.xs),
          horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
      ) {
        Text(
            stringResource(R.string.whats_new_bullet),
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.borderVariant,
        )
        Text(item, style = MaterialTheme.typography.bodyLarge)
      }
    }
  }
}

@Composable
private fun Status(install: InstallState) {
  when (install) {
    InstallState.NotStarted -> {}
    InstallState.InProgress ->
        Text(
            stringResource(R.string.whats_new_confirm),
            Modifier.padding(top = Spacing.lg),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    InstallState.Failed ->
        Row(
            Modifier.padding(top = Spacing.lg).semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
              painterResource(R.drawable.ic_alert),
              contentDescription = null,
              Modifier.size(AlertIconSize),
          )
          Text(
              stringResource(R.string.whats_new_failed),
              style = MaterialTheme.typography.titleSmall,
          )
        }
  }
}

/** Focus goes to Install update, Close while downloading, and Try again after a failure. */
@Composable
private fun Actions(
    install: InstallState,
    onInstall: () -> Unit,
    onClose: () -> Unit,
    initialFocus: FocusRequester,
) {
  LaunchedEffect(install) { initialFocus.requestFocus() }
  val tall = Modifier.height(ButtonHeight)
  val first = tall.focusRequester(initialFocus)
  Row(
      Modifier.padding(top = Spacing.lg),
      horizontalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    when (install) {
      InstallState.NotStarted -> {
        InstallButton(R.string.whats_new_install, onInstall, first)
        AppButton(stringResource(R.string.whats_new_not_now), onClose, tall)
      }
      InstallState.InProgress -> {
        AppButton(stringResource(R.string.whats_new_downloading), {}, tall, enabled = false)
        AppButton(stringResource(R.string.whats_new_close), onClose, first)
      }
      InstallState.Failed -> {
        InstallButton(R.string.whats_new_try_again, onInstall, first)
        AppButton(stringResource(R.string.whats_new_not_now), onClose, tall)
      }
    }
  }
}

@Composable
private fun InstallButton(
    @StringRes text: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  AppButton(stringResource(text), R.drawable.ic_download, onClick, modifier, ButtonKind.Main)
}
