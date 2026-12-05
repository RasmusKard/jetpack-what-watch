package com.rasmuskard.whatwatch.ui.filters

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.os.LocaleListCompat
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
import androidx.tv.material3.Text
import com.rasmuskard.whatwatch.R
import com.rasmuskard.whatwatch.ui.component.AppDialog
import com.rasmuskard.whatwatch.ui.component.ButtonLook
import com.rasmuskard.whatwatch.ui.component.DialogOptions
import com.rasmuskard.whatwatch.ui.component.DialogPlacement
import com.rasmuskard.whatwatch.ui.component.DialogTitle
import com.rasmuskard.whatwatch.ui.component.FocusButton
import com.rasmuskard.whatwatch.ui.component.IconOnlyButton
import com.rasmuskard.whatwatch.ui.component.RestLook
import com.rasmuskard.whatwatch.ui.component.rememberDialogLauncher
import com.rasmuskard.whatwatch.ui.theme.ButtonShape
import com.rasmuskard.whatwatch.ui.theme.Spacing

private val PanelWidth = 380.dp
private val PanelPadding =
    PaddingValues(
        start = Spacing.lg,
        top = Spacing.safeAreaVertical,
        end = Spacing.safeAreaHorizontal,
        bottom = Spacing.safeAreaVertical,
    )
private val ChoicePadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md)

@Composable
internal fun SettingsButton(modifier: Modifier = Modifier) {
  val dialog = rememberDialogLauncher()
  IconOnlyButton(
      R.drawable.ic_settings,
      stringResource(R.string.settings),
      dialog::open,
      modifier.focusRequester(dialog.returnFocus),
  )
  if (dialog.isOpen) SettingsPanel(onClose = dialog::close)
}

@Composable
private fun SettingsPanel(onClose: () -> Unit) {
  val shown = stringResource(R.string.language_tag)
  val options =
      DialogOptions(
          properties =
              DialogProperties(
                  usePlatformDefaultWidth = false,
                  decorFitsSystemWindows = false,
                  scrimAlpha = 0f,
              ),
          padding = PanelPadding,
          columnModifier = Modifier.width(PanelWidth - Spacing.lg - Spacing.safeAreaHorizontal),
          placement = DialogPlacement.EndPanel,
      )
  AppDialog(
      onClose,
      { DialogTitle(stringResource(R.string.settings), R.drawable.ic_settings) },
      options = options,
  ) { currentChoice ->
    Column(
        Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
      Text(
          stringResource(R.string.settings_language),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      AppLanguage.entries.forEach { language ->
        val current = language.tag == shown
        LanguageChoice(
            language,
            current,
            if (current) Modifier.focusRequester(currentChoice) else Modifier,
        )
      }
    }
  }
}

/** Choosing another language recreates the activity. */
@Composable
private fun LanguageChoice(language: AppLanguage, current: Boolean, modifier: Modifier = Modifier) {
  FocusButton(
      onClick = {
        if (!current) {
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
      },
      look = ButtonLook(if (current) chosenLook() else otherLook(), ButtonShape, ChoicePadding),
      modifier =
          modifier.fillMaxWidth().semantics {
            role = Role.RadioButton
            selected = current
          },
  ) {
    RadioButton(
        selected = current,
        onClick = null,
        colors =
            RadioButtonDefaults.colors(
                selectedColor = LocalContentColor.current,
                unselectedColor = MaterialTheme.colorScheme.border,
            ),
    )
    Spacer(Modifier.width(Spacing.xs))
    Text(stringResource(language.ownName), Modifier.weight(1f))
  }
}

@Composable
@ReadOnlyComposable
private fun chosenLook(): RestLook {
  val colors = MaterialTheme.colorScheme
  return RestLook(colors.background, colors.onBackground, colors.border)
}

@Composable
@ReadOnlyComposable
private fun otherLook() =
    RestLook(Color.Transparent, MaterialTheme.colorScheme.onSurface, Color.Transparent)
